# Plan de equipo y checklist de requisitos

Documento de trabajo interno. Fuente de verdad del alcance: [`requisitos-proyecto.md`](../requisitos-proyecto.md).

## 1. Reparto del trabajo

| Integrante | Dificultad | Bloque | Orden |
|---|---|---|---|
| **ELKIN** | Alta | Núcleo de dominio (Functional Core), puertos, casos de uso y **Spring Security** (login/logout, sesión, CSRF, 401/403, `PasswordEncoder`) | **Primero**: los demás dependen de sus puertos y modelos |
| **ANDY** | Media-alta | Adaptadores: **PostgreSQL/JPA + Flyway**, **controladores REST**, manejo de errores HTTP, pruebas de integración con Testcontainers y **smoke test** | Empieza cuando Elkin publique `domain` + `ports` (puede adelantar el esquema SQL) |
| **MAITE** | Suave | **Frontend React + TypeScript** (pantallas, filtros, cliente HTTP con CSRF ya preparado), README final, nota de uso de IA, PDF | En paralelo desde el día 1, usando el contrato de API de la sección 4 |

> Todos participan en el video explicando **su** parte. Cada uno trabaja en su rama y abre Pull Request a `main`: eso es la evidencia de contribución individual.

### Ramas sugeridas
- `elkin/domain-core`, `elkin/security`
- `andy/persistence`, `andy/web-api`
- `maite/frontend`, `maite/docs`

---

### ELKIN — Núcleo, casos de uso y seguridad (lo más complejo)

**Paquetes:** `domain`, `ports`, `application`, `adapters/in/security`, `config`.

1. **Dominio puro** (sin Spring, JPA ni `LocalDateTime.now()`):
   - `Unit` (id, nombre/tipo, descripción, `OperationalStatus` OPERATIVA/FUERA_DE_SERVICIO, `active`).
   - `LoanRequest` (id, unitId, requesterUsername, `Period`, motivo, `RequestStatus`, marcas de tiempo).
   - `Period` (inicio < fin; `overlaps()` con fin = inicio **no** traslapa).
   - `RequestStatus` + máquina de estados: PENDIENTE → APROBADA/RECHAZADA/CANCELADA; APROBADA → CANCELADA/ENTREGADA; ENTREGADA → DEVUELTA. El resto lanza `InvalidTransitionException`.
   - Reglas: `AvailabilityPolicy` (traslape con APROBADA/ENTREGADA), `EligibilityPolicy` (préstamo entregado, vencido y no devuelto bloquea), entrega solo con unidad operativa y `now` dentro del periodo.
   - `StatusChange` para el historial (FR-09).
   - El "ahora" se recibe como parámetro (`Instant now`) → determinista.
2. **Puertos**: `ports/in` (casos de uso) y `ports/out` (`UnitRepository`, `LoanRequestRepository`, `UserAccountRepository`, `ClockPort`).
3. **Casos de uso** en `application`: crear/editar/desactivar unidad, consultar disponibilidad, crear solicitud, aprobar, rechazar, cancelar, entregar, devolver, listar/buscar con filtros. La propiedad se valida aquí (el solicitante solo ve/cancela lo suyo).
4. **Seguridad** (`SecurityConfig`): sesión server-side, CSRF en sesión con endpoint `GET /api/auth/csrf`, login (formulario) y logout con respuestas JSON, entry point 401 y access denied 403, `PasswordEncoder` (`DelegatingPasswordEncoder` / bcrypt), cuentas sintéticas sembradas al arrancar con contraseña tomada de variable de entorno.
5. **Pruebas**:
   - Unitarias del core: JUnit puro, sin mocks (traslapes, contiguos, transiciones, vencimiento).
   - Casos de uso: repositorios en memoria (`InMemory...Repository`) en `src/test`.
   - Integración de seguridad: login real con hash, logout, sesión, CSRF ausente/inválido → 403, válido → OK, token renovado tras login/logout.

### ANDY — Persistencia, API REST y pruebas de integración (medio-difícil)

**Paquetes:** `adapters/out/persistence`, `adapters/in/web`, `src/main/resources/db/migration`.

1. **Esquema Flyway** `V1__schema.sql`: `app_user`, `equipment_unit`, `loan_request`, `loan_request_history` (índices por unidad/estado/solicitante).
2. **Entidades JPA + mappers** a modelos de dominio; adaptadores que implementan los puertos `out`. Nada de JPA dentro de `domain`.
3. **Controladores REST** según el contrato (sección 4), DTOs de entrada/salida, validación (`@Valid`), `@RestControllerAdvice` que traduce excepciones de dominio a 400/404/409.
4. **Transacciones** (`@Transactional`) en el shell: el cambio de estado y su historial se guardan juntos (NFR-07).
5. **Pruebas**:
   - Integración de adaptadores contra PostgreSQL aislado (Testcontainers).
   - Web/controladores con `@WebMvcTest` + puertos sustituidos + `@WithMockUser`: 401 anónimo, 403 perfil incorrecto, permitido por perfil, aislamiento de propiedad.
   - **Smoke**: `GET /api/health` (incluye DB) + ciclo reservar → aprobar → entregar → devolver contra PostgreSQL de prueba.

### MAITE — Frontend y documentación (suave)

**Carpeta:** `frontend/`, `README.md`, `docs/`.

1. Pantallas: Login, Catálogo de unidades (con estado y botón "ver disponibilidad"), Nueva solicitud, Mis solicitudes (SOLICITANTE), Todas las solicitudes con filtros (LABORATORISTA), botones de acción según estado y perfil, Administrar catálogo (LABORATORISTA).
2. Usar `src/api/client.ts` (ya preparado): pide el token CSRF antes de cada mutación y tras login/logout. **Nunca** usar `localStorage` para contraseñas o tokens.
3. Mostrar errores claros que devuelve el backend (`{ code, message }`).
4. Documentación: completar README, `docs/USO-IA.md`, PDF final con enlaces (repositorio + video) y evidencia de PRs de cada integrante.
5. (Opcional) Pruebas de UI con Vitest + Testing Library.

---

## 2. Dependencias entre partes

```
ELKIN: domain + ports ──┬──> ANDY: persistence + web + tests integración
                        └──> ELKIN: application + security
MAITE: frontend (usa contrato de API, sección 4) ── se conecta al final con lo de ANDY/ELKIN
```

## 3. Checklist de requisitos

### Funcionales
- [ ] FR-01 CRUD de unidades por LABORATORISTA; desactivar sin borrado físico (ELKIN core / ANDY API / MAITE UI)
- [ ] FR-02 Crear solicitud; propietario desde la sesión; inicio < fin (ELKIN)
- [ ] FR-03 Listar/buscar: SOLICITANTE solo propias; LABORATORISTA todas con filtros estado/unidad/solicitante/fechas (ELKIN + ANDY + MAITE)
- [ ] FR-04 Aprobar/rechazar (LAB); cancelar propia pendiente o aprobada (SOL) (ELKIN)
- [ ] FR-05 Entrega una sola vez; devolución solo tras entrega (ELKIN)
- [ ] FR-06 Estado de unidad y disponibilidad por periodo (ELKIN + ANDY)
- [ ] FR-07 Sin traslapes al crear/aprobar; fin = inicio no traslapa (ELKIN)
- [ ] FR-08 Bloqueo por préstamo vencido no devuelto, con reloj inyectable (ELKIN)
- [ ] FR-09 Historial de cambios con marcas de tiempo (ELKIN modelo / ANDY tabla)
- [ ] FR-10 `GET /api/health` con chequeo de DB (ANDY) — *esqueleto ya creado*
- [x] FR-11 Login/logout, cuentas sintéticas, `PasswordEncoder`, sin registro público (ELKIN)
- [ ] FR-12 401 anónimo / 403 sin permiso / propiedad (ELKIN + ANDY)

### No funcionales
- [x] NFR-01 Maven + `pom.xml` + wrapper — *esqueleto*
- [x] NFR-02 React + TS + lockfile — *esqueleto*
- [ ] NFR-03 PostgreSQL documentado (docker-compose ya creado; esquema: ANDY)
- [ ] NFR-04 Hexagonal: dominio sin Spring/JPA/HTTP (ELKIN vigila; opcional ArchUnit)
- [x] NFR-05 Functional Core sin reloj/red/DB (ELKIN)
- [ ] NFR-06 Errores explícitos 400/404/409 (ANDY)
- [ ] NFR-07 Persistencia + consistencia transaccional (ANDY)
- [x] NFR-08 Tests core puros + casos de uso con fakes (ELKIN)
- [ ] NFR-09 Tests de adaptadores con PostgreSQL aislado (ANDY)
- [ ] NFR-10 Tests web + smoke (ANDY)
- [ ] NFR-11 README completo (MAITE)
- [ ] NFR-12 Entrega: repo, README, PDF, video, evidencia (MAITE coordina, todos participan)
- [ ] NFR-13 Nota de uso responsable de IA (MAITE)
- [ ] NFR-14 Sesión server-side + CSRF + React renueva token (ELKIN backend / MAITE frontend)
- [ ] NFR-15 README de seguridad: cuentas, perfiles, CSRF, 401/403 (ELKIN redacta, MAITE integra)
- [x] NFR-16 Tests de seguridad integrados (ELKIN) — falta la parte con PostgreSQL real en el smoke

### Criterios de aceptación (revisar antes de entregar)
- [ ] 1. README permite levantar todo sin servicios externos
- [ ] 2. Crear/consultar unidad, crear solicitud y verla con filtros
- [ ] 3. Transiciones válidas e inválidas
- [ ] 4. Traslapes rechazados, contiguos aceptados
- [ ] 5. Unidad fuera de servicio no aprueba ni entrega
- [ ] 6. Bloqueo por vencido y desbloqueo al devolver (historial intacto)
- [ ] 7. Entrega/devolución en orden y en historial
- [ ] 8. Matriz de pruebas completa y bien etiquetada
- [ ] 9. Smoke con PostgreSQL
- [ ] 10. Entregables (PDF, video, evidencia, nota IA)
- [ ] 11. 401/403/propiedad incluso manipulando IDs
- [ ] 12. Login/logout, propietario por sesión, `PasswordEncoder`, CSRF

## 4. Contrato de API (acordado para trabajar en paralelo)

Base: `/api`. JSON. Fechas en ISO-8601 (`2026-03-01T10:00:00Z`). Errores: `{ "code": "...", "message": "..." }`.

| Método y ruta | Perfil | Descripción |
|---|---|---|
| `GET /api/health` | público | `{ "status": "UP", "db": "UP" }` |
| `GET /api/auth/csrf` | público | `{ "headerName": "X-CSRF-TOKEN", "token": "..." }` (usar siempre `headerName` de la respuesta) |
| `POST /api/auth/login` | público (con CSRF) | `application/x-www-form-urlencoded`: `username`, `password` → `{ username, role }`; 401 `BAD_CREDENTIALS` si falla |
| `POST /api/auth/logout` | autenticado (con CSRF) | 204; invalida la sesión |
| `GET /api/auth/me` | autenticado | `{ username, role }`; 401 si anónimo |
| `GET /api/units` | ambos | lista de unidades |
| `GET /api/units/{id}` | ambos | detalle |
| `GET /api/units/{id}/availability?from=&to=` | ambos | `{ unitId, from, to, available, reason? }` |
| `POST /api/units` | LAB | crear `{ code, name, type, description? }` |
| `PUT /api/units/{id}` | LAB | editar |
| `POST /api/units/{id}/out-of-service` / `/operational` | LAB | cambiar estado operativo |
| `POST /api/units/{id}/deactivate` | LAB | desactivar (sin borrar) |
| `POST /api/requests` | SOL | `{ unitId, startAt, endAt, reason? }` (sin `userId`) |
| `GET /api/requests?status=&unitId=&requester=&from=&to=` | ambos | SOL: solo propias (ignora `requester`); LAB: todas |
| `GET /api/requests/{id}` | SOL (propia) / LAB | detalle; ajena → 404 o 403 (decidir y documentar) |
| `GET /api/requests/{id}/history` | SOL (propia) / LAB | cambios de estado |
| `POST /api/requests/{id}/approve` | LAB | |
| `POST /api/requests/{id}/reject` | LAB | |
| `POST /api/requests/{id}/cancel` | SOL (propia) | |
| `POST /api/requests/{id}/deliver` | LAB | |
| `POST /api/requests/{id}/return` | LAB | |

Códigos: `400` validación, `401` anónimo (`UNAUTHENTICATED`), `403` perfil (`FORBIDDEN`) o CSRF (`CSRF_INVALID`), `404` no existe, `409` traslape / transición inválida / solicitante bloqueado / unidad fuera de servicio.

## 5. Notas de integración (de ELKIN para ANDY y MAITE)

Ya están en `main` tras el PR `elkin/domain-core`:

- **Puertos a implementar (ANDY):** `ports/out/UnitRepository`, `LoanRequestRepository`, `UserAccountRepository`. `save` inserta si `id == null`; `LoanRequestRepository.save` debe guardar también las entradas nuevas de `history`.
- **Casos de uso a llamar desde controladores (ANDY):** `ports/in/UnitCatalogUseCase` y `LoanRequestUseCase`. Ya están registrados como beans transaccionales en `config/UseCaseConfig`; basta con inyectarlos. El controlador construye `Actor(username, role)` desde la sesión (nunca desde el body).
- **Excepciones → HTTP (ANDY, `@RestControllerAdvice`):** todas extienden `DomainException` con `code()`:
  `VALIDATION`→400, `NOT_FOUND`→404, `FORBIDDEN`→403, `INVALID_TRANSITION` / `PERIOD_CONFLICT` / `UNIT_UNAVAILABLE` / `REQUESTER_BLOCKED`→409. Cuerpo: `{ code, message }`.
- **Concurrencia (recomendado, ANDY):** dos aprobaciones simultáneas podrían colarse. En PostgreSQL se puede blindar con una restricción de exclusión:
  `EXCLUDE USING gist (unit_id WITH =, tstzrange(start_at, end_at, '[)') WITH &&) WHERE (status IN ('APROBADA','ENTREGADA'))` (requiere `CREATE EXTENSION btree_gist`).
- **Fakes reutilizables:** `src/test/.../application/fakes` (`InMemory*Repository`, `MutableClock`). Para el smoke conviene sustituir el bean `Clock` por uno controlable.
- **Seguridad (ANDY):** en los controladores declara un parámetro `Actor actor` y se rellena solo desde la sesión (`ActorArgumentResolver`). Las reglas por ruta ya están en `SecurityConfig`; si agregas rutas nuevas, agrégalas ahí (lo no listado bajo `/api` se niega). Falta el adaptador JPA de `UserAccountRepository` (tabla `app_user`: `id`, `username` único, `password_hash`, `role`).
- **Login en React (MAITE):** usa `login()`/`logout()` de `src/api/auth.ts`; el cliente ya pide token CSRF nuevo antes de cada mutación.
- **Estados para la UI (MAITE):** los nombres exactos están en `RequestStatus` y `OperationalStatus` (coinciden con `frontend/src/api/types.ts`).

## 6. Cuentas sintéticas (demo)

| Usuario | Perfil |
|---|---|
| `sol.ana` | SOLICITANTE |
| `sol.beto` | SOLICITANTE |
| `lab.carla` | LABORATORISTA |

La contraseña de demo se define por variable de entorno `DEMO_PASSWORD` (ver `.env.example`); se guarda hasheada con `PasswordEncoder`. Nombres inventados.
