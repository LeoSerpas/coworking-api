# Coworking Reservation API

Sistema de gestion de reservas de espacios de coworking. Prueba tecnica
Backend Java Spring Boot.

> **Estado actual: Proyecto completo — las 8 fases del plan estan
> terminadas** (funcionalidad, Docker, coleccion Postman, y tests con
> 93% de cobertura). Este README documenta el estado final: arquitectura,
> como ejecutar, decisiones de diseno con su justificacion, y que se
> dejo fuera de alcance a proposito.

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

Para una guia detallada de pruebas (orden recomendado, resultados
esperados por recurso, y errores conocidos de validacion/seguridad),
ver [`docs/guia-pruebas.md`](docs/guia-pruebas.md).

Perfiles disponibles:
- `dev`: Postgres local (Docker), `ddl-auto=update`, logs SQL visibles.
- `prod`: credenciales solo por variable de entorno (sin default), `ddl-auto=validate`.

---

## Testing

Se dejaron todos los tests unitarios consolidados en la Fase 7 (en vez
de fragmentarlos fase por fase), priorizando avanzar en funcionalidad
primero — decision documentada y confirmada desde la Fase 1.

**Unitarios** (JUnit 5 + Mockito): no requieren base de datos, Docker,
ni ningun servicio corriendo — cada clase se prueba aislada, con sus
dependencias mockeadas. Cubren la logica de negocio real: calculo de
costos, transiciones del patron State (cada estado y sus transiciones
validas/invalidas), los validadores del Chain of Responsibility, el
fail-fast antes de llamar al proveedor de pago, la cascada de
cancelacion, JWT (generar/validar/expirar con un `Clock` fijo, no
tiempo real), mappers, y el calculo del reporte de ocupacion.

**Integracion** (2, minimo pedido por el PDF): usan `@SpringBootTest`
+ Testcontainers, levantando su propia instancia temporal y aislada de
PostgreSQL — no dependen de `docker compose up` corriendo, ni de
Postgres en `localhost:5432`. Cubren el flujo completo de
registro/login, y el flujo completo de crear + confirmar una reserva
(verificando directamente contra Postgres real que quedo persistida
correctamente). El `PaymentGatewayClient` se mockea en estos tests
(no el mock de pago real, que es intencionalmente aleatorio para las
pruebas manuales del Circuit Breaker) para que el resultado sea
deterministico.

**Cobertura (JaCoCo):** 93% de instrucciones, 91% de ramas, sobre el
total del proyecto. Paquetes dejados deliberadamente con cobertura
baja, y por que:
- `com.coworking.api.payment.mock` (24%): es un simulador con
  comportamiento ALEATORIO a proposito (para poder demostrar el
  Circuit Breaker manualmente via Postman) — forzar tests deterministicos
  ahi no aporta valor real.
- `com.coworking.api.payment` (11%): mayormente configuracion de bean
  (`PaymentGatewayClientConfig`), poco valor en testear cableado de
  Spring directamente.
- `com.coworking.api` (raiz, 37%): solo la clase principal con `main()`.

Para generar el reporte localmente:
```bash
mvn clean test
```
Y abrir `target/site/jacoco/index.html` en el navegador.

---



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

- **`SpaceType` como enum, con valores en espanol** (`SALA_REUNIONES`,
  `PUESTO_TRABAJO`, `OFICINA_PRIVADA`): un valor controlado y verificable
  en compilacion, en vez de texto libre. Ademas, en la Fase 3 el patron
  Strategy para el calculo de tarifas va a usar este valor para decidir
  la politica de precio aplicable segun el tipo de espacio.

- **Permisos mixtos en `SpaceController`:** lectura (`GET`) abierta a
  cualquier usuario autenticado (USER o ADMIN, ya que un USER necesita
  ver los espacios disponibles para poder reservarlos), pero
  creacion/edicion/eliminacion restringida a ADMIN via
  `@PreAuthorize("hasRole('ADMIN')")` por metodo (a diferencia de
  `UserController`, donde el `@PreAuthorize` se declara una sola vez a
  nivel de clase porque ahi TODO el CRUD es admin-only).

- **`BigDecimal` para `hourlyRate`, nunca `double`/`float`:** los tipos
  de punto flotante binario introducen errores de redondeo al operar
  con dinero (ej. sumar 0.1 + 0.2 no da exactamente 0.3). `BigDecimal`
  calcula con precision decimal exacta.

- **Campo `active` en `Space` (borrado logico, no fisico):** eliminar
  fisicamente un espacio que ya tiene reservas asociadas causaria
  problemas de integridad referencial en la Fase 3. Se prefiere poder
  desactivar un espacio (ya no disponible para nuevas reservas) sin
  perder el historial — mismo criterio que el campo `enabled` en `User`.

- **Restriccion de unicidad por `name` + `location` en `Space`:** sin
  esta validacion, era posible crear dos filas identicas representando
  el mismo espacio fisico (mismo nombre, misma ubicacion) con distinto
  `id`. Como las reservas de la Fase 3 se van a asociar a un `id` de
  espacio especifico, dos filas duplicadas del mismo espacio fisico
  permitirian reservas simultaneas que en la realidad si se solaparian,
  sin que el sistema lo detectara. Se permite el mismo nombre en
  ubicaciones distintas (ej. dos salas "Sala Ceiba" en pisos diferentes
  de un edificio), solo se bloquea la combinacion exacta duplicada.

- **Patron State (GoF) para el ciclo de vida de la reserva:** 4 clases
  (`PendingState`, `ConfirmedState`, `CancelledState`, `CompletedState`)
  implementando una interfaz `ReservationState`, cada una conociendo
  UNICAMENTE sus propias transiciones validas. La alternativa (un
  `if`/`switch` gigante tipo `if (status == PENDING && nuevo ==
  CONFIRMED) ...`) se repetiria en cada lugar del codigo que cambie el
  estado, y agregar un estado nuevo obligaria a revisar/modificar todas
  esas ramas existentes. Con State, agregar un estado nuevo es agregar
  una clase nueva sin tocar las existentes (principio abierto/cerrado).
  La entidad `Reservation` actua como el "Context" del patron: delega
  la decision al objeto de estado actual en vez de contener la logica
  de transicion ella misma.

- **Locking pesimista (`@Lock(PESSIMISTIC_WRITE)`) sobre `Space` al
  crear una reserva:** evita la condicion de carrera clasica donde dos
  peticiones casi simultaneas para el mismo espacio y horario podrian
  ambas pasar la validacion de solapamiento antes de que cualquiera
  termine de guardar, resultando en una doble reserva. El bloqueo
  serializa el acceso: la segunda peticion espera a que la primera
  termine su transaccion antes de poder verificar solapamiento.
  Alternativa mas robusta pero fuera de alcance por tiempo: una
  restriccion de exclusion a nivel de PostgreSQL con rangos de tiempo
  (`EXCLUDE USING gist`), que requeriria una migracion SQL manual en
  vez de `ddl-auto` de Hibernate.

- **Snapshot del costo total al crear la reserva:** `totalCost` se
  calcula y se guarda en el momento de crear la reserva (tarifa del
  espacio en ese momento x duracion), en vez de recalcularse cada vez
  que se consulta. Si el ADMIN cambia la tarifa de un espacio despues,
  las reservas ya creadas no cambian de precio retroactivamente.

- **`FetchType.LAZY` + `JOIN FETCH` selectivo en `Reservation`:** las
  relaciones a `Space` y `User` son LAZY por defecto (evita cargarlas
  cuando no hacen falta, ej. al verificar solapamiento). Los metodos
  del repositorio que SI necesitan exponer `spaceName`/`username` en el
  DTO de respuesta usan `JOIN FETCH` explicito para traerlas en la
  misma consulta SQL, evitando tanto el problema de N+1 como
  `LazyInitializationException` (la app usa `open-in-view: false`
  desde la Fase 1).

- **`ddl-auto=update` no actualiza restricciones `CHECK` en enums ya
  existentes:** al agregar `PENDING_PAYMENT` al enum `ReservationStatus`
  (Fase 5), la restriccion `CHECK` que Hibernate genero originalmente
  en la tabla `reservation` (Fase 3) se quedo con los 4 valores viejos,
  causando un error real de base de datos al intentar guardar el
  estado nuevo. Se corrigio manualmente con `ALTER TABLE ... DROP/ADD
  CONSTRAINT` en la base ya existente. Es una limitacion conocida y
  real de `ddl-auto=update` con enums, y refuerza la decision ya
  documentada de que un proyecto real necesitaria Flyway/Liquibase
  para migraciones versionadas en vez de depender de `ddl-auto`.

- **Verificacion de "dueno o ADMIN" dentro del servicio, no con
  `@PreAuthorize`:** a diferencia de `UserController`/`SpaceController`
  (permisos "todo o nada" por rol), un USER solo puede ver/cancelar/
  confirmar SU PROPIA reserva. Esa comparacion (dueno real vs quien
  hace la peticion) no se puede expresar con un simple
  `hasRole(...)`, asi que vive en `ReservationServiceImpl`, lanzando
  `AccessDeniedException` manualmente cuando no aplica (reutiliza el
  manejador de errores ya existente desde la Fase 1).

- **Zona horaria del servidor fijada explicitamente a
  `America/El_Salvador`** (`-Duser.timezone=America/El_Salvador` en el
  `ENTRYPOINT` del `Dockerfile`, no solo la variable de entorno `TZ`):
  la app usa `LocalDateTime` (sin zona) en toda la capa de dominio, y
  `ZoneId.systemDefault()` en varios lugares (timestamps de entidades,
  `Clock` bean, validadores). Sin fijar la zona explicitamente, el
  comportamiento dependeria de la configuracion del sistema operativo
  del contenedor (ambiguo e implicito). Se eligio la propiedad de JVM
  en vez de solo la variable de entorno `TZ` porque la imagen final es
  `distroless` (sin gestor de paquetes para instalar datos de zonas
  horarias del SO) - la JVM trae su propia base de datos de zonas
  horarias, independiente del sistema operativo.

- **Cancelacion en cascada al deshabilitar un usuario**
  (`UserServiceImpl.setEnabled`): sus reservas `PENDING`/`CONFIRMED`
  pasan a `CANCELLED` automaticamente, liberando esos horarios de
  inmediato. Sin esto, una reserva de un usuario deshabilitado seguiria
  bloqueando el espacio/horario indefinidamente, aunque su dueno nunca
  vaya a poder confirmarla (`findOverlapping` solo excluye reservas
  `CANCELLED`, no `PENDING`).

- **Revalidacion de `isEnabled()` en CADA request, no solo en el
  login** (`JwtAuthenticationFilter`): los JWT son stateless — un token
  emitido antes de deshabilitar una cuenta sigue siendo criptograficamente
  valido (firma correcta, no expirado) hasta que se cumple su tiempo de
  vida (30 min), sin importar que la cuenta se deshabilite mientras
  tanto. Bloquear solo en el login no es suficiente: hay que revisar el
  estado actual del usuario en la base de datos en cada peticion
  protegida. El filtro construye la respuesta de error manualmente
  (mismo patron que `RestAuthenticationEntryPoint`) porque corre antes
  de que el request llegue a cualquier `@Controller`, asi que
  `GlobalExceptionHandler` no puede interceptarlo.

- **Bloquear el borrado fisico de `Space`/`User` si tienen reservas
  asociadas** (`ResourceInUseException`, 409): sin esta validacion, la
  restriccion de llave foranea de PostgreSQL rechazaria el `DELETE` con
  un error crudo de base de datos, que el manejador generico de
  excepciones traduciria en un `500` confuso. Se verifica explicitamente
  antes de intentar el borrado, sugiriendo desactivar/deshabilitar
  (borrado logico, ya soportado desde antes) como alternativa.

- **Notificacion asincrona con `@TransactionalEventListener(AFTER_COMMIT)`
  + `@Async`, no solo `@Async` a secas:** publicar el evento dentro de
  la transaccion pero disparar el listener solo despues del commit
  evita enviar un "correo" de una reserva que en realidad no se
  llego a guardar (si algo fallara despues de `reservation.confirm()`
  y la transaccion se revirtiera). `@Async` adicional asegura que ni
  siquiera la espera al commit bloquea el hilo que atiende el request
  HTTP - se verifico end-to-end: la respuesta llega en ~40ms, mientras
  el "envio de correo" (simulado con 2 segundos de latencia) corre en
  un hilo aparte (`async-notif-*`) sin afectar la respuesta.

- **Chain of Responsibility (GoF) para validaciones antes de
  confirmar una reserva:** 3 validadores encadenados
  (`SpaceActiveValidator`, `UserEnabledValidator`,
  `ReservationNotExpiredValidator`), cada uno revisando UNA regla y
  delegando al siguiente. La alternativa (varios `if` seguidos en el
  servicio) mezclaria todas las reglas en un solo lugar, dificultando
  agregar/quitar/reordenar validaciones sin arriesgar romper las demas.
  `UserEnabledValidator` queda como red de seguridad adicional: con la
  cascada de cancelacion ya no deberia dispararse en el flujo normal,
  pero protege contra futuros caminos que deshabiliten un usuario sin
  pasar por `UserServiceImpl.setEnabled`.

---

## Que quedo fuera de alcance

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
- Restriccion de exclusion a nivel de base de datos (PostgreSQL
  `EXCLUDE USING gist`) como alternativa/complemento al locking
  pesimista para solapamientos — el locking pesimista ya cumple el
  requisito, esto seria una capa extra de robustez con mas tiempo.
- El endpoint de "confirmar" reserva (Fase 3, ya verificado) hoy solo
  cambia el estado. Se va a enriquecer en fases posteriores:
  notificacion asincrona (Fase 4) y validacion de pago con Circuit
  Breaker (Fase 5).
- Transicion automatica a `COMPLETED` (ej. por tiempo, cuando ya paso
  el `endTime` de una reserva `CONFIRMED`): el metodo `complete()` ya
  existe en el patron State, pero no hay un endpoint ni un job
  automatico que lo dispare todavia.

- **Reintentos automaticos de pago para reservas en `PENDING_PAYMENT`**
  (patron conocido en la industria como "dunning"): actualmente, si el
  pago no se pudo validar, la reserva queda en `PENDING_PAYMENT` y es
  el propio usuario quien debe volver a llamar a `confirm()` para
  reintentar. Un diseno mas robusto tendria un job programado
  (`@Scheduled`) que revise periodicamente las reservas en
  `PENDING_PAYMENT`, consulte el estado del `CircuitBreaker` via
  codigo (no solo Actuator) y solo reintente si esta `CLOSED`, con un
  limite de intentos (ej. 3) antes de cancelar automaticamente la
  reserva por fallo persistente. Requeriria un campo nuevo en
  `Reservation` (contador de intentos). Se dejo fuera de alcance por
  tiempo, priorizando profundidad en lo ya construido sobre agregar
  una pieza mas de infraestructura.

- **Editar una reserva existente (cambiar horario/espacio) en vez de
  cancelar y crear una nueva:** el enunciado solo pide que un USER
  pueda "crear, consultar y cancelar" sus reservas — no editar, asi
  que no se construyo. Si se agregara en el futuro, deberia limitarse
  UNICAMENTE a reservas en estado `PENDING`: `CONFIRMED` y `CANCELLED`
  son estados finales que no deben modificarse, y `PENDING_PAYMENT` es
  una fase intermedia que ya involucra un proceso de pago en curso
  (editar el horario ahi complicaria el monto ya validado). Editar una
  reserva `PENDING` reutilizaria casi toda la logica de `create()`
  (locking del espacio, verificacion de solapamiento, recalculo de
  costo), asi que seria un esfuerzo moderado, no trivial pero
  manejable con mas tiempo.

- **Reporte de ocupacion mas detallado** (desglose dia por dia,
  ranking de espacios mas/menos usados, tendencias a lo largo del
  tiempo): el enunciado pide especificamente "ocupacion (%) de cada
  espacio en un rango de fechas" - eso es exactamente lo que devuelve
  el endpoint actual (un numero agregado por espacio para todo el
  rango). Un desglose diario requeriria iterar cada dia del rango y
  calcular ocupacion por dia por espacio (mas computo, y una forma de
  respuesta mas anidada) - una extension razonable con mas tiempo, pero
  fuera del alcance literal pedido.

`_(lista final, con las 8 fases completas — ver "Checklist de listo para produccion" abajo para el detalle de que capa de infraestructura de despliegue queda fuera de este alcance)_`

---

## Checklist de "listo para produccion"

El enunciado pide una base de codigo "lista para produccion, no un
prototipo". Vale la pena ser honesto sobre que significa eso realmente:
tener buenas practicas de codigo (lo que si se construyo) no es lo
mismo que tener infraestructura completa de despliegue real (que esta
fuera del alcance de una prueba tecnica local). Esta seccion traza esa
linea explicitamente.

### Lo que si esta cubierto

| Area | Que se hizo |
|---|---|
| Configuracion | Perfiles `dev`/`prod` con comportamiento distinto (`ddl-auto`, logging), fail-fast si faltan variables de entorno criticas en prod (sin valores por defecto peligrosos) |
| Seguridad | JWT + BCrypt, revalidacion de cuenta deshabilitada en CADA request (no solo en el login), autorizacion basada en roles, CORS/CSRF razonados explicitamente, ningun stack trace se filtra al cliente |
| Resiliencia | Circuit Breaker con fallback y timeouts configurados, no un simple try/catch |
| Concurrencia | Locking pesimista real para evitar condiciones de carrera, limites transaccionales correctos |
| Observabilidad | Actuator con health/metrics/circuitbreakers, logs con niveles distintos por entorno |
| Contenedores | Imagen `distroless` sin privilegios de root, multi-stage build (el JDK completo nunca llega a la imagen final) |
| Calidad de codigo | DTOs (nunca se exponen entidades JPA), validacion centralizada, manejo de errores uniforme, 93% de cobertura de tests |

### Lo que NO esta cubierto (y por que)

| Area | Que faltaria | Por que no se hizo |
|---|---|---|
| Migraciones de esquema | Flyway/Liquibase — hoy `ddl-auto=validate` en prod exige aplicar el DDL manualmente antes de desplegar | Fuera de alcance por tiempo, documentado desde la Fase 1 |
| Gestion de secretos | Los secretos hoy van por variables de entorno planas, no por un vault (AWS Secrets Manager, HashiCorp Vault, etc.) | No pedido por el enunciado |
| CI/CD | No hay pipeline automatizado (ej. GitHub Actions) que corra tests y construya la imagen en cada push | No pedido por el enunciado |
| Rate limiting | Los endpoints de login/registro no tienen limite de intentos — vulnerable a fuerza bruta en un entorno expuesto a internet | No pedido por el enunciado |
| Observabilidad avanzada | Sin tracing distribuido (OpenTelemetry) ni metricas exportadas a Prometheus/Grafana — solo lo que Actuator da por defecto | No pedido por el enunciado |
| Cache distribuido | `ConcurrentMapCacheManager` es en memoria, local a cada instancia — con 2+ instancias de la API corriendo (escalado horizontal), cada una tendria su propio cache desincronizado | Documentado como limitacion conocida (ver seccion de cache) |
| HTTPS/TLS | La app corre en HTTP plano — en un despliegue real esto lo terminaria un load balancer/reverse proxy delante, no la app misma | Fuera del alcance de una prueba tecnica local |

**Conclusion honesta:** el codigo aplica de forma consistente practicas
que SI importan en produccion (nada de detalles cosmeticos ignorados a
proposito), pero un despliegue real necesitaria ademas la capa de
infraestructura de la segunda tabla — que no es parte de lo que evalua
esta prueba tecnica.

---

## Roadmap / Fases

| Fase | Contenido | Estado |
|---|---|---|
| 1 | Gestion de usuarios (entidades, JWT, CRUD admin, perfiles, excepciones) | ✅ Funcionalmente completa — tests unitarios diferidos a Fase 7 |
| 2 | Gestion de espacios (CRUD) | ✅ Funcionalmente completa — tests unitarios diferidos a Fase 7 |
| 3 | Reservas + patron State | ✅ Funcionalmente completa — tests unitarios diferidos a Fase 7 |
| 4 | Notificacion asincrona + Chain of Responsibility | ✅ Funcionalmente completa — tests unitarios diferidos a Fase 7 |
| 5 | Validacion de pago externa + Circuit Breaker (Resilience4j) | ✅ Funcionalmente completa — tests unitarios diferidos a Fase 7 |
| 6 | Reporte de ocupacion + cache | ✅ Funcionalmente completa — tests unitarios diferidos a Fase 7 |
| 7 | Testing (unitarios de todas las fases + integracion con Testcontainers) | ✅ Completa — 93% cobertura de instrucciones, 91% de ramas (JaCoCo) |
| 8 | Dockerizacion final, Postman/.http, README final | ✅ Completa — construida progresivamente en cada fase, no al final |

---

## Coleccion Postman / .http

`postman/Coworking-Reservation-API.postman_collection.json` — importar
directo en Postman. Incluye variables `{{adminToken}}` y `{{userToken}}`
(ambas se autocompletan solas segun el rol devuelto al hacer Login o
Registro, sin pisarse entre si — dos sesiones JWT pueden convivir al
mismo tiempo). Cubre: Sistema (health check), Autenticacion, Usuarios
(solo ADMIN), Espacios, Reservas (incluye casos de solapamiento,
validacion, y transiciones de estado invalidas), Circuit Breaker
(Pagos) — mock de pago, estado y eventos del circuito, y reintento
de reservas en PENDING_PAYMENT con filtrado automatico por script —
y Reportes (ocupacion por espacio, con casos de permisos y validacion).