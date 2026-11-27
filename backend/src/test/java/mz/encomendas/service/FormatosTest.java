package mz.encomendas.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/** RF21, RN06 (telefone) e RN05 (BI). */
class FormatosTest {

    @ParameterizedTest
    @ValueSource(strings = {"841234567", "84 123 4567", "+258841234567", "+258 84 123 4567", "258841234567",
            "00258841234567", "(84) 123-4567", "821234567", "871234567"})
    void aceitaTelefonesMocambicanosEmVariosFormatos(String entrada) {
        assertTrue(Formatos.telefone(entrada).isPresent(), entrada);
    }

    @Test
    void telefoneFicaNormalizadoComIndicativo() {
        assertEquals("+258841234567", Formatos.telefone("84 123 4567").orElseThrow());
        assertEquals("+258861234567", Formatos.telefone("+258 86-123-4567").orElseThrow());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "abc", "81123456", "8412345678", "881234567", "801234567", "891234567",
            "+27841234567", "+25884123456", "+2588412345678", "841234567x"})
    void recusaTelefonesInvalidos(String entrada) {
        assertTrue(Formatos.telefone(entrada).isEmpty(), entrada);
    }

    @Test
    void telefoneNuloEInvalido() {
        assertTrue(Formatos.telefone(null).isEmpty());
    }

    @Test
    void aceitaBiComDozeDigitosELetra() {
        assertEquals("110100123456A", Formatos.bi("110100123456A").orElseThrow());
        assertEquals("110100123456A", Formatos.bi(" 1101 0012 3456 a ").orElseThrow());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "123", "110100123456", "11010012345A", "1101001234567A", "ABCDEFGHIJKLM", "110100123456AB",
            "11010012345 6!"})
    void recusaBiInvalido(String entrada) {
        assertTrue(Formatos.bi(entrada).isEmpty(), entrada);
    }

    @Test
    void biNuloEInvalido() {
        assertTrue(Formatos.bi(null).isEmpty());
    }
}
