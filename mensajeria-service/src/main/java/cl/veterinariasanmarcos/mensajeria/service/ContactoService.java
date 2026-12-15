package cl.veterinariasanmarcos.mensajeria.service;

import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.veterinariasanmarcos.mensajeria.dto.ContactoListado;
import cl.veterinariasanmarcos.mensajeria.dto.NuevoContacto;
import cl.veterinariasanmarcos.mensajeria.model.Contacto;
import cl.veterinariasanmarcos.mensajeria.model.MensajeContacto;
import cl.veterinariasanmarcos.mensajeria.repository.ContactoRepository;
import cl.veterinariasanmarcos.mensajeria.repository.MensajeContactoRepository;

@Service
public class ContactoService {

    private static final Sort ORDEN = Sort.by(Sort.Direction.DESC, "fechaActividad", "id");

    private final ContactoRepository repository;
    private final MensajeContactoRepository mensajes;

    public ContactoService(ContactoRepository repository, MensajeContactoRepository mensajes) {
        this.repository = repository;
        this.mensajes = mensajes;
    }

    public Contacto crear(NuevoContacto datos, Long usuarioId) {
        Contacto contacto = new Contacto(
            datos.nombreCompleto(),
            datos.correo(),
            datos.telefono(),
            datos.asunto(),
            datos.mensaje()
        );
        contacto.vincularUsuario(usuarioId);
        return repository.save(contacto);
    }

    @Transactional(readOnly = true)
    public List<ContactoListado> listar() {
        Set<Long> sinLeer = repository.buscarSinLeerAdministrador(MensajeContacto.Autor.CLIENTE);
        return repository.findAll(ORDEN).stream()
            .map(contacto -> ContactoListado.desde(contacto, sinLeer.contains(contacto.getId())))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<ContactoListado> listarDelCliente(Long usuarioId) {
        Set<Long> sinLeer = repository.buscarSinLeerCliente(usuarioId, MensajeContacto.Autor.ADMINISTRADOR);
        return repository.findByUsuarioId(usuarioId, ORDEN).stream()
            .map(contacto -> ContactoListado.desde(contacto, sinLeer.contains(contacto.getId())))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<MensajeContacto> historial(Long id) {
        if (!repository.existsById(id)) {
            throw contactoNoEncontrado();
        }
        return mensajes.findByContactoIdOrderByIdAsc(id);
    }

    @Transactional(readOnly = true)
    public List<MensajeContacto> historialDelCliente(Long id, Long usuarioId) {
        if (!repository.existsByIdAndUsuarioId(id, usuarioId)) {
            throw contactoNoEncontrado();
        }
        return mensajes.findByContactoIdOrderByIdAsc(id);
    }

    @Transactional
    public Contacto responder(Long id, String respuesta) {
        Contacto contacto = buscarParaActualizar(id);
        verificarAbierta(contacto);
        contacto.registrarRespuesta(respuesta);
        mensajes.save(new MensajeContacto(id, MensajeContacto.Autor.ADMINISTRADOR, respuesta));
        return contacto;
    }

    @Transactional
    public Contacto responderComoCliente(Long id, Long usuarioId, String respuesta) {
        Contacto contacto = buscarDelClienteParaActualizar(id, usuarioId);
        verificarAbierta(contacto);
        contacto.registrarSeguimiento();
        mensajes.save(new MensajeContacto(id, MensajeContacto.Autor.CLIENTE, respuesta));
        return contacto;
    }

    @Transactional
    public Contacto marcarAtendido(Long id) {
        Contacto contacto = buscarParaActualizar(id);
        if (contacto.getEstado() == Contacto.Estado.PENDIENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Registra una respuesta antes de marcar el mensaje como atendido.");
        }
        return contacto;
    }

    @Transactional
    public Contacto finalizar(Long id) {
        Contacto contacto = buscarParaActualizar(id);
        contacto.finalizar();
        return contacto;
    }

    @Transactional
    public Contacto reabrir(Long id) {
        Contacto contacto = buscarParaActualizar(id);
        if (contacto.getEstado() == Contacto.Estado.FINALIZADO) {
            Contacto.Estado estado = mensajes.findFirstByContactoIdOrderByIdDesc(id)
                .map(MensajeContacto::getAutor)
                .filter(autor -> autor == MensajeContacto.Autor.ADMINISTRADOR)
                .map(autor -> Contacto.Estado.ATENDIDO)
                .orElse(Contacto.Estado.PENDIENTE);
            contacto.reabrir(estado);
        }
        return contacto;
    }

    @Transactional
    public void marcarLeido(Long id, long hastaId) {
        Contacto contacto = buscarParaActualizar(id);
        validarMensajeLeido(id, hastaId);
        contacto.marcarLeidoPorAdministrador(hastaId);
    }

    @Transactional
    public void marcarLeidoComoCliente(Long id, Long usuarioId, long hastaId) {
        Contacto contacto = buscarDelClienteParaActualizar(id, usuarioId);
        validarMensajeLeido(id, hastaId);
        contacto.marcarLeidoPorCliente(hastaId);
    }

    @Transactional
    public void eliminar(Long id) {
        repository.delete(buscarParaActualizar(id));
    }

    private void validarMensajeLeido(Long contactoId, long hastaId) {
        if (hastaId > 0 && !mensajes.existsByIdAndContactoId(hastaId, contactoId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El mensaje no pertenece a esta conversación.");
        }
    }

    private Contacto buscarDelClienteParaActualizar(Long id, Long usuarioId) {
        return repository.buscarDelClienteParaActualizar(id, usuarioId).orElseThrow(this::contactoNoEncontrado);
    }

    private void verificarAbierta(Contacto contacto) {
        if (contacto.getEstado() == Contacto.Estado.FINALIZADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La conversación ya está finalizada.");
        }
    }

    private Contacto buscarParaActualizar(Long id) {
        return repository.buscarParaActualizar(id).orElseThrow(this::contactoNoEncontrado);
    }

    private ResponseStatusException contactoNoEncontrado() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Contacto no encontrado");
    }
}
