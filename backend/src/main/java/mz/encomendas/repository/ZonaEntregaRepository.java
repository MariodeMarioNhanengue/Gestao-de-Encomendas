package mz.encomendas.repository;

import mz.encomendas.model.ZonaEntrega;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ZonaEntregaRepository extends JpaRepository<ZonaEntrega, Long> {
    List<ZonaEntrega> findByAtivaTrueOrderByProvinciaAscCidadeAsc();
    Optional<ZonaEntrega> findByIdAndAtivaTrue(Long id);
}
