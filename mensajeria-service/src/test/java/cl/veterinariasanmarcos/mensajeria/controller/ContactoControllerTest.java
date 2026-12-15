package cl.veterinariasanmarcos.mensajeria.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import cl.veterinariasanmarcos.mensajeria.dto.ContactoListado;
import cl.veterinariasanmarcos.mensajeria.dto.NuevoContacto;
import cl.veterinariasanmarcos.mensajeria.model.Contacto;
import cl.veterinariasanmarcos.mensajeria.service.ContactoService;

@WebMvcTest(ContactoController.class)
@Import(cl.veterinariasanmarcos.mensajeria.security.Seguridad.class)
public class ContactoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ContactoService contactoService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static final String ADMIN = "Bearer token-admin";
    private static final String CLIENTE = "Bearer token-cliente";

    private Contacto contacto;

    @BeforeEach
    void prepararContacto() {
        prepararToken("token-admin", "ADMINISTRADOR");
        prepararToken("token-cliente", "CLIENTE");
        contacto = new Contacto(
                "Sofía Pérez",
                "sofia@example.com",
                "+56912345678",
                "Consulta General",
                "Quisiera consultar por los horarios"
        );
    }

    private void prepararToken(String token, String rol) {
        when(jwtDecoder.decode(token)).thenReturn(Jwt.withTokenValue(token)
                .header("alg", "HS256")
                .subject("1")
                .claim("roles", List.of(rol))
                .build());
    }

    @Test
    void listarContactos() throws Exception {
        when(contactoService.listar()).thenReturn(List.of(ContactoListado.desde(contacto, true)));

        mockMvc.perform(get("/api/contactos").header("Authorization", ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombreCompleto").value("Sofía Pérez"))
                .andExpect(jsonPath("$[0].sinLeer").value(true));
    }

    @Test
    void agregarContacto() throws Exception {
        String contactoJson = """
                {
                    "nombreCompleto": "Sofía Pérez",
                    "correo": "sofia@example.com",
                    "telefono": "+56912345678",
                    "asunto": "Consulta General",
                    "mensaje": "Quisiera consultar por los horarios"
                }
                """;

        when(contactoService.crear(any(NuevoContacto.class), isNull())).thenReturn(contacto);

        mockMvc.perform(post("/api/contactos")
                .contentType("application/json")
                .content(contactoJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.correo").value("sofia@example.com"))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));
    }

    @Test
    void vincularContactoALaIdentidadDelCliente() throws Exception {
        when(contactoService.crear(any(NuevoContacto.class), eq(1L))).thenReturn(contacto);

        mockMvc.perform(post("/api/contactos")
                .header("Authorization", CLIENTE)
                .contentType("application/json")
                .content("""
                        {
                            "nombreCompleto":"Sofia",
                            "correo":"sofia@example.com",
                            "asunto":"Horarios",
                            "mensaje":"Consulta"
                        }
                        """))
                .andExpect(status().isCreated());

        verify(contactoService).crear(any(NuevoContacto.class), eq(1L));
    }

    @Test
    void clientePuedeConsultarSuConversacionYResponderEnElla() throws Exception {
        when(contactoService.historialDelCliente(42L, 1L)).thenReturn(List.of());
        when(contactoService.responderComoCliente(42L, 1L, "Gracias")).thenReturn(contacto);

        mockMvc.perform(get("/api/contactos/mis-conversaciones/42/mensajes").header("Authorization", CLIENTE))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/contactos/mis-conversaciones/42/mensajes")
                .header("Authorization", CLIENTE)
                .contentType("application/json")
                .content("{\"respuesta\":\"Gracias\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/contactos/mis-conversaciones"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/contactos/42/mensajes").header("Authorization", CLIENTE))
                .andExpect(status().isForbidden());

        verify(contactoService).historialDelCliente(42L, 1L);
        verify(contactoService).responderComoCliente(42L, 1L, "Gracias");
    }

    @Test
    void marcarContactoAtendido() throws Exception {
        contacto.marcarAtendido();
        when(contactoService.marcarAtendido(1L)).thenReturn(contacto);

        mockMvc.perform(put("/api/contactos/1/atendido").header("Authorization", ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ATENDIDO"));
    }

    @Test
    void rechazarRespuestaEnBlanco() throws Exception {
        mockMvc.perform(post("/api/contactos/1/respuesta")
                .header("Authorization", ADMIN)
                .contentType("application/json")
                .content("{\"respuesta\":\"  \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(contactoService);
    }

    @Test
    void impedirResponderYAtenderSinRolAdministrador() throws Exception {
        mockMvc.perform(post("/api/contactos/1/respuesta")
                .header("Authorization", CLIENTE)
                .contentType("application/json")
                .content("{\"respuesta\":\"Gracias por tu consulta\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/contactos/1/atendido").header("Authorization", CLIENTE))
                .andExpect(status().isForbidden());

        verifyNoInteractions(contactoService);
    }

    @Test
    void soloElAdministradorPuedeFinalizar() throws Exception {
        contacto.finalizar();
        when(contactoService.finalizar(42L)).thenReturn(contacto);

        mockMvc.perform(put("/api/contactos/42/finalizado"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/contactos/42/finalizado").header("Authorization", CLIENTE))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/contactos/42/finalizado").header("Authorization", ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("FINALIZADO"));

        verify(contactoService).finalizar(42L);
    }

    @Test
    void aplicaLosPermisosDeReaperturaYLectura() throws Exception {
        when(contactoService.reabrir(42L)).thenReturn(contacto);

        mockMvc.perform(put("/api/contactos/42/reabierto").header("Authorization", CLIENTE))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/contactos/42/reabierto").header("Authorization", ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));
        mockMvc.perform(put("/api/contactos/mis-conversaciones/42/leido")
                .header("Authorization", CLIENTE)
                .contentType("application/json")
                .content("""
                        {"hastaId":7}
                        """))
                .andExpect(status().isNoContent());
        mockMvc.perform(put("/api/contactos/42/leido")
                .header("Authorization", CLIENTE)
                .contentType("application/json")
                .content("""
                        {"hastaId":7}
                        """))
                .andExpect(status().isForbidden());

        verify(contactoService).reabrir(42L);
        verify(contactoService).marcarLeidoComoCliente(42L, 1L, 7L);
        verify(contactoService, never()).marcarLeido(anyLong(), anyLong());
    }

    @Test
    void eliminarContacto() throws Exception {
        doNothing().when(contactoService).eliminar(1L);

        mockMvc.perform(delete("/api/contactos/1").header("Authorization", ADMIN))
                .andExpect(status().isNoContent());

        verify(contactoService).eliminar(1L);
    }

    @Test
    void rechazarCorreoInvalido() throws Exception {
        String contactoJson = """
                {
                    "nombreCompleto": "Sofía Pérez",
                    "correo": "correo-invalido",
                    "telefono": "+56912345678",
                    "asunto": "Consulta General",
                    "mensaje": "Quisiera consultar por los horarios"
                }
                """;

        mockMvc.perform(post("/api/contactos")
                .contentType("application/json")
                .content(contactoJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(contactoService);
    }

    @Test
    void contactoInexistenteDevuelve404() throws Exception {
        when(contactoService.marcarAtendido(99L)).thenThrow(
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Contacto no encontrado"
                )
        );

        mockMvc.perform(put("/api/contactos/99/atendido").header("Authorization", ADMIN))
                .andExpect(status().isNotFound());
    }
}
