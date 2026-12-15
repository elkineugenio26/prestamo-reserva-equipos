# Préstamo y reserva de equipos tecnológicos

Aplicación web para consultar unidades de equipo de un laboratorio universitario (cada laptop, proyector…) y gestionar solicitudes desde la reserva hasta la devolución. Proyecto de equipo – Unit 5.

> **Estado:** funcional. Backend, persistencia, API REST, seguridad y frontend completos. El reparto de trabajo y el contrato de API están en [`docs/PLAN-EQUIPO.md`](docs/PLAN-EQUIPO.md). Alcance completo: [`requisitos-proyecto.md`](requisitos-proyecto.md).

## Alcance

- **Catálogo** de unidades (cada laptop, proyector…): el LABORATORISTA las crea, edita, marca fuera de servicio u operativas y las desactiva (no se borran).
- **Disponibilidad** de una unidad para un periodo.
- **Solicitudes**: el SOLICITANTE reserva un periodo y puede cancelar las suyas; el LABORATORISTA aprueba o rechaza y registra entrega y devolución.
- **Listado, búsqueda y filtros** por estado, unidad, solicitante y fechas, según el perfil; historial de cambios de estado de cada solicitud.
- Reglas: sin traslapes aprobados en la misma unidad (fin = inicio no traslapa); transiciones de estado válidas; un préstamo entregado y vencido bloquea nuevas solicitudes de ese solicitante; una unidad fuera de servicio no se reserva ni se entrega.

## Tecnologías

| Capa | Tecnología |
|---|---|
| Backend | Java 21+, Spring Boot 4.1, Spring Security, Spring Data JPA, Flyway, Maven (wrapper incluido) |
| Frontend | React 19, TypeScript, Vite (npm, `package-lock.json`) |
| Base de datos | PostgreSQL 17 (Docker) |
| Pruebas | JUnit 5, Spring Boot Test, Spring Security Test, Testcontainers |

## Arquitectura

Arquitectura hexagonal + *Functional Core / Imperative Shell*. Las dependencias apuntan hacia el dominio.

```
backend/src/main/java/edu/unit5/labloans/
├── domain/        Functional Core: modelos y reglas puras (sin Spring/JPA/reloj)
├── ports/
│   ├── in/        Interfaces de casos de uso
│   └── out/       Repositorios y reloj que necesita la aplicación
├── application/   Casos de uso: coordinan dominio y puertos
├── adapters/
│   ├── in/web/        Controladores REST (HTTP)
│   ├── in/security/   Login/logout, CSRF, cuentas sintéticas
│   └── out/persistence/  JPA + PostgreSQL
└── config/        Wiring de Spring y seguridad
```

`DomainPurityTest` falla si alguna clase de `domain` importa Spring/JPA/Jakarta o lee el reloj del sistema.

El frontend también es un adaptador de entrada (UI) y solo habla con el backend por HTTP:

```
frontend/src/
├── api/          client.ts (sesión + CSRF), auth.ts, endpoints.ts, types.ts (contrato de API)
├── pages/        LoginPage, CatalogPage, RequestsPage
├── components/   StatusBadge, ErrorBanner
└── util/         fechas y mensajes de error
```

## Prerrequisitos

- JDK 21 o superior (`java -version`)
- Node.js 20+ y npm
- Docker Desktop (para PostgreSQL local y para las pruebas con Testcontainers)
- No hace falta instalar Maven: se usa `mvnw` / `mvnw.cmd`

## Configuración local

```powershell
copy .env.example .env      # ajustar valores de demo (nunca contraseñas reales)
docker compose up -d        # levanta PostgreSQL en localhost:5432
```

Variables usadas por el backend (con valores por defecto de desarrollo): `DB_URL`, `DB_USER`, `DB_PASSWORD`, `DEMO_PASSWORD`.

Spring Boot no lee el archivo `.env` por sí solo: `docker compose` sí lo usa, pero para el backend hay que definir las variables en la terminal antes de arrancarlo. Como mínimo `DEMO_PASSWORD` (8 caracteres o más, inventada), o no se crean las cuentas de demostración:

```powershell
$env:DEMO_PASSWORD = "una-clave-de-demo-inventada"
```

## Ejecución

**Backend** (puerto 8080):

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Comprobar: `GET http://localhost:8080/api/health` → `{"status":"UP","db":"UP"}`

**Frontend** (puerto 5173, con proxy `/api` → 8080):

```powershell
cd frontend
npm install
npm run dev
```

Abrir http://localhost:5173 e iniciar sesión con `sol.ana`, `sol.beto` (SOLICITANTE) o `lab.carla` (LABORATORISTA) y la contraseña definida en `DEMO_PASSWORD`.

### Uso de la interfaz

| Pantalla | SOLICITANTE | LABORATORISTA |
|---|---|---|
| **Catálogo** | Buscar unidades, consultar disponibilidad de un periodo y reservar (con motivo opcional) | Además: crear y editar unidades, marcarlas fuera de servicio u operativas, desactivarlas |
| **Solicitudes** | Ver solo las propias, filtrarlas, cancelar las pendientes o aprobadas y ver su historial | Ver todas, filtrar también por solicitante, aprobar, rechazar, registrar entrega y devolución |

Los préstamos entregados cuya fecha de fin ya pasó se marcan como **Vencido**. Los errores del backend (traslape, transición inválida, unidad fuera de servicio, solicitante bloqueado, 401/403) se muestran como avisos en pantalla. El frontend solo oculta botones que el perfil no puede usar: el backend vuelve a validar todo.

## Pruebas

```powershell
cd backend
.\mvnw.cmd test          # todas las pruebas (las de integración requieren Docker en marcha)
```

```powershell
cd frontend
npm run lint
npm run build
```

| Nivel | Dónde | Infraestructura |
|---|---|---|
| Unitarias del core | `src/test/.../domain` | Ninguna (JUnit puro) |
| Casos de uso | `src/test/.../application` | Repositorios en memoria (solo durante el test) |
| Adaptadores | `src/test/.../adapters/persistence` | PostgreSQL aislado (Testcontainers) |
| Web/controladores | `src/test/.../adapters/web` | Puertos sustituidos + mock-user |
| Seguridad integrada | `src/test/.../security` | Spring Security real + cuentas sintéticas |
| Smoke | `src/test/.../smoke` | App completa + PostgreSQL de prueba |

## Seguridad

- **Sesión server-side**: cookie `JSESSIONID` (`HttpOnly`, `SameSite=Lax`). React no guarda contraseñas ni tokens en `localStorage`.
- **Login**: `POST /api/auth/login` (formulario `username`, `password`) → `{ username, role }`. **Logout**: `POST /api/auth/logout` → 204 e invalida la sesión. Sesión actual: `GET /api/auth/me`.
- **CSRF activo** (no se desactiva): toda petición que cambia estado, incluidos login y logout, exige el token. Se obtiene con `GET /api/auth/csrf` → `{ headerName, token }` y se envía en esa cabecera. El token cambia tras login y logout; el cliente (`frontend/src/api/client.ts`) pide uno nuevo antes de cada mutación.
- **Contraseñas**: `PasswordEncoder` adaptativo (`DelegatingPasswordEncoder`, bcrypt con prefijo `{bcrypt}`).
- **Respuestas**: anónimo → 401 `UNAUTHENTICATED`; perfil sin permiso → 403 `FORBIDDEN`; token CSRF ausente/inválido → 403 `CSRF_INVALID`. Rutas `/api` no declaradas se niegan.
- **Propiedad**: el usuario de cada acción se toma de la sesión (`Actor`), nunca de un `userId` enviado por el cliente.
- **Cuentas sintéticas**: `sol.ana`, `sol.beto` (SOLICITANTE) y `lab.carla` (LABORATORISTA) se crean al arrancar si existe la variable `DEMO_PASSWORD` (mínimo 8 caracteres), guardadas con hash. Sin esa variable no se crea ninguna. No hay registro público.

| Acción | SOLICITANTE | LABORATORISTA |
|---|---|---|
| Consultar catálogo y disponibilidad | Sí | Sí |
| Administrar catálogo | No (403) | Sí |
| Crear solicitud | Sí | No (403) |
| Ver solicitudes | Solo propias | Todas |
| Cancelar | Solo propias | No (403) |
| Aprobar / rechazar / entregar / devolver | No (403) | Sí |

## Datos

Solo datos inventados o sintéticos. No introducir datos personales reales.

- Las cuentas de demostración tienen nombres inventados y su contraseña la define cada quien en `DEMO_PASSWORD`; no está en el repositorio.
- Las unidades de ejemplo se crean desde la pantalla de catálogo con códigos inventados (`LAP-01`, `PROY-01`…).
- Las pruebas usan sus propias contraseñas sintéticas y su propia base PostgreSQL temporal.

## Límites conocidos

- Las fechas se muestran en la hora local del navegador y se envían al backend en UTC.
- No se puede pedir un periodo que empiece en el pasado, y la entrega solo se registra cuando el periodo ya empezó (en una demo, reservar empezando en unos minutos).
- El estado "vencido" se calcula al consultar; no hay tareas programadas ni notificaciones.
- No hay pruebas automáticas de la interfaz (son opcionales en los requisitos); el frontend se valida con `npm run build` (TypeScript estricto), `npm run lint` y una prueba manual del ciclo completo.
- Sin despliegue en la nube: está pensado para ejecución local.

## Fuera de alcance

OAuth2, SSO, MFA, restablecimiento de contraseña por correo, correo electrónico, registro público, pagos, notificaciones, lectores de código de barras, despliegue en nube y APIs externas.

## Equipo

| Integrante | Aporte |
|---|---|
| Elkin | Dominio, casos de uso y seguridad |
| Andy | Persistencia, API REST y pruebas de integración |
| Maite | Frontend y documentación |

## Uso responsable de IA

Ver [`docs/USO-IA.md`](docs/USO-IA.md).
