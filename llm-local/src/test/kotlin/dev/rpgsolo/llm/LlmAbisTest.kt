package dev.rpgsolo.llm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 5.1.1 (escrito, não executado): escolha de ABI. A carga da biblioteca nativa exige aparelho/emulador. */
class LlmAbisTest {
    @Test
    fun escolheAPrimeiraAbiSuportadaNaOrdemDoAparelho() {
        assertEquals("arm64-v8a", LlmAbis.pick(listOf("arm64-v8a", "armeabi-v7a", "armeabi")))
        assertEquals("x86_64", LlmAbis.pick(listOf("x86_64", "x86")))
        assertEquals("arm64-v8a", LlmAbis.pick(listOf("armeabi-v7a", "arm64-v8a")))
    }

    @Test
    fun aparelhoDe32BitsNaoTemAbi() {
        assertNull(LlmAbis.pick(listOf("armeabi-v7a", "armeabi")))
        assertNull(LlmAbis.pick(emptyList()))
    }

    @Test
    fun listaSuportadaTemSoAsAbisDoRoadmap() {
        assertEquals(listOf("arm64-v8a", "x86_64"), LlmAbis.SUPPORTED)
    }
}
