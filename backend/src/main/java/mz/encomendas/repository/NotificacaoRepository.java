package mz.encomendas.repository;

import mz.encomendas.model.Notificacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {
    List<Notificacao> findByPedidoIdOrderByIdAsc(Long pedidoId);
}
