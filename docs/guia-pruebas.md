# Guia de pruebas

Este documento complementa el README: mientras el README explica **por
que** se construyo cada cosa, aqui se explica **como probarlo** y **que
resultado esperar** en cada caso, incluyendo los errores de validacion
y seguridad conocidos que la coleccion de Postman ya cubre.

---

## Preparacion

1. Levanta el proyecto: `docker compose up --build`.
2. Importa `postman/Coworking-Reservation-API.postman_collection.json`
   en Postman.
3. Revisa la pestana **Variables** de la coleccion (clic en el nombre
   de la coleccion → Variables). No necesitas llenar nada a mano —
   `adminToken` y `userToken` se llenan solos al ejecutar los requests
   de registro/login correspondientes (ver "Orden recomendado" abajo).

### Bootstrap de un usuario ADMIN

El registro publico siempre crea usuarios `USER` (por diseno, ver
README). Para tener un ADMIN con el que probar, promueve manualmente
un usuario ya registrado directo en la base de datos:
```sql
UPDATE app_user SET role = 'ADMIN' WHERE username = 'tu_usuario';
```
Despues de esto, vuelve a hacer **Login** con ese usuario para obtener
un token que ya incluya el rol `ADMIN`.

---

## Orden recomendado de ejecucion

1. **Sistema → Health check** — confirma que la app y la base de datos
   estan arriba.
2. **Autenticacion → Registrar usuario** — crea tu primer usuario
   (queda como `USER`). Promuevelo a `ADMIN` con el SQL de arriba, y
   vuelve a hacer **Login** para refrescar `adminToken` con el rol
   correcto.
3. **Autenticacion → Registrar usuario secundario** — crea un segundo
   usuario, que se queda como `USER` normal (llena `userToken`).
4. **Espacios → Crear espacio (ADMIN)** — necesitas al menos un
   espacio activo antes de poder crear reservas.
5. A partir de aqui, cualquier orden dentro de **Reservas**, **Circuit
   Breaker (Pagos)**, y **Reportes** ya deberia funcionar.

---

## Resultados esperados por recurso

### Autenticacion

| Escenario | Codigo esperado | Notas |
|---|---|---|
| Registro valido | `201` | Rol siempre `USER` |
| Login valido | `200` | Devuelve JWT |
| Login con password incorrecta | `401` | Mensaje generico ("Credenciales invalidas"), no revela si fallo el username o el password |
| Login con cuenta deshabilitada | `403` | Mensaje especifico, a diferencia del caso anterior |
| Cualquier request protegido, sin token | `401` | |
| Cualquier request protegido, con token de cuenta deshabilitada DESPUES de emitido | `403` | Se revalida en cada peticion, no solo en el login |

### Usuarios (solo ADMIN)

| Escenario | Codigo esperado | Notas |
|---|---|---|
| CRUD completo como ADMIN | `200`/`204` | |
| Cualquier operacion sin ser ADMIN | `403` | |
| Deshabilitar un usuario con reservas activas | `200` | Sus reservas `PENDING`/`PENDING_PAYMENT`/`CONFIRMED` se cancelan en cascada automaticamente |
| Eliminar un usuario con reservas asociadas (aunque sean historicas) | `409` | Sugiere deshabilitar en vez de eliminar |

### Espacios

| Escenario | Codigo esperado | Notas |
|---|---|---|
| Listar/ver espacios | `200` | Cualquier usuario autenticado, no solo ADMIN |
| Crear/editar/desactivar/eliminar sin ser ADMIN | `403` | |
| Crear un espacio duplicado (mismo nombre + ubicacion) | `409` | Mismo nombre en ubicacion distinta SI se permite |
| Eliminar un espacio con reservas asociadas | `409` | Sugiere desactivar en vez de eliminar |
| Datos invalidos (capacidad negativa, tarifa negativa, etc.) | `400` | |

### Reservas

| Escenario | Codigo esperado | Notas |
|---|---|---|
| Crear reserva valida | `201` | Estado inicial `PENDING` |
| Crear reserva solapada con otra activa del mismo espacio | `409` | Solo cuenta contra reservas no `CANCELLED` |
| Fecha fin antes que fecha inicio | `400` | Validacion cruzada en el DTO |
| Confirmar con pago aprobado | `200` | Estado pasa a `CONFIRMED`, dispara notificacion asincrona |
| Confirmar con Circuit Breaker abierto o pago fallido | `200` | **No falla la peticion** — estado pasa a `PENDING_PAYMENT`, se puede reintentar despues |
| Confirmar una reserva ya `CONFIRMED`/`CANCELLED` | `409` | Se detecta ANTES de llamar al proveedor de pago (no hay cobro duplicado) |
| Confirmar con el espacio ya desactivado | `400` | Chain of Responsibility |
| Confirmar con el horario ya vencido | `400` | Chain of Responsibility |
| Ver/cancelar/confirmar una reserva ajena, sin ser ADMIN | `403` | |
| Listar todas las reservas sin ser ADMIN | `403` | (`/reservations/me` si esta permitido para cualquiera, es solo el listado total el que es ADMIN-only) |

### Circuit Breaker (Pagos)

| Escenario | Que revisar |
|---|---|
| Mock de pago directo (varias veces seguidas) | Mezcla esperada: ~50% aprueba rapido, ~20% lento (4-7s), ~30% falla (`500`) |
| `/actuator/circuitbreakers` | Requiere `adminToken`. Estado esperado: `CLOSED` en reposo, `OPEN` tras varios fallos seguidos, `HALF_OPEN` al reintentar despues de la espera configurada |
| `/actuator/circuitbreakerevents` | Historial completo — buscar eventos `STATE_TRANSITION` para confirmar los cambios de estado |

### Reportes

| Escenario | Codigo esperado | Notas |
|---|---|---|
| Reporte de ocupacion como ADMIN | `200` | Solo cuentan reservas `CONFIRMED`/`COMPLETED` |
| Reporte sin ser ADMIN | `403` | |
| Fecha de inicio posterior a la de fin | `400` | |

---

## Nota sobre resultados no deterministicos

El mock de pago (`PaymentGatewayMockController`) responde de forma
**aleatoria a proposito**, para poder demostrar el Circuit Breaker en
uso real. Esto significa que **algunos resultados de "Confirmar
reserva" van a variar entre ejecuciones** (a veces `CONFIRMED`, a veces
`PENDING_PAYMENT`) — no es un bug, es el comportamiento esperado. Los
tests de integracion automatizados (`ReservationIntegrationTest`)
mockean este cliente especificamente para evitar esta variabilidad y
poder verificar resultados exactos.
