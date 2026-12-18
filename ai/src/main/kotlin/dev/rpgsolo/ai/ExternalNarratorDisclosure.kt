package dev.rpgsolo.ai

/**
 * Roadmap do motor local, submódulo 6.1.1: o que o jogador precisa ver antes de ligar o narrador externo (premium).
 * Só dados e a regra de consentimento; os textos de tela ficam no `app` (`strings.xml`).
 *
 * O narrador externo é opcional e começa desligado. Ele só passa a valer depois de um aviso explícito de uso de rede
 * e de cota, e o aviso volta a aparecer toda vez que o jogador desliga e liga de novo.
 */
data class ExternalNarratorDisclosure(
    /** Servidor que receberá o contexto das jogadas; vazio quando o endereço não pôde ser lido. */
    val host: String,
    /** true quando é um provedor gratuito pré-configurado ([ProviderPreset]): vale a cota diária do provedor. */
    val freeTier: Boolean,
    /** Rótulo do provedor gratuito, se houver. */
    val presetLabel: String?,
    /** true quando há modelo reserva ou modelo premium: mais de um modelo pode ser consultado numa jogada. */
    val mayTryMoreThanOneModel: Boolean,
) {
    companion object {
        fun of(
            endpoint: String,
            preset: String = "",
            premiumModel: String = "",
            fallbackModels: List<String> = emptyList(),
        ): ExternalNarratorDisclosure {
            val p = ProviderPreset.fromName(preset.takeIf { it.isNotBlank() })
            return ExternalNarratorDisclosure(
                host = hostOf(p?.chatEndpoint ?: endpoint),
                freeTier = p != null,
                presetLabel = p?.label,
                mayTryMoreThanOneModel = premiumModel.isNotBlank() || fallbackModels.any { it.isNotBlank() },
            )
        }

        /** Nome do servidor de um endereço http(s); vazio se não houver um. Sem rede, sem exceção. */
        fun hostOf(endpoint: String): String {
            val text = endpoint.trim()
            val afterScheme = text.substringAfter("://", missingDelimiterValue = "")
            if (afterScheme.isEmpty()) return ""
            val authority = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
            return authority.substringAfterLast('@').substringBefore(':').lowercase()
        }
    }
}

/** Regra única do consentimento: o narrador externo só ativa se já estava ativo ou se o jogador confirmou o aviso agora. */
object ExternalNarratorConsent {
    fun mayActivate(
        alreadyActive: Boolean,
        acknowledgedNow: Boolean,
    ): Boolean = alreadyActive || acknowledgedNow
}
