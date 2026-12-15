package cl.veterinariasanmarcos.mensajeria.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.domain.Sort;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import cl.veterinariasanmarcos.mensajeria.model.Contacto;
import cl.veterinariasanmarcos.mensajeria.model.MensajeContacto.Autor;

public interface ContactoRepository extends JpaRepository<Contacto, Long> {

    List<Contacto> findByUsuarioId(Long usuarioId, Sort sort);

    boolean existsByIdAndUsuarioId(Long id, Long usuarioId);

    @Query("""
        select c.id from Contacto c
        where c.leidoAdministradorHasta is null or exists (
            select m.id from MensajeContacto m where m.contactoId = c.id
                and m.autor = :autor and m.id > c.leidoAdministradorHasta
        )
        """)
    Set<Long> buscarSinLeerAdministrador(@Param("autor") Autor autor);

    @Query("""
        select c.id from Contacto c
        where c.usuarioId = :usuarioId and exists (
            select m.id from MensajeContacto m where m.contactoId = c.id
                and m.autor = :autor and m.id > c.leidoClienteHasta
        )
        """)
    Set<Long> buscarSinLeerCliente(@Param("usuarioId") Long usuarioId, @Param("autor") Autor autor);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Contacto c where c.id = :id and c.usuarioId = :usuarioId")
    Optional<Contacto> buscarDelClienteParaActualizar(@Param("id") Long id, @Param("usuarioId") Long usuarioId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Contacto c where c.id = :id")
    Optional<Contacto> buscarParaActualizar(@Param("id") Long id);
}
