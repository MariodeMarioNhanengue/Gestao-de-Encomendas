package mz.encomendas.repository;

import mz.encomendas.model.Pedido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PedidoRepository extends JpaRepository<Pedido, Long>, JpaSpecificationExecutor<Pedido> {

    /** Listagem do admin (RF13): carrega cliente e zona de uma vez. */
    @Override
    @EntityGraph(attributePaths = {"cliente", "zonaEntrega"})
    Page<Pedido> findAll(Specification<Pedido> spec, Pageable pageable);

    /** Totais por estado, para o painel. */
    @Query("select p.estado, count(p) from Pedido p group by p.estado")
    List<Object[]> contarPorEstado();
}
