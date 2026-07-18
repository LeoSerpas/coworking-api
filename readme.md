# Coworking Reservation API

Sistema de gestion de reservas de espacios de coworking. Prueba tecnica
Backend Java Spring Boot.

> **Estado actual: Fase 1 en progreso (Gestion de usuarios).**
> Este README se actualiza conforme avanza cada fase. Las secciones
> marcadas como `_(pendiente)_` se completan en fases posteriores.

---

## Tecnologias

| Tecnologia | Version | Nota |
|---|---|---|
| Java | 21 (LTS) | |
| Spring Boot | 3.5.16 | ultima version estable de la linea 3.x |
| Spring Security | 6.5.x | JWT propio (io.jsonwebtoken), sin OAuth2/Keycloak |
| Spring Data JPA / Hibernate | (via Boot 3.5.16) | |
| Base de datos | PostgreSQL 17 | via Docker |
| Lombok | 1.18.36 | getters/setters/constructores |
| MapStruct | 1.6.3 | mapeo Entity <-> DTO |
| springdoc-openapi | 2.8.5 | Swagger UI |
| Testcontainers | 1.20.4 | tests de integracion con PostgreSQL real |

---

## Arquitectura

Arquitectura en capas clasica:

```
controller   -> expone la API REST, valida entrada (DTOs + jakarta.validation)
service      -> logica de negocio
repository   -> acceso a datos (Spring Data JPA)
domain       -> entidades JPA
dto          -> objetos de transporte (nunca se exponen entidades directo)
security     -> JWT, filtros, UserDetailsService
config       -> configuracion (Security, JWT properties, Clock, OpenAPI)
exception    -> excepciones de negocio + manejo centralizado de errores
```

---

## Como ejecutar

### Opcion A: todo con Docker Compose (recomendado)

```bash
docker compose up --build
```

La primera vez tarda un poco (descarga la imagen de Postgres y compila
el proyecto). Levanta:
- PostgreSQL 17 en el puerto `5432` (con la base de datos y el usuario
  `coworking_dev` creados automaticamente por las variables de entorno
  del propio contenedor).
- La API en el puerto `8080`, perfil `dev`.

La API espera a que Postgres este realmente lista (`healthcheck`) antes
de arrancar.

### Opcion B: Postgres en Docker, API desde el IDE

```bash
docker compose up postgres
```

Y luego correr `CoworkingApiApplication` desde VSCode/IntelliJ, o:
```bash
./mvnw spring-boot:run
```
(usa el perfil `dev` por defecto, conectandose a `localhost:5432`).

### Probar los endpoints

Con la app corriendo:
- Swagger UI: `http://localhost:8080/api/v1/swagger-ui/index.html`
- Registro: `POST http://localhost:8080/api/v1/auth/register`
- Login: `POST http://localhost:8080/api/v1/auth/login`

Perfiles disponibles:
- `dev`: Postgres local (Docker), `ddl-auto=update`, logs SQL visibles.
- `prod`: credenciales solo por variable de entorno (sin default), `ddl-auto=validate`.

---

## Decisiones de diseno y trade-offs

Estas son decisiones tomadas conscientemente dado el limite de tiempo de
la prueba (4 dias), documentadas para la entrevista tecnica:

- **Spring Boot 3.5.16 (no 4.1.0):** el enunciado pide literalmente
  "Spring Boot 3.x". Se evaluo usar 4.1.0 (ultima version disponible),
  pero se opto por alinearse estrictamente al enunciado. Java si se
  actualizo a 21 LTS, ya que el enunciado pide "Java 17+".

- **PostgreSQL 17** como motor de base de datos, tal como pide el
  enunciado. (Nota honesta: durante el desarrollo se evaluo brevemente
  usar Oracle en su lugar para diferenciar la solucion, pero al releer
  el enunciado con cuidado se confirmo que pide Postgres explicitamente
  — se corrigio a tiempo, antes de que la desviacion se acumulara mas.)

- **Modelo de roles simplificado** (`enum Role { ADMIN, USER }`) en vez
  de un esquema granular Rol -> Permiso -> Operacion: el enunciado solo
  pide dos roles fijos. Un enum es mas rapido de tener solido en el
  tiempo disponible y evita el riesgo de fetch EAGER / N+1 que aparece
  facilmente en esquemas de permisos mas complejos. Si se necesitaran
  permisos granulares mas adelante, el modelo puede evolucionar sin
  romper el contrato `UserDetails`.

- **`ddl-auto=update` en dev, `validate` en prod:** dejar que Hibernate
  modifique el esquema automaticamente en produccion es riesgoso. Lo
  correcto en un proyecto real seria usar Flyway o Liquibase para
  migraciones versionadas — **fuera de alcance por tiempo**, documentado
  aqui como algo a agregar con mas tiempo.

- **`Clock` inyectado como bean** (en vez de `LocalDateTime.now()` /
  `Instant.now()` directo): permite fijar una fecha/hora exacta en los
  tests unitarios (ej. simular que un JWT ya expiro) sin depender del
  reloj real de la maquina que corre el test.

- **JWT con claims minimos:** el token solo guarda `username` y una
  lista de Strings de autoridades (`["ROLE_ADMIN"]`), evitando inflar
  el token con datos que no hacen falta para reconstruir la identidad
  del usuario.

- **`isEnabled()` respeta el campo `enabled` de la entidad:** un usuario
  deshabilitado por un ADMIN no puede autenticarse, a diferencia de
  dejar ese metodo fijo en `true` (lo cual haria que el campo `enabled`
  no tuviera ningun efecto real).

- **CSRF deshabilitado:** la API es 100% stateless
  (`SessionCreationPolicy.STATELESS`), autenticada por JWT en el header
  `Authorization`, sin cookies de sesion. El vector de ataque que CSRF
  previene (reenvio automatico de cookies por el navegador) no existe en
  esta arquitectura. Ver comentario en `SecurityConfig.java` para el
  detalle tecnico (SonarQube lo marca como "security hotspot", revisado
  y confirmado como seguro en este contexto).

- **`RestAuthenticationEntryPoint` / `RestAccessDeniedHandler` separados
  del `GlobalExceptionHandler`:** los fallos de autenticacion (401) y
  autorizacion (403) ocurren dentro del filtro de seguridad, antes de
  llegar a cualquier `@Controller`, por lo que `@RestControllerAdvice`
  no los intercepta. Se manejan aparte para mantener el mismo formato
  `ApiError` en todas las respuestas de error de la API.

---

## Que quedo fuera de alcance (hasta ahora)

- Migraciones de esquema versionadas (Flyway/Liquibase) — se usa
  `ddl-auto` de Hibernate por el tiempo disponible.
- Refresh tokens / invalidacion de JWT (logout real) — el token expira
  por tiempo, no hay blacklist.
- Modelo de permisos granular (solo roles ADMIN/USER por ahora).
- Bootstrap de un usuario ADMIN inicial: el registro publico siempre
  crea usuarios USER (por diseno, ver decisiones arriba). Para pruebas
  locales, el primer ADMIN se promueve manualmente con SQL directo
  (`UPDATE app_user SET role = 'ADMIN' WHERE username = '...'`). Un
  proyecto real necesitaria un mecanismo de seed/migracion para el
  primer administrador (ej. un usuario ADMIN creado por un script de
  Flyway al desplegar, no por la API publica).

`_(esta seccion se sigue completando en cada fase)_`

---

## Roadmap / Fases

| Fase | Contenido | Estado |
|---|---|---|
| 1 | Gestion de usuarios (entidades, JWT, CRUD admin, perfiles, excepciones) | 🔄 En progreso |
| 2 | Gestion de espacios (CRUD) | ⏳ Pendiente |
| 3 | Reservas + patron State | ⏳ Pendiente |
| 4 | Notificacion asincrona + Chain of Responsibility | ⏳ Pendiente |
| 5 | Validacion de pago externa + Circuit Breaker (Resilience4j) | ⏳ Pendiente |
| 6 | Reporte de ocupacion + cache | ⏳ Pendiente |
| 7 | Testing (unitarios + integracion con Testcontainers) | ⏳ Pendiente |
| 8 | Dockerizacion final, Postman/.http, README final | ⏳ Pendiente |

---

## Coleccion Postman / .http

`postman/Coworking-Reservation-API.postman_collection.json` — importar
directo en Postman. Incluye variable `{{token}}` que se autocompleta al
ejecutar Registro o Login, para usarla en los endpoints protegidos
(`Authorization: Bearer {{token}}`).