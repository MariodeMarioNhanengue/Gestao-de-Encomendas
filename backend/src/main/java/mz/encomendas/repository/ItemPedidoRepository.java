package mz.encomendas.repository;

import mz.encomendas.model.ItemPedido;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ItemPedidoRepository extends JpaRepository<ItemPedido, Long> {

    /** RF18: [produtoId, nome, unidades, nº de pedidos], sem pedidos cancelados, do mais para o menos encomendado. */
    @Query("select i.produto.id, i.produto.nome, sum(i.quantidade), count(distinct i.pedido.id) "
            + "from ItemPedido i where i.pedido.criadoEm >= :de and i.pedido.estado <> 'CANCELADO' "
            + "group by i.produto.id, i.produto.nome order by sum(i.quantidade) desc, i.produto.nome")
    List<Object[]> maisEncomendados(@Param("de") LocalDateTime de, Pageable pageable);
}
