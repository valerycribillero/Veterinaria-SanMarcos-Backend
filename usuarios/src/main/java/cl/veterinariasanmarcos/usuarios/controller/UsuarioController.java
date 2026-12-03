package cl.veterinariasanmarcos.usuarios.controller;

import cl.veterinariasanmarcos.usuarios.dto.UsuarioListadoDTO;
import cl.veterinariasanmarcos.usuarios.dto.DatosIngreso;
import cl.veterinariasanmarcos.usuarios.dto.MiembroEquipo;
import cl.veterinariasanmarcos.usuarios.dto.SesionUsuario;
import cl.veterinariasanmarcos.usuarios.model.Usuario;
import cl.veterinariasanmarcos.usuarios.service.UsuarioService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
@RestController
@RequestMapping("/registro")
@CrossOrigin(origins = {"http://localhost:5173", "http://127.0.0.1:5173"})
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @Operation(
        summary = "Iniciar sesión",
        description = "Valida el correo y la contraseña y devuelve los datos de la sesión, incluido el rol del usuario."
    )
    @PostMapping("/login")
    public SesionUsuario iniciarSesion(@Valid @RequestBody DatosIngreso datos) {
        return service.iniciarSesion(datos);
    }

    @Operation(
        summary = "Registrar cliente",
        description = "Crea una cuenta con rol de cliente usando los datos del cuerpo de la petición."
    )
    @PostMapping("/cliente")
    public ResponseEntity<Usuario> registrarCliente(@Valid @RequestBody Usuario usuario) {
        Usuario nuevo = service.registrarCliente(usuario);
        return ResponseEntity.status(201).body(nuevo);
    }

    @Operation(summary = "Listar usuarios", description = "Devuelve la lista de usuarios registrados.")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "lista obtenida correctamente"),
                @ApiResponse(responseCode = "500", description = "Error interno del servidor")
            })
    @GetMapping
    public List<UsuarioListadoDTO> listar() {
        return service.listarDTO();
    }

    @Operation(
            summary = "Registrar usuario",
            description = "Permite registrar un nuevo usuario a la web")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Datos obtenidos correctamente"),
                @ApiResponse(
                        responseCode = "201",
                        description = "Se guardaron los datos correctamente"),
                @ApiResponse(responseCode = "400", description = "Datos ingresados incorrectos"),
                @ApiResponse(responseCode = "500", description = "Error interno del servidor")
            })
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/agregar")
    public ResponseEntity<Usuario> crearPersona(@Valid @RequestBody Usuario usuario) {
        Usuario nuevo = service.guardarUsuario(usuario);
        return ResponseEntity.status(201).body(nuevo);
    }

    @Operation(
            summary = "Buscar usuario por ID",
            description = "Permite buscar un usuario con su id")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Datos obtenidos correctamente"),
                @ApiResponse(responseCode = "400", description = "Datos ingresados incorrectos"),
                @ApiResponse(responseCode = "500", description = "Error interno del servidor")
            })
    @GetMapping("/usuario/{id}")
    public ResponseEntity<UsuarioListadoDTO> buscarPorId(@PathVariable Integer id) {
        Optional<Usuario> usuario = service.buscarPorId(id);
        if (usuario.isEmpty()) return ResponseEntity.notFound().build();
        Usuario u = usuario.get();
        UsuarioListadoDTO dto = new UsuarioListadoDTO();
        dto.setId(u.getId());
        dto.setNombre(u.getNombre());
        dto.setEmail(u.getEmail());
        dto.setRol(u.getRol());
        return ResponseEntity.ok(dto);
    }

    @Operation(
            summary = "Eliminar usuario",
            description = "Permite eliminar un usuario de la base de datos")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Usuario eliminado correctamente"),
                @ApiResponse(responseCode = "400", description = "Datos ingresados incorrectos"),
                @ApiResponse(responseCode = "500", description = "Error interno del servidor")
            })
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/eliminar/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        Optional<Usuario> usuario = service.buscarPorId(id);
        if (usuario.isEmpty()) return ResponseEntity.notFound().build();
        service.eliminarPorId(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Actualizar usuario",
            description = "Actualiza los datos de un usuario ya registrado.")
    @ApiResponses(
            value = {
                @ApiResponse(
                        responseCode = "200",
                        description = "Datos actualizados correctamente"),
                @ApiResponse(
                        responseCode = "201",
                        description = "Se guardaron los datos correctamente"),
                @ApiResponse(responseCode = "400", description = "Datos ingresados incorrectos"),
                @ApiResponse(responseCode = "500", description = "Error interno del servidor")
            })
    @SecurityRequirement(name = "bearerAuth")
    @PutMapping("/actualizar/{id}")
    public ResponseEntity<Void> actualizar(@PathVariable Integer id, @RequestBody Usuario usuario) {
        Optional<Usuario> existente = service.buscarPorId(id);
        if (existente.isEmpty()) return ResponseEntity.notFound().build();
        if (usuario.getNombre() == null
                || usuario.getNombre().isBlank()
                || usuario.getEmail() == null
                || usuario.getEmail().isBlank()
                || usuario.getRol() == null) {
            return ResponseEntity.badRequest().build();
        }
        service.actualizarUsuario(id, usuario);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Listar con DTO",
            description = "Permite listar datos seleccionados sobre los usuarios registrados")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Datos obtenidos correctamente"),
                @ApiResponse(responseCode = "400", description = "Datos ingresados incorrectos"),
                @ApiResponse(responseCode = "500", description = "Error interno del servidor")
            })
    @GetMapping("/listar-dto")
    public List<UsuarioListadoDTO> listarDTO() {
        return service.listarDTO();
    }

    @Operation(
        summary = "Consultar equipo de la veterinaria",
        description = "Devuelve la información pública de los integrantes del equipo."
    )
    @GetMapping("/equipo")
    public List<MiembroEquipo> obtenerEquipo() {
        return service.obtenerEquipo();
    }

}
