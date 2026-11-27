package mz.encomendas.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** RN16: limite de quantidade que o cliente pode escolher. (Prevista na DoD da Sprint 2.) */
class CatalogoServiceTest {

    @Test
    void semStockOLimiteEZero() {
        assertEquals(0, CatalogoService.limiteQuantidade(0, null, 10));
        assertEquals(0, CatalogoService.limiteQuantidade(-3, 5, 10));
    }

    @Test
    void usaOLimiteGlobalQuandoOProdutoNaoTemLimite() {
        assertEquals(10, CatalogoService.limiteQuantidade(50, null, 10));
    }

    @Test
    void usaOLimiteDoProdutoQuandoExiste() {
        assertEquals(3, CatalogoService.limiteQuantidade(50, 3, 10));
        assertEquals(20, CatalogoService.limiteQuantidade(50, 20, 10)); // o do produto pode ser maior que o global
    }

    @Test
    void nuncaExcedeOStock() {
        assertEquals(4, CatalogoService.limiteQuantidade(4, null, 10));
        assertEquals(2, CatalogoService.limiteQuantidade(2, 20, 10));
    }
}
