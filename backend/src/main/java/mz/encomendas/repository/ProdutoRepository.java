package mz.encomendas.repository;

import mz.encomendas.model.Produto;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {
    @EntityGraph(attributePaths = {"categoria", "imagens"})
    List<Produto> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = {"categoria", "imagens"})
    List<Produto> findByCategoriaIdOrderByIdDesc(Long categoriaId);

    @EntityGraph(attributePaths = {"categoria", "imagens"})
    Optional<Produto> findWithImagensById(Long id);

    // --- Catálogo público (Sprint 2): só produtos ativos de categorias ativas ---
    @EntityGraph(attributePaths = {"categoria", "imagens"})
    List<Produto> findByAtivoTrueAndCategoria_AtivaTrueOrderByIdDesc();

    @EntityGraph(attributePaths = {"categoria", "imagens"})
    List<Produto> findByAtivoTrueAndCategoriaIdOrderByIdDesc(Long categoriaId);

    long countByCategoriaId(Long categoriaId);

    /** RF18: produtos ativos com pouco (ou nenhum) stock, os mais urgentes primeiro. */
    List<Produto> findByAtivoTrueAndStockLessThanEqualOrderByStockAscNomeAsc(int stock, Pageable pageable);

    /** Sprint 3 (RN17): bloqueia a linha (SELECT ... FOR UPDATE) enquanto a encomenda desconta o stock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Produto> findWithLockById(Long id);
}
