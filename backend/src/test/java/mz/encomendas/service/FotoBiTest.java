package mz.encomendas.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** RN05: só JPG e PNG, reconhecidos pelo conteúdo e não pelo tipo declarado. */
class FotoBiTest {

    private static byte[] bytes(int... v) {
        byte[] b = new byte[v.length];
        for (int i = 0; i < v.length; i++) b[i] = (byte) v[i];
        return b;
    }

    @Test
    void reconheceJpeg() {
        assertEquals(FotoBi.JPEG, FotoBi.detetarTipo(bytes(0xFF, 0xD8, 0xFF, 0xE0, 0, 0x10, 'J', 'F')).orElseThrow());
    }

    @Test
    void reconhecePng() {
        assertEquals(FotoBi.PNG, FotoBi.detetarTipo(bytes(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)).orElseThrow());
    }

    @Test
    void recusaGifPdfETexto() {
        assertTrue(FotoBi.detetarTipo("GIF89a..".getBytes()).isEmpty());
        assertTrue(FotoBi.detetarTipo("%PDF-1.7".getBytes()).isEmpty());
        assertTrue(FotoBi.detetarTipo("<script>".getBytes()).isEmpty());
    }

    @Test
    void recusaWebp() {
        // RN05 só aceita jpg/png (as fotos de PRODUTOS é que aceitam webp)
        assertTrue(FotoBi.detetarTipo(bytes('R', 'I', 'F', 'F', 0, 0, 0, 0)).isEmpty());
    }

    @Test
    void recusaFicheiroVazioOuCurtoOuNulo() {
        assertTrue(FotoBi.detetarTipo(new byte[0]).isEmpty());
        assertTrue(FotoBi.detetarTipo(bytes(0x89, 'P', 'N')).isEmpty());
        assertTrue(FotoBi.detetarTipo(null).isEmpty());
    }

    @Test
    void pngIncompletoNaoPassa() {
        assertTrue(FotoBi.detetarTipo(bytes(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x00)).isEmpty());
    }
}
