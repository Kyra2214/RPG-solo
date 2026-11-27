package dev.rpgsolo.ai

import dev.rpgsolo.engine.CheckSpec
import java.util.concurrent.atomic.AtomicInteger

/**
 * Submódulo 3.3.2: classificador em duas camadas. As regras ([RuleIntentClassifier]) resolvem a maior parte das
 * ações sem rede; só o caso [RuleVerdict.Ambiguous] pode chamar o modelo ([llm]), e apenas com as opções candidatas
 * (prompt menor). Alvo da Fase 3: 1 chamada de LLM por jogada (a narração); a classificação só soma a segunda
 * em ambiguidade real e só se [llmEnabled] permitir (no modo local o padrão do `AppModel` é não chamar).
 *
 * Sem [llm] ou com [llmEnabled] falso, o ambíguo vira "sem teste": o motor não inventa mecânica por palpite.
 * Falha do modelo vira aviso ([Intent.Unavailable]) e a ação segue sem teste, como no [IntentClassifier].
 */
class HybridIntentClassifier(
    options: List<CheckOption>,
    private val llm: IntentClassifier? = null,
    private val llmEnabled: () -> Boolean = { true },
    private val rules: RuleIntentClassifier = RuleIntentClassifier(options),
) {
    /** Contagem desde a criação: [total] = [byRules] + [byLlm] + [llmFailed] + [unresolved]. */
    data class Stats(val total: Int, val byRules: Int, val byLlm: Int, val llmFailed: Int, val unresolved: Int) {
        /** Chamadas de LLM feitas pelo classificador (zero = alvo de 1 chamada por jogada cumprido). */
        val llmCalls: Int get() = byLlm + llmFailed
    }

    private val total = AtomicInteger()
    private val byRules = AtomicInteger()
    private val byLlm = AtomicInteger()
    private val llmFailed = AtomicInteger()
    private val unresolved = AtomicInteger()

    fun stats(): Stats = Stats(total.get(), byRules.get(), byLlm.get(), llmFailed.get(), unresolved.get())

    fun classify(text: String): Intent {
        total.incrementAndGet()
        return when (val v = rules.classify(text)) {
            is RuleVerdict.Local, RuleVerdict.NoCheck -> {
                byRules.incrementAndGet()
                Intent.NoCheck
            }

            is RuleVerdict.Test -> {
                byRules.incrementAndGet()
                Intent.Test(v.option)
            }

            is RuleVerdict.Ambiguous -> {
                val model = llm
                if (model == null || v.candidates.isEmpty() || !llmEnabled()) {
                    unresolved.incrementAndGet()
                    Intent.NoCheck
                } else {
                    val r = model.classify(text, v.candidates)
                    if (r is Intent.Unavailable) llmFailed.incrementAndGet() else byLlm.incrementAndGet()
                    r
                }
            }
        }
    }

    /** Alimenta o `checkFor` do [PlayController]; mesmo formato do [IntentClassifier.asCheckFor]. */
    fun asCheckFor(onUnavailable: (String) -> Unit = {}): (String) -> CheckSpec? =
        { text ->
            when (val i = classify(text)) {
                is Intent.Test -> i.option.spec
                Intent.NoCheck -> null
                is Intent.Unavailable -> {
                    onUnavailable(i.reason)
                    null
                }
            }
        }
}
