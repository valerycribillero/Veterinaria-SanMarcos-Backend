package cl.veterinariasanmarcos.mensajeria.controller;

import io.swagger.v3.oas.annotations.Operation;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import cl.veterinariasanmarcos.mensajeria.dto.ContactoListado;
import cl.veterinariasanmarcos.mensajeria.dto.LecturaContacto;
import cl.veterinariasanmarcos.mensajeria.dto.NuevoContacto;
import cl.veterinariasanmarcos.mensajeria.dto.RespuestaContacto;
import cl.veterinariasanmarcos.mensajeria.model.Contacto;
import cl.veterinariasanmarcos.mensajeria.model.MensajeContacto;
import cl.veterinariasanmarcos.mensajeria.service.ContactoService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/contactos")
@CrossOrigin(origins = {"http://localhost:5173", "http://127.0.0.1:5173"})
public class ContactoController {

    private final ContactoService service;

    public ContactoController(ContactoService service) {
        this.service = service;
    }

    @Operation(
        summary = "Enviar mensaje de contacto",
        description = "Guarda el mensaje enviado desde el formulario de contacto junto con los datos del remitente."
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Contacto crear(@Valid @RequestBody NuevoContacto datos, @AuthenticationPrincipal Jwt jwt) {
        List<String> roles = jwt == null ? null : jwt.getClaimAsStringList("roles");
        Long usuarioId = roles != null && roles.contains("CLIENTE") ? idUsuario(jwt) : null;
        return service.crear(datos, usuarioId);
    }

    @Operation(
        summary = "Listar mensajes de contacto",
        description = "Devuelve los mensajes recibidos y su estado de atención."
    )
    @GetMapping
    public List<ContactoListado> listar() {
        return service.listar();
    }

    @Operation(summary = "Consultar las respuestas de una conversación")
    @GetMapping("/{id}/mensajes")
    public List<MensajeContacto> historial(@PathVariable Long id) {
        return service.historial(id);
    }

    @Operation(summary = "Listar las conversaciones del cliente autenticado")
    @GetMapping("/mis-conversaciones")
    public List<ContactoListado> listarPropias(@AuthenticationPrincipal Jwt jwt) {
        return service.listarDelCliente(idUsuario(jwt));
    }

    @Operation(summary = "Consultar las respuestas de una conversación propia")
    @GetMapping("/mis-conversaciones/{id}/mensajes")
    public List<MensajeContacto> historialPropio(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.historialDelCliente(id, idUsuario(jwt));
    }

    @Operation(summary = "Marcar como leídas las respuestas vistas en una conversación propia")
    @PutMapping("/mis-conversaciones/{id}/leido")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarLeidoPropio(
            @PathVariable Long id, @Valid @RequestBody LecturaContacto datos, @AuthenticationPrincipal Jwt jwt) {
        service.marcarLeidoComoCliente(id, idUsuario(jwt), datos.hastaId());
    }

    @Operation(summary = "Responder en una conversación propia")
    @PostMapping("/mis-conversaciones/{id}/mensajes")
    public Contacto responderComoCliente(
            @PathVariable Long id, @Valid @RequestBody RespuestaContacto datos, @AuthenticationPrincipal Jwt jwt) {
        return service.responderComoCliente(id, idUsuario(jwt), datos.respuesta());
    }

    @Operation(summary = "Responder en una conversación y marcar el mensaje como atendido")
    @PostMapping("/{id}/respuesta")
    public Contacto responder(@PathVariable Long id, @Valid @RequestBody RespuestaContacto datos) {
        return service.responder(id, datos.respuesta());
    }

    @Operation(
        summary = "Marcar mensaje como atendido",
        description = "Marca el mensaje como atendido después de registrar una respuesta."
    )
    @PutMapping("/{id}/atendido")
    public Contacto marcarAtendido(@PathVariable Long id) {
        return service.marcarAtendido(id);
    }

    @Operation(summary = "Finalizar una conversación y conservar su historial")
    @PutMapping("/{id}/finalizado")
    public Contacto finalizar(@PathVariable Long id) {
        return service.finalizar(id);
    }

    @Operation(summary = "Reabrir una conversación finalizada")
    @PutMapping("/{id}/reabierto")
    public Contacto reabrir(@PathVariable Long id) {
        return service.reabrir(id);
    }

    @Operation(summary = "Marcar como leídos los mensajes vistos en una conversación")
    @PutMapping("/{id}/leido")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarLeido(@PathVariable Long id, @Valid @RequestBody LecturaContacto datos) {
        service.marcarLeido(id, datos.hastaId());
    }

    @Operation(
        summary = "Eliminar mensaje de contacto",
        description = "Borra el mensaje de contacto identificado por su ID."
    )
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        service.eliminar(id);
    }

    private Long idUsuario(Jwt jwt) {
        try {
            long id = Long.parseLong(jwt.getSubject());
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException ignored) {
            // La identidad del usuario debe ser un ID numérico.
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La sesión no identifica a un usuario válido");
    }
}
