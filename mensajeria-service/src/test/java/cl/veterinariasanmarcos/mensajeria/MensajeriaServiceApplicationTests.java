package cl.veterinariasanmarcos.mensajeria;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import cl.veterinariasanmarcos.mensajeria.dto.ContactoListado;
import cl.veterinariasanmarcos.mensajeria.dto.NuevoContacto;
import cl.veterinariasanmarcos.mensajeria.model.Contacto;
import cl.veterinariasanmarcos.mensajeria.model.MensajeContacto;
import cl.veterinariasanmarcos.mensajeria.service.ContactoService;

@SpringBootTest
class MensajeriaServiceApplicationTests {

    @Autowired
    private ContactoService contactos;

    @Test
    @DisplayName("Mensajería: iniciar la aplicación sin errores")
    void laAplicacionIniciaCorrectamente() {
        // Spring intenta iniciar la aplicación antes de ejecutar este método.
        // Si falta una dependencia o la configuración es incorrecta, la prueba falla.
    }

    @Test
    void persisteLaConversacionYReabreLaConsultaConLaRespuestaDelCliente() {
        Long id = contactos.crear(datos(), 42L).getId();
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> contactos.marcarAtendido(id)).getStatusCode());

        Contacto respondido = contactos.responder(id, "Atendemos desde las 9:00.");
        assertEquals(Contacto.Estado.ATENDIDO, respondido.getEstado());
        assertEquals(Contacto.Estado.PENDIENTE,
                contactos.responderComoCliente(id, 42L, "¿Y el sábado?").getEstado());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> contactos.marcarAtendido(id)).getStatusCode());
        assertEquals(Contacto.Estado.ATENDIDO, contactos.responder(id, "El sábado también.").getEstado());

        var mensajes = contactos.historialDelCliente(id, 42L);
        assertEquals(List.of("Atendemos desde las 9:00.", "¿Y el sábado?", "El sábado también."),
                mensajes.stream().map(MensajeContacto::getTexto).toList());
        assertEquals(List.of(MensajeContacto.Autor.ADMINISTRADOR, MensajeContacto.Autor.CLIENTE,
                MensajeContacto.Autor.ADMINISTRADOR), mensajes.stream().map(MensajeContacto::getAutor).toList());
        assertEquals(List.of(id), contactos.listarDelCliente(42L).stream().map(ContactoListado::id).toList());
    }

    @Test
    void finalizarConservaElHistorialYRechazaMensajesDeAmbosLados() {
        Long id = contactos.crear(datos(), 52L).getId();
        contactos.responder(id, "Consulta resuelta.");

        assertEquals(Contacto.Estado.FINALIZADO, contactos.finalizar(id).getEstado());
        assertEquals(Contacto.Estado.FINALIZADO, contactos.finalizar(id).getEstado());
        assertEquals(Contacto.Estado.FINALIZADO, contactos.marcarAtendido(id).getEstado());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> contactos.responder(id, "Otro mensaje")).getStatusCode());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> contactos.responderComoCliente(id, 52L, "Otra duda")).getStatusCode());
        assertEquals(List.of("Consulta resuelta."),
                contactos.historialDelCliente(id, 52L).stream().map(MensajeContacto::getTexto).toList());
        assertEquals(Contacto.Estado.FINALIZADO, contactos.listarDelCliente(52L).get(0).estado());
    }

    @Test
    void protegeConversacionesDeOtrosClientesYContactosAnonimos() {
        Long idAjeno = contactos.crear(datos(), 91L).getId();
        Long idAnonimo = contactos.crear(datos(), null).getId();

        for (Long id : List.of(idAjeno, idAnonimo)) {
            assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                    () -> contactos.historialDelCliente(id, 85L)).getStatusCode());
            assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                    () -> contactos.responderComoCliente(id, 85L, "Consulta ajena")).getStatusCode());
            assertTrue(contactos.historial(id).isEmpty());
        }
        assertTrue(contactos.listarDelCliente(85L).isEmpty());
    }

    @Test
    void registraLaFechaDeLaConsultaYDeLaRespuestaEnUtc() {
        Instant antes = Instant.now().minusSeconds(1);
        Long id = contactos.crear(datos(), 78L).getId();
        contactos.responder(id, "Respuesta con fecha");
        var fechaEnvio = contactos.historial(id).get(0).getFechaEnvio();
        var conversacion = contactos.listarDelCliente(78L).get(0);
        Instant despues = Instant.now().plusSeconds(1);

        assertEquals(ZoneOffset.UTC, fechaEnvio.getOffset());
        assertEquals(ZoneOffset.UTC, conversacion.fechaCreacion().getOffset());
        assertEquals(ZoneOffset.UTC, conversacion.fechaActividad().getOffset());
        assertFalse(conversacion.fechaCreacion().toInstant().isBefore(antes));
        assertFalse(fechaEnvio.toInstant().isBefore(conversacion.fechaCreacion().toInstant()));
        assertFalse(fechaEnvio.toInstant().isAfter(despues));
    }

    @Test
    void laLecturaSeMantienePorLadoYNoOcultaMensajesPosteriores() {
        long cliente = 60L;
        Long id = contactos.crear(datos(), cliente).getId();
        assertTrue(sinLeerAdministrador(id));
        assertFalse(contactos.listarDelCliente(cliente).get(0).sinLeer());

        contactos.marcarLeido(id, 0);
        assertFalse(sinLeerAdministrador(id));
        contactos.responder(id, "Respuesta pendiente de leer");
        long primeraRespuesta = contactos.historial(id).get(0).getId();
        assertTrue(contactos.listarDelCliente(cliente).get(0).sinLeer());
        assertFalse(sinLeerAdministrador(id));
        contactos.marcarLeidoComoCliente(id, cliente, primeraRespuesta);
        contactos.marcarLeidoComoCliente(id, cliente, 0);
        assertFalse(contactos.listarDelCliente(cliente).get(0).sinLeer());

        contactos.responderComoCliente(id, cliente, "Seguimiento nuevo");
        assertTrue(sinLeerAdministrador(id));
        contactos.marcarLeido(id, primeraRespuesta);
        assertTrue(sinLeerAdministrador(id));
        long seguimiento = contactos.historial(id).get(1).getId();
        contactos.marcarLeido(id, seguimiento);
        assertFalse(sinLeerAdministrador(id));

        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> contactos.marcarLeidoComoCliente(id, 61L, seguimiento)).getStatusCode());
        Long otra = contactos.crear(datos(), cliente).getId();
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> contactos.marcarLeidoComoCliente(otra, cliente, seguimiento)).getStatusCode());
    }

    @Test
    void reabrirRestauraElEstadoSegunQuienRespondioPorUltimaVez() {
        Long id = contactos.crear(datos(), 62L).getId();
        contactos.responder(id, "Ya quedó resuelto");
        contactos.finalizar(id);
        assertEquals(Contacto.Estado.ATENDIDO, contactos.reabrir(id).getEstado());
        contactos.responderComoCliente(id, 62L, "Tengo otra duda");
        contactos.finalizar(id);
        assertEquals(Contacto.Estado.PENDIENTE, contactos.reabrir(id).getEstado());
        assertEquals(2, contactos.historial(id).size());

        Long idSinRespuesta = contactos.crear(datos(), 62L).getId();
        contactos.finalizar(idSinRespuesta);
        assertEquals(Contacto.Estado.PENDIENTE, contactos.reabrir(idSinRespuesta).getEstado());
    }

    private boolean sinLeerAdministrador(Long id) {
        return contactos.listar().stream()
            .filter(contacto -> contacto.id().equals(id))
            .findFirst().orElseThrow().sinLeer();
    }

    private NuevoContacto datos() {
        return new NuevoContacto("Sofía Pérez", "sofia@example.com", null, "Horarios", "¿Cuándo abren?");
    }
}
