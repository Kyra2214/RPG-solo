package dev.rpgsolo.data

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.rpgsolo.engine.Chapter
import dev.rpgsolo.engine.Codec
import dev.rpgsolo.engine.Quest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException

/**
 * Q-04: teste instrumentado das migrações Room. Os esquemas 2, 3, 11 e 12 (versão atual) estão versionados em `data/schemas`;
 * o esquema atual permite que [MigrationTestHelper] valide a cadeia completa. O CI também publica
 * os esquemas gerados no artefato `rpgsolo-room-schemas`.
 */
@RunWith(AndroidJUnit4::class)
class RpgDatabaseMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), RpgDatabase::class.java)

    private val targetContext get() = InstrumentationRegistry.getInstrumentation().targetContext

    private val backupDbName = "migracao-backup-test.db"

    @After
    fun limpaBancosDeBackup() {
        targetContext.deleteDatabase(backupDbName)
        File(targetContext.getDatabasePath(backupDbName).parentFile, "$backupDbName.antes-v${RpgDatabase.VERSION}.bak").delete()
    }

    private fun migration(from: Int): Migration = RpgDatabase.MIGRATIONS.first { it.startVersion == from }

    private fun schemaExported(version: Int): Boolean =
        try {
            InstrumentationRegistry.getInstrumentation().context.assets.open("dev.rpgsolo.data.RpgDatabase/$version.json").close()
            true
        } catch (e: IOException) {
            false
        }

    private fun seedVersion2(db: SupportSQLiteDatabase) {
        db.execSQL("INSERT INTO campanhas (id, nome, seed, configJson) VALUES ('c1', 'Campanha antiga', 7, '{}')")
        db.execSQL("INSERT INTO eventos (campanhaId, seq, payload) VALUES ('c1', 0, '{}')")
        db.execSQL("INSERT INTO fichas (id, nome, json, arquivada) VALUES ('f1', 'Brokk', '{}', 0)")
        db.execSQL(
            "INSERT INTO campanha_meta (campanhaId, chaptersJson, questsJson, timelineJson) VALUES (?, ?, ?, ?)",
            arrayOf<Any>(
                "c1",
                Codec.encodeChapters(listOf(Chapter(number = 1, title = "Início", startMark = 0))),
                Codec.encodeQuests(listOf(Quest(id = "q1", title = "Achar a passagem"))),
                Codec.encodeTimeline(listOf(3 to "Chegou à vila")),
            ),
        )
    }

    private fun count(
        db: SupportSQLiteDatabase,
        sql: String,
    ): Int = db.query(sql).use { c -> if (c.moveToFirst()) c.getInt(0) else -1 }

    @Test
    fun migracao13Para14_criaDiarioDeCenasSemTocarNasCampanhas() {
        helper.createDatabase("migracao-13-14.db", 13).use { db ->
            db.execSQL(
                "INSERT INTO campanhas (id, nome, seed, configJson, estado, criadaEm, atualizadaEm) VALUES ('c1', 'Antiga', 1, '{}', 'ATIVA', 5, 6)",
            )
            db.execSQL("INSERT INTO eventos (campanhaId, seq, payload) VALUES ('c1', 0, '{}')")
        }
        val migrated = helper.runMigrationsAndValidate("migracao-13-14.db", 14, true, migration(13))
        assertEquals(1, count(migrated, "SELECT COUNT(*) FROM campanhas WHERE id = 'c1' AND criadaEm = 5"))
        assertEquals(1, count(migrated, "SELECT COUNT(*) FROM eventos WHERE campanhaId = 'c1'"))
        assertEquals(0, count(migrated, "SELECT COUNT(*) FROM diario_cenas"))
        migrated.execSQL(
            "INSERT INTO diario_cenas (campanhaId, ordem, eventoIndice, dia, localId, npcIds, acao, narracao, narrador, criadoEm) VALUES ('c1', 0, 1, 0, NULL, 'ana;bruno', 'olho', 'Prosa.', 'LOCAL', 1)",
        )
        assertEquals(1, count(migrated, "SELECT COUNT(*) FROM diario_cenas WHERE campanhaId = 'c1' AND localId IS NULL"))
        // A FK com CASCADE apaga o diário junto com a campanha.
        migrated.execSQL("PRAGMA foreign_keys = ON")
        migrated.execSQL("DELETE FROM campanhas WHERE id = 'c1'")
        assertEquals(0, count(migrated, "SELECT COUNT(*) FROM diario_cenas"))
    }

    @Test
    fun diarioDeCenas_gravaTrocaEDesfazNoStore() {
        val db = RpgDatabase.inMemory(targetContext)
        try {
            val store = RoomEventStore(db)
            store.createCampaign(dev.rpgsolo.engine.CampaignRecord("c1", "teste", 1L, dev.rpgsolo.engine.EngineConfig()))
            assertEquals(0, store.appendScene("c1", 4, 0, "vila", listOf("ana"), "olho", "Prosa 1.", "API"))
            assertEquals(1, store.appendScene("c1", 6, 0, "vila", emptyList(), "falo", "Prosa 2.", "API"))
            assertTrue(store.replaceLastScene("c1", 7, "Prosa 2 refeita.", "LOCAL"))
            assertEquals(listOf("Prosa 1.", "Prosa 2 refeita."), store.scenes("c1").map { it.narracao })
            assertEquals(listOf("Prosa 2 refeita."), store.lastScenes("c1", 1).map { it.narracao })
            assertTrue(store.removeLastScene("c1"))
            assertEquals(listOf("Prosa 1."), store.scenes("c1").map { it.narracao })
            assertEquals(2 - 1, store.appendScene("c1", 8, 0, null, emptyList(), "x", "Prosa 3.", "TEMPLATE"))
        } finally {
            db.close()
        }
    }

    @Test
    fun cadeiaDeMigracoesEhContinuaAteAVersaoAtual() {
        val starts = RpgDatabase.MIGRATIONS.map { it.startVersion }
        assertEquals((1 until RpgDatabase.VERSION).toList(), starts)
        assertTrue(RpgDatabase.MIGRATIONS.all { it.endVersion == it.startVersion + 1 })
    }

    @Test
    fun migracao2Para3_preservaMetadadosEAdicionaColunasNulas() {
        helper.createDatabase("migracao-2-3.db", 2).use { db ->
            db.execSQL("INSERT INTO campanhas (id, nome, seed, configJson) VALUES ('c1', 'Antiga', 1, '{}')")
            db.execSQL("INSERT INTO campanha_meta (campanhaId, chaptersJson, questsJson, timelineJson) VALUES ('c1', '[]', '[]', '[]')")
        }
        val migrated = helper.runMigrationsAndValidate("migracao-2-3.db", 3, true, migration(2))
        migrated.query(
            "SELECT chaptersJson, playerId, fichaId, packageId, systemId, editionId FROM campanha_meta WHERE campanhaId = 'c1'",
        ).use {
                c ->
            assertTrue(c.moveToFirst())
            assertEquals("[]", c.getString(0))
            for (i in 1..5) assertTrue("coluna $i deveria ser nula", c.isNull(i))
        }
    }

    @Test
    fun banco2AbreNaVersaoAtualPeloBuilderDoApp_eMigraJsonsParaTabelas() {
        helper.createDatabase("migracao-completa.db", 2).use { seedVersion2(it) }
        val db =
            Room.databaseBuilder(targetContext, RpgDatabase::class.java, "migracao-completa.db")
                .addMigrations(*RpgDatabase.MIGRATIONS)
                .build()
        try {
            // A abertura aplica 2→atual e o Room valida o esquema final contra o compilado.
            val sqlite = db.openHelper.writableDatabase
            assertEquals(RpgDatabase.VERSION, sqlite.version)
            assertEquals(1, count(sqlite, "SELECT COUNT(*) FROM eventos WHERE campanhaId = 'c1'"))
            assertEquals(1, count(sqlite, "SELECT COUNT(*) FROM fichas WHERE id = 'f1'"))
            assertEquals(1, count(sqlite, "SELECT COUNT(*) FROM capitulos WHERE campanhaId = 'c1' AND numero = 1"))
            assertEquals(1, count(sqlite, "SELECT COUNT(*) FROM missoes WHERE campanhaId = 'c1' AND missaoId = 'q1' AND ordem = 0"))
            assertEquals(
                1,
                count(sqlite, "SELECT COUNT(*) FROM linha_tempo WHERE campanhaId = 'c1' AND eventoIndice = 3 AND texto = 'Chegou à vila'"),
            )
            assertEquals(
                1,
                count(sqlite, "SELECT COUNT(*) FROM campanhas WHERE id = 'c1' AND estado = 'ATIVA' AND criadaEm = 0 AND atualizadaEm = 0"),
            )
            // O JSON antigo continua intacto (rollback do app depende dele).
            assertEquals(1, count(sqlite, "SELECT COUNT(*) FROM campanha_meta WHERE campanhaId = 'c1' AND chaptersJson <> '[]'"))
            for (tabela in listOf("fontes", "fonte_vinculos", "fonte_pipeline", "fatos_canonicos", "snapshots", "criacao_rascunho")) {
                assertEquals("tabela $tabela deveria existir vazia", 0, count(sqlite, "SELECT COUNT(*) FROM $tabela"))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun migracaoCompleta_validaContraEsquemaExportadoDaVersaoAtual() {
        assumeTrue(
            "data/schemas/dev.rpgsolo.data.RpgDatabase/${RpgDatabase.VERSION}.json ainda não foi commitado",
            schemaExported(RpgDatabase.VERSION),
        )
        helper.createDatabase("migracao-validada.db", 2).use { seedVersion2(it) }
        val migrated = helper.runMigrationsAndValidate("migracao-validada.db", RpgDatabase.VERSION, true, *RpgDatabase.MIGRATIONS)
        assertEquals(1, count(migrated, "SELECT COUNT(*) FROM capitulos WHERE campanhaId = 'c1'"))
    }

    @Test
    fun backupAntesDeMigrar_copiaBancoAntigoEMantemSoAPrimeiraCopia() {
        val file = targetContext.getDatabasePath(backupDbName)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use {
            it.execSQL("CREATE TABLE marca (x INTEGER)")
            it.version = 2
        }
        val copy = RpgDatabase.backupBeforeMigration(targetContext, backupDbName)
        assertNotNull(copy)
        assertEquals("$backupDbName.antes-v${RpgDatabase.VERSION}.bak", copy!!.name)
        assertTrue(copy.exists())
        // Segunda chamada devolve a mesma cópia, sem sobrescrever.
        assertEquals(copy.path, RpgDatabase.backupBeforeMigration(targetContext, backupDbName)?.path)
    }

    @Test
    fun backupAntesDeMigrar_naoCopiaQuandoJaEstaNaVersaoAtualOuNaoHaBanco() {
        assertNull(RpgDatabase.backupBeforeMigration(targetContext, backupDbName))
        val file = targetContext.getDatabasePath(backupDbName)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { it.version = RpgDatabase.VERSION }
        assertNull(RpgDatabase.backupBeforeMigration(targetContext, backupDbName))
    }
}
