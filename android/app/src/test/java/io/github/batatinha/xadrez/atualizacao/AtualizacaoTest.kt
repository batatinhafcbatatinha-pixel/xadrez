package io.github.batatinha.xadrez.atualizacao

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AtualizacaoTest {
    private fun release(tag: String, vararg tipos: String) =
        """{"tag_name": "$tag", "assets": [${tipos.joinToString { "{\"browser_download_url\":\"${enderecoDoInstalador(tag.drop(1), it)}\"}" }}]}"""

    @Test
    fun `compara versões número por número`() {
        assertTrue(maisNova("0.4.0", "0.3.0"))
        assertTrue(maisNova("0.10.0", "0.9.1"))
        assertTrue(maisNova("1.0", "0.9.9"))
        assertFalse(maisNova("0.4.0", "0.4.0"))
        assertFalse(maisNova("0.4", "0.4.0"))
        assertFalse(maisNova("0.3.9", "0.4.0"))
    }

    @Test
    fun `só oferece release com o instalador deste aparelho`() {
        assertEquals("0.5.0", versaoPublicada(release("v0.5.0", "apk", "ipa"), "ipa"))
        assertNull(versaoPublicada(release("v0.5.0", "apk"), "ipa"))
        assertNull(versaoPublicada("""{"message": "API rate limit exceeded"}""", "apk"))
    }
}
