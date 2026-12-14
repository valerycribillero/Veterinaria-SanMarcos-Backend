package cl.veterinariasanmarcos.mensajeria.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import cl.veterinariasanmarcos.mensajeria.model.Contacto;

public interface ContactoRepository extends JpaRepository<Contacto, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Contacto c where c.id = :id")
    Optional<Contacto> buscarParaActualizar(@Param("id") Long id);
}
