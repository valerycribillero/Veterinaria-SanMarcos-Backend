package cl.veterinariasanmarcos.mensajeria.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.veterinariasanmarcos.mensajeria.model.MensajeContacto;

public interface MensajeContactoRepository extends JpaRepository<MensajeContacto, Long> {

    List<MensajeContacto> findByContactoIdOrderByIdAsc(Long contactoId);

    Optional<MensajeContacto> findFirstByContactoIdOrderByIdDesc(Long contactoId);

    boolean existsByIdAndContactoId(Long id, Long contactoId);
}
