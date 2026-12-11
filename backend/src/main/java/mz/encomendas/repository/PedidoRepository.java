package mz.encomendas.repository;

import mz.encomendas.model.Pedido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Long>, JpaSpecificationExecutor<Pedido> {

    /** Listagem do admin (RF13): carrega cliente e zona de uma vez. */
    @Override
    @EntityGraph(attributePaths = {"cliente", "zonaEntrega"})
    Page<Pedido> findAll(Specification<Pedido> spec, Pageable pageable);

    /** RF09: consulta pelo código (o telefone é verificado no serviço). */
    @EntityGraph(attributePaths = {"cliente", "zonaEntrega"})
    Optional<Pedido> findByCodigo(String codigo);

    /** RN13: não se elimina a foto de um cliente com encomendas ainda em curso. */
    boolean existsByClienteIdAndEstadoNotIn(Long clienteId, Collection<String> estados);

    // ---- Dashboard (RF18) ----
    long countByCriadoEmGreaterThanEqual(LocalDateTime de);

    @Query("select sum(p.total) from Pedido p where p.criadoEm >= :de and p.estado <> 'CANCELADO'")
    BigDecimal somaNaoCancelados(@Param("de") LocalDateTime de);

    @Query("select sum(p.total) from Pedido p where p.criadoEm >= :de and p.estado = 'ENTREGUE'")
    BigDecimal somaEntregues(@Param("de") LocalDateTime de);

    @Query("select p.zonaEntrega.cidade, count(p) from Pedido p where p.criadoEm >= :de and p.estado <> 'CANCELADO' "
            + "group by p.zonaEntrega.cidade order by count(p) desc")
    List<Object[]> contarPorCidade(@Param("de") LocalDateTime de);

    /** Totais por estado, para o painel. */
    @Query("select p.estado, count(p) from Pedido p group by p.estado")
    List<Object[]> contarPorEstado();
}
