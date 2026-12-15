# Veterinaria San Marcos · Backend

API de la tienda y la clínica veterinaria. Administra usuarios, mascotas, fichas clínicas, agenda, productos, pedidos, compras y conversaciones de contacto.

El backend usa Java, Spring Boot y MySQL. Los once microservicios se registran en Eureka y el API Gateway expone sus rutas al frontend. Swagger documenta las operaciones de cada servicio.

[Repositorio del frontend](https://github.com/24Karla/Veterinaria-SanMarcos)

## Arranque en otro computador

Necesitas Docker con Docker Compose. En Windows, abre Docker Desktop antes de empezar. Ejecuta los comandos desde la carpeta de este repositorio.

### 1. Configurar JWT

Si falta el archivo `.env`, cópialo desde la plantilla:

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
```

Genera una clave aleatoria de 32 bytes codificada en Base64:

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
[Convert]::ToBase64String($bytes)
```

Abre `.env` y coloca el resultado en la línea `JWT_SECRET=`. Docker Compose comparte esa clave entre Usuarios, Productos y Mensajería. Conserva el archivo en tu equipo y fuera de Git.

### 2. Levantar MySQL y los servicios

```powershell
docker compose -p veterinaria-sanmarcos-backend -f compose.yaml -f compose.override.yaml -f compose.mysql.yaml up -d --build
docker compose -p veterinaria-sanmarcos-backend -f compose.yaml -f compose.override.yaml -f compose.mysql.yaml ps
```

MySQL ejecuta [el script de inicialización](mysql-init/01-bases.sql) cuando el volumen es nuevo. El script crea las bases. Flyway aplica las migraciones de tablas en los servicios que lo usan, incluido Servicios. Compras carga las entradas iniciales del catálogo público. El volumen conserva los datos entre reinicios.

En el primer arranque, espera a que MySQL esté sano y los servicios se registren en Eureka. El Gateway puede responder `503` mientras todavía se registran.

## Accesos y demostración

| Recurso | Dirección local |
|---|---|
| API Gateway | [localhost:8080](http://localhost:8080) |
| Eureka | [localhost:8761](http://localhost:8761) |
| Swagger de Usuarios | [localhost:8081](http://localhost:8081/swagger-ui/index.html) |
| Swagger de Productos | [localhost:8086](http://localhost:8086/swagger-ui/index.html) |
| Swagger de Mensajería | [localhost:8082](http://localhost:8082/swagger-ui/index.html) |
| Catálogo público de servicios | [GET vía Gateway](http://localhost:8080/compras/api/catalogo/servicios) |

1. En Swagger de Usuarios, ejecuta `POST /registro/login` con una cuenta administradora y copia el `accessToken`.
2. En Swagger de Productos, pulsa **Authorize** y pega el valor del token.
3. Usa `POST /api/productos` para crear un producto de prueba o `PUT /api/productos/{codigo}` para editar uno. En la edición, usa el mismo código en la URL y en el JSON, con las mismas mayúsculas. El campo `imagen` es obligatorio.
4. Confirma el resultado con `GET /api/productos/{codigo}`. El servidor devuelve `401` si falta un token válido y `403` si el usuario autenticado carece del rol requerido.

En Mensajería, una consulta enviada con sesión de cliente queda asociada a su cuenta. El administrador puede responder, finalizar y reabrir la conversación. Ambos pueden consultar el historial. El intercambio se realiza desde la aplicación.

## Pruebas

Con JDK 21 instalado, ejecuta desde la raíz los módulos que quieras verificar:

```powershell
.\productos-service\mvnw.cmd -f productos-service/pom.xml test
.\mensajeria-service\mvnw.cmd -f mensajeria-service/pom.xml test
.\productos-service\mvnw.cmd -f servicios/pom.xml test
```

Las pruebas de Mensajería incluyen persistencia del historial, permisos, cierre y reapertura. Las de Productos cubren el catálogo y sus operaciones protegidas.

## Si un servicio no se ve

- **`Unknown database`** indica que la conexión apunta a un MySQL donde falta la base. Comprueba que el arranque incluya `compose.mysql.yaml`. En una instalación nueva, deja comentadas las variables opcionales que apuntan al MySQL de Laragon.
- **`JWT_SECRET` vacío** se resuelve completando el `.env` del backend.
- **`503` al iniciar** puede indicar que el servicio todavía se está registrando en Eureka. Revisa los estados en el panel de Eureka y los logs del contenedor correspondiente.
