# Veterinaria San Marcos Backend

Backend de la veterinaria que administra usuarios, mascotas, fichas clínicas, citas, productos, pedidos y mensajes de contacto. Sus 11 microservicios Spring Boot guardan los datos en MySQL, se registran en Eureka y ofrecen sus API a través de un gateway. Los endpoints están documentados en Swagger.

## Respuestas a mensajes de contacto

En la demo, el administrador escribe una respuesta y la registra en el panel. El sistema guarda el texto y marca el mensaje como **Atendido** en el mismo paso. El panel muestra los mensajes pendientes. El flujo funciona sin servicio de correo.

Si ejecutas Mensajería directamente, carga en el entorno del proceso el mismo `JWT_SECRET` que usa Usuarios. Docker Compose lee `.env`.
