# Sistema de préstamo y reserva de equipos tecnológicos

Este documento define el alcance verificable del proyecto académico. El equipo construirá una aplicación web para consultar unidades disponibles y gestionar solicitudes de préstamo/reserva de equipos de laboratorio universitario.

## Alcance y decisiones

- **Backend:** Java, Spring Boot y Maven. **Frontend:** React y TypeScript. **Base de datos:** PostgreSQL.
- **Arquitectura:** hexagonal, organizada en `domain`, `application`, `ports` y `adapters`; las dependencias apuntan hacia el dominio.
- **Functional Core / Imperative Shell:** el core contiene reglas deterministas sin acceso a infraestructura; HTTP, persistencia/JPA, UI y límites transaccionales pertenecen al shell/adaptadores. No se exige que las clases administradas por Spring sean puras.
- El catálogo administra **unidades identificables** (por ejemplo, cada laptop o proyector), no solo cantidades agregadas.
- Se usan datos ficticios o sintéticos. La autenticación y autorización con Spring Security son obligatorias; el entorno proveerá cuentas sintéticas/de demostración. No se deben ingresar datos personales reales.
- **Autenticación** verifica quién inició sesión; **autorización** determina qué acciones y datos puede usar según su perfil y propiedad.
- Se elige sesión server-side con cookie de sesión protegida e integración segura con la SPA. La aplicación React no almacenará contraseñas ni tokens de sesión en `localStorage`; se recomienda mismo origen o proxy de desarrollo para evitar CORS innecesario.
- Un préstamo vencido que siga activo bloquea nuevas solicitudes del mismo solicitante. Una solicitud futura aprobada reserva la unidad durante su periodo.

## Requisitos funcionales

| ID | Requisito verificable |
|---|---|
| FR-01 | El perfil `LABORATORISTA` podrá crear, consultar, editar y desactivar unidades de equipo. Cada unidad tendrá identificador único, nombre/tipo, descripción opcional y estado operativo (activa o fuera de servicio). No se borrarán físicamente unidades con historial. |
| FR-02 | El perfil `SOLICITANTE` podrá registrar una solicitud con identificador de unidad, fecha/hora de inicio y fin, y motivo opcional. La identidad/propiedad de la solicitud se derivará en el servidor de la sesión autenticada; el servidor no aceptará un `userId` del cliente como propietario. Validará inicio anterior al fin y periodo válido. |
| FR-03 | `SOLICITANTE` solo podrá listar y buscar sus solicitudes; `LABORATORISTA` podrá listar todas y buscar/filtrar por estado, unidad, solicitante sintético y rango de fechas. Los resultados mostrarán periodo y estado. |
| FR-04 | `LABORATORISTA` podrá aprobar o rechazar una solicitud pendiente. `SOLICITANTE` podrá cancelar solo una solicitud propia pendiente o aprobada. Toda acción no permitida por transición o autorización será rechazada sin cambiar datos. |
| FR-05 | Solo `LABORATORISTA` podrá registrar la entrega de una solicitud aprobada y su devolución. La entrega solo se registra una vez; la devolución solo procede después de la entrega. |
| FR-06 | El sistema permitirá consultar el estado actual de cada unidad y su disponibilidad para un periodo indicado. Una unidad estará disponible solo si está activa, operativa y no tiene otra solicitud aprobada/entregada cuyo periodo se traslape. |
| FR-07 | El sistema rechazará la creación o aprobación de una solicitud cuyo periodo se traslape con otra solicitud aprobada o préstamo entregado de la misma unidad. Dos periodos que solo se tocan en un extremo (fin igual a inicio) no se traslapan. |
| FR-08 | El sistema rechazará una solicitud nueva cuando el solicitante sintético tenga un préstamo entregado, no devuelto y vencido al momento de la evaluación. La regla se evaluará con una fecha/hora inyectable al core para que sea determinista en pruebas. |
| FR-09 | El sistema conservará el historial de solicitudes y sus cambios de estado, incluyendo marcas de tiempo de aprobación/rechazo, cancelación, entrega y devolución cuando correspondan. |
| FR-10 | El sistema expondrá `GET /api/health` con una respuesta de éxito cuando la aplicación esté lista para atender solicitudes; en la prueba integrada la comprobación incluirá la conexión con la base de datos de prueba. |
| FR-11 | El sistema ofrecerá login/logout con cuentas sintéticas/de demostración provistas al entorno y perfiles `SOLICITANTE` y `LABORATORISTA`. No habrá registro público. Las contraseñas se almacenarán con un `PasswordEncoder` adaptativo de Spring Security; nunca en texto plano, ni se incluirán secretos reales versionados o credenciales reales en fixtures. |
| FR-12 | Las rutas y datos se protegerán por perfil y propiedad: anónimo recibe HTTP 401; usuario autenticado sin permiso recibe HTTP 403. `SOLICITANTE` no podrá consultar ni cancelar solicitudes ajenas, y `LABORATORISTA` será el único perfil con administración de catálogo, listado global y decisión/registro de entrega y devolución. La identidad del propietario se obtiene exclusivamente de la autenticación del servidor. |

### Acceso por perfil

| Acción | SOLICITANTE | LABORATORISTA |
|---|---|---|
| Crear solicitud | Sí; propietario derivado de la sesión | No requerido |
| Consultar/cancelar solicitud | Solo propias | Todas; no cancela en nombre del solicitante |
| Administrar catálogo | No | Sí |
| Aprobar/rechazar | No | Sí |
| Registrar entrega/devolución | No | Sí |

### Estados y transiciones

| Estado actual | Acción | Estado resultante | Condición |
|---|---|---|---|
| Pendiente | Aprobar | Aprobada | Unidad operativa; sin traslape; solicitante elegible |
| Pendiente | Rechazar | Rechazada | Siempre |
| Pendiente | Cancelar | Cancelada | Siempre |
| Aprobada | Cancelar | Cancelada | Antes de la entrega |
| Aprobada | Registrar entrega | Entregada | En el inicio o durante el periodo aprobado; unidad operativa |
| Entregada | Registrar devolución | Devuelta | Siempre; registrar fecha/hora efectiva |

`Rechazada`, `Cancelada` y `Devuelta` son terminales. Cualquier transición omitida en la tabla es inválida. Una solicitud pendiente no bloquea disponibilidad; una aprobada y una entregada sin devolver sí bloquean los periodos traslapados. Un préstamo devuelto deja de bloquear disponibilidad, pero mantiene su historial.

## Requisitos no funcionales

| ID | Requisito verificable |
|---|---|
| NFR-01 | El backend se construirá y ejecutará con Maven; el repositorio incluirá `pom.xml` y el README documentará comandos reproducibles de compilación y pruebas Maven. |
| NFR-02 | El frontend usará React y TypeScript, con un gestor de paquetes declarado mediante su archivo de bloqueo. El README documentará los comandos de instalación, ejecución y pruebas disponibles. |
| NFR-03 | PostgreSQL será la base de datos de la aplicación. El esquema y configuración de conexión necesarios para levantarla localmente estarán documentados; las credenciales de ejemplo no contendrán secretos reales. |
| NFR-04 | La estructura respetará arquitectura hexagonal: dominio sin dependencias de Spring, JPA, HTTP ni UI; aplicación coordina casos de uso mediante puertos; adaptadores implementan entradas/salidas. Las dependencias de código apuntarán hacia el dominio. |
| NFR-05 | Las reglas deterministas (validaciones, disponibilidad, traslapes y transiciones) serán evaluables en un Functional Core sin reloj del sistema, red, base de datos ni framework. El shell inyectará los datos variables y realizará efectos externos. |
| NFR-06 | Los errores de validación, transición inválida, conflicto de disponibilidad y recurso inexistente se comunicarán explícitamente al consumidor; no se informará éxito si la operación fue rechazada. |
| NFR-07 | Los datos aceptados y el historial deberán persistir en PostgreSQL tras reiniciar la aplicación. Las operaciones que cambian estado y su historial asociado deberán ser consistentes ante fallo. |
| NFR-08 | Las pruebas unitarias del core se ejecutarán sin framework, mocks ni base de datos. Las pruebas de casos de uso usarán repositorios fake/en memoria, que pueden conservar datos durante el test, pero no constituyen persistencia PostgreSQL ni duradera. |
| NFR-09 | Las pruebas de integración de adaptadores verificarán persistencia real contra una instancia PostgreSQL aislada de prueba; no usarán una base compartida de producción ni datos reales. |
| NFR-10 | Las pruebas web/controlador sustituirán los puertos de aplicación por implementaciones de prueba y verificarán contratos HTTP y errores. Una prueba smoke integrada verificará `GET /api/health` y un flujo de reserva, entrega y devolución contra PostgreSQL de prueba. Las pruebas de UI son adicionales, no reemplazan estas pruebas. |
| NFR-11 | El README describirá propósito, alcance, arquitectura, prerequisitos, configuración local, ejecución backend/frontend, pruebas y límites conocidos. Incluirá cómo usar exclusivamente datos ficticios. |
| NFR-12 | La entrega será por equipo e incluirá repositorio, README, PDF con el enlace al repositorio y al video, y evidencia de aportes individuales. El video contará con participación de todas las personas del equipo, que explicarán y defenderán decisiones y funcionamiento. |
| NFR-13 | El proyecto se vinculará con Unit 5 y documentará el uso responsable de IA: herramientas utilizadas, usos relevantes y verificación humana. No se atribuirá a IA trabajo no revisado ni se incluirán datos personales en prompts o evidencias. |
| NFR-14 | La sesión será server-side y la integración React usará cookie de sesión de forma segura. Las peticiones que cambian estado conservarán protección CSRF de Spring Security; el backend rechazará peticiones mutantes sin token CSRF válido y CSRF no se desactivará para simplificar. React obtendrá un token vigente mediante el mecanismo que exponga el backend antes de cada petición mutante y obtendrá/actualizará el token tras login y logout, porque esos eventos pueden limpiar el token anterior. No se fija endpoint ni API concreta. Se recomienda mismo origen/proxy de desarrollo, sin exigir despliegue cloud. |
| NFR-15 | El README explicará la provisión segura de cuentas sintéticas, login/logout, perfiles, protección CSRF, configuración local y respuestas 401/403. No incluirá contraseñas reales, secretos versionados ni credenciales reales en fixtures. Se excluirán OAuth2, SSO, MFA, restablecimiento por correo y registro público. |
| NFR-16 | Las pruebas cubrirán 401 anónimo, 403 por perfil equivocado, acceso permitido por perfil y aislamiento de propiedad. Las reglas de autorización se probarán unitariamente si están separadas como reglas puras; pruebas de integración verificarán login real, hashing con `PasswordEncoder`, CSRF con token válido y rechazo de token ausente/inválido, además de renovación/obtención del token después de login y logout cuando el flujo lo requiera, con Spring Security y cuentas sintéticas. Pruebas HTTP/web con usuario simulado comprueban autorización, pero no demuestran hashing real, login real ni persistencia. |

## Matriz mínima de pruebas

| Nivel | Qué verifica | Doble/infraestructura |
|---|---|---|
| Unitarias del core | Reglas, transiciones, límites de periodo, traslapes y vencimiento | Sin framework, mocks ni DB |
| Casos de uso | Coordinación de aprobación, rechazo, cancelación, entrega/devolución y consultas | Fake o repositorio en memoria; solo durante el test |
| Integración de adaptadores | Mapeo y persistencia, incluidas restricciones relevantes | PostgreSQL de prueba aislado |
| Web/controladores | Rutas, validación, 401 anónimo, 403 por perfil, permisos correctos y aislamiento de propiedad | Puerto de aplicación sustituido; mock-user comprueba autorización, no login/hash/persistencia reales |
| Integración de seguridad | Login/logout, hashing mediante `PasswordEncoder`, sesión; rechazo de mutaciones sin token CSRF o con token inválido; aceptación con token válido y obtención/renovación del token después de login/logout cuando aplique | Spring Security integrado y cuentas sintéticas; verificar hashing y login reales, no solo mock-user |
| Smoke integrado | `GET /api/health` y ciclo reserva/aprobación/entrega/devolución | Aplicación integrada y PostgreSQL de prueba |
| UI (adicional) | Interacciones esenciales y presentación de errores/estados | Herramientas de prueba de UI, si el equipo las incorpora |

**Importante:** un fake o mock demuestra el comportamiento del caso probado contra ese doble; no demuestra que JPA, el esquema o PostgreSQL real persistan correctamente. Un HTTP/web test con mock-user demuestra autorización bajo ese usuario simulado, pero no demuestra hashing, autenticación/login real ni persistencia.

## Criterios de aceptación

1. Un evaluador puede seguir el README para compilar/ejecutar el backend y frontend y levantar PostgreSQL sin depender de servicios externos.
2. Se puede crear y consultar una unidad, registrar una solicitud y verla mediante listado/búsqueda/filtros.
3. Una solicitud pendiente puede aprobarse, rechazarse o cancelarse según la tabla; se rechazan explícitamente las transiciones inválidas.
4. Dos solicitudes de la misma unidad con periodos traslapados no pueden quedar aprobadas; periodos contiguos donde fin = inicio sí pueden aprobarse.
5. Una unidad fuera de servicio no puede aprobar nuevas solicitudes ni registrar entrega.
6. El solicitante con préstamo entregado, vencido y no devuelto no puede crear otra solicitud; devolverlo elimina ese bloqueo sin eliminar el historial.
7. La entrega y devolución solo ocurren en el orden permitido y quedan reflejadas en estado e historial.
8. La matriz mínima se evidencia con pruebas de cada nivel aplicable; las pruebas con fake/en memoria no se presentan como pruebas de PostgreSQL.
9. El smoke test usa PostgreSQL de prueba, comprueba salud y recorre una solicitud hasta devolución.
10. La entrega contiene repositorio, README, PDF con enlaces solicitados, video con participación y defensa de todas las personas, evidencia de contribuciones y nota de uso responsable de IA vinculada a Unit 5.
11. El acceso anónimo recibe 401; un usuario autenticado con perfil incorrecto recibe 403; las acciones permitidas por perfil funcionan y un solicitante no puede consultar ni cancelar solicitudes de otra cuenta, incluso si manipula identificadores enviados por el cliente.
12. El login/logout funciona con cuentas sintéticas, el servidor deriva el propietario desde la sesión, las contraseñas usan un `PasswordEncoder` adaptativo, y CSRF se verifica para peticiones que cambian estado sin desactivarlo: sin token o con token inválido se rechazan; React obtiene/actualiza el token después de login/logout antes de la siguiente mutación.

## Fuera de alcance

OAuth2, SSO, MFA, restablecimiento de contraseña por correo, correo electrónico y registro público; pagos; notificaciones; dispositivos o lectores de código de barras; despliegue en nube; APIs externas; uso de datos personales reales.

## Referencias oficiales

- [Spring Security Reference](https://docs.spring.io/spring-security/reference/)
- [Spring Security Password Storage](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html)
