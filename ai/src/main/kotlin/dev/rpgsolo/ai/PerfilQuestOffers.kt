package dev.rpgsolo.ai

/**
 * PF-08.1.1: oferece ganchos de missão somente quando o nome do local atual corresponde ao cenário editorial
 * já associado ao perfil. A IA recebe um identificador estável; o app valida o mesmo identificador antes de salvar.
 */
object PerfilQuestOffers {
    const val MAX_HOOK_ID_CHARS = 500

    /** Identificador exato do gancho, derivado apenas de campos editoriais existentes. */
    fun id(point: PerfilGancho): String = "perfil-quest:${point.cenario}|${point.nome}|${point.gancho}"

    /** O primeiro gancho compatível segue a ordem editorial do perfil (ofício antes de classes). */
    fun pointForScene(
        profile: PerfilPersonagem,
        placeName: String?,
    ): PerfilGancho? = PerfilCenario.pontoDoLugar(profile, placeName)

    fun matches(
        profile: PerfilPersonagem,
        placeName: String?,
        hookId: String,
    ): Boolean = pointForScene(profile, placeName)?.let { id(it) == hookId } == true

    /** Contexto opcional para o mestre; não cria lugar nem gancho e não força uma missão. */
    fun context(
        profile: PerfilPersonagem,
        placeName: String?,
    ): String? {
        val point = pointForScene(profile, placeName) ?: return null
        val hookId = id(point)
        if (hookId.length > MAX_HOOK_ID_CHARS) return null
        return "Gancho de missão do perfil nesta cena: profileHookId=\"$hookId\"; cenário=\"${point.cenario}\"; perfil=\"${point.nome}\"; proposta editorial=\"${point.texto()}\". Use exatamente esse profileHookId em request_quest somente se a missão corresponder ao gancho. Não invente outro gancho, ofício ou cenário. Missões gerais podem omitir o campo."
    }
}
