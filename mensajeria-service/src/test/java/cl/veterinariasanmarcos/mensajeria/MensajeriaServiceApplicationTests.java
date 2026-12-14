package cl.veterinariasanmarcos.mensajeria;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import cl.veterinariasanmarcos.mensajeria.dto.NuevoContacto;
import cl.veterinariasanmarcos.mensajeria.model.Contacto;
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
    void responderMarcaAtendidoYGuardaLaRespuesta() {
        Long id = crearContacto();

        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> contactos.marcarAtendido(id)).getStatusCode());

        String respuesta = "Atendemos desde las 9:00.";
        Contacto respondido = contactos.responder(id, respuesta);
        assertEquals(Contacto.Estado.ATENDIDO, respondido.getEstado());
        assertEquals(respuesta, respondido.getRespuesta());

        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> contactos.responder(id, respuesta)).getStatusCode());
        Contacto guardado = contactos.listar().stream()
                .filter(contacto -> id.equals(contacto.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(Contacto.Estado.ATENDIDO, guardado.getEstado());
        assertEquals(respuesta, guardado.getRespuesta());
    }

    private Long crearContacto() {
        return contactos.crear(new NuevoContacto(
                "Sofía Pérez", "sofia@example.com", null, "Horarios", "¿Cuándo abren?"
        )).getId();
    }
}
