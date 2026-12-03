package cl.veterinariasanmarcos.usuarios.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import cl.veterinariasanmarcos.usuarios.dto.DatosIngreso;
import cl.veterinariasanmarcos.usuarios.model.Rol;
import cl.veterinariasanmarcos.usuarios.model.Usuario;
import cl.veterinariasanmarcos.usuarios.repository.UsuarioRepository;
import cl.veterinariasanmarcos.usuarios.security.Seguridad;

class UsuarioServiceTest {
    @Test
    void iniciarSesionConservaElRolDeRecepcionista() {
        var repository = mock(UsuarioRepository.class);
        var encoder = mock(PasswordEncoder.class);
        var seguridad = new Seguridad();
        var clave = seguridad.claveJwt("MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=");
        var service = new UsuarioService(repository, encoder, seguridad.jwtEncoder(clave));
        var usuario = new Usuario();
        usuario.setId(7);
        usuario.setRol(Rol.RECEPCIONISTA);
        usuario.setPassword("hash");
        var credenciales = new DatosIngreso();
        credenciales.setCorreo("recepcion@example.com");
        credenciales.setPassword("clave-de-prueba");
        when(repository.findByEmailIgnoreCase(credenciales.getCorreo())).thenReturn(Optional.of(usuario));
        when(encoder.matches(credenciales.getPassword(), usuario.getPassword())).thenReturn(true);

        var sesion = service.iniciarSesion(credenciales);
        var jwt = seguridad.jwtDecoder(clave).decode(sesion.getAccessToken());
        assertEquals("recepcionista", sesion.getRol());
        assertEquals("7", jwt.getSubject());
        assertEquals(java.util.List.of("RECEPCIONISTA"), jwt.getClaimAsStringList("roles"));
    }
}
