package dev.rpgsolo.rules

import dev.rpgsolo.engine.SamcheonCatalog
import dev.rpgsolo.engine.SamcheonClock
import dev.rpgsolo.engine.SamcheonPlace
import dev.rpgsolo.engine.WorldSideQuest
import dev.rpgsolo.engine.WorldSideQuestParser

/**
 * Catálogo de missões Samcheon em `mundos/samcheon/missoes/` (classpath de `rules`).
 * Carrega uma vez, fora da thread principal; erro vira opção indisponível em [WorldOptions].
 * Mundo leve: lugares + relógios + missões jogáveis; molde vivo completo é onda futura.
 */
object SamcheonCatalogLoader {
    private const val ROOT = "/mundos/samcheon/missoes"

    val catalog: SamcheonCatalog by lazy { load() }

    fun load(): SamcheonCatalog {
        val places = parsePlaces(read("$ROOT/lugares.txt"))
        val clocks = parseClocks(read("$ROOT/relogios.txt"))
        val secondaries =
            places.flatMap { place ->
                val slug = place.id.substringAfter('.')
                WorldSideQuestParser.parse(read("$ROOT/secundarias-$slug.txt"))
            }
        val principals = WorldSideQuestParser.parse(read("$ROOT/principais.txt"))
        val generated = WorldSideQuestParser.parse(read("$ROOT/geradas.txt"))
        validate(places, clocks, secondaries, principals, generated)
        return SamcheonCatalog(places, clocks, secondaries, principals, generated)
    }

    private fun read(path: String): String =
        SamcheonCatalogLoader::class.java.getResourceAsStream(path)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: error("recurso Samcheon ausente: $path")

    private fun parsePlaces(text: String): List<SamcheonPlace> =
        text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { line ->
                val f = line.split('|')
                require(f.size == 5) { "lugares.txt: linha inválida: $line" }
                SamcheonPlace(f[0], f[1], f[2], f[3], f[4])
            }.toList()

    private fun parseClocks(text: String): List<SamcheonClock> =
        text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { line ->
                val f = line.split('|')
                require(f.size == 3) { "relogios.txt: linha inválida: $line" }
                SamcheonClock(f[0], f[1], f[2])
            }.toList()

    private fun validate(
        places: List<SamcheonPlace>,
        clocks: List<SamcheonClock>,
        secondaries: List<WorldSideQuest>,
        principals: List<WorldSideQuest>,
        generated: List<WorldSideQuest>,
    ) {
        require(places.size == 30) { "Samcheon: esperados 30 lugares, vieram ${places.size}" }
        require(places.map { it.continent }.toSet().size == 3) { "Samcheon: esperados 3 continentes" }
        require(clocks.size == 17) { "Samcheon: esperados 17 relógios, vieram ${clocks.size}" }
        require(secondaries.size == 2970) { "Samcheon: esperadas 2970 secundárias, vieram ${secondaries.size}" }
        require(principals.size == 119) { "Samcheon: esperadas 99 principais + 20 extras, vieram ${principals.size}" }
        require(generated.size == 51) { "Samcheon: esperadas 51 geradas, vieram ${generated.size}" }
        val all = secondaries + principals + generated
        require(all.map { it.id }.toSet().size == all.size) { "Samcheon: ids de missão duplicados" }
        val placeIds = places.map { it.id }.toSet()
        require(all.all { it.placeId in placeIds }) { "Samcheon: missão fora dos 30 lugares" }
        require(places.all { place -> secondaries.count { it.placeId == place.id } == 99 }) {
            "Samcheon: cada lugar precisa de 99 secundárias"
        }
        require(places.all { place -> principals.any { it.placeId == place.id } }) {
            "Samcheon: principal/extra precisa cobrir todas as cidades e reinos"
        }
        val clockIds = clocks.map { it.id }.toSet()
        require(generated.all { it.liveEvent in clockIds }) { "Samcheon: gerada sem relógio nomeado" }
        require(clocks.all { clock -> generated.count { it.liveEvent == clock.id } == 3 }) {
            "Samcheon: cada relógio precisa gerar missão nos 3 continentes"
        }
    }
}
