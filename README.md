# Préstamo y reserva de equipos tecnológicos

Aplicación web para consultar unidades de equipo de un laboratorio universitario (cada laptop, proyector…) y gestionar solicitudes desde la reserva hasta la devolución. Proyecto de equipo – Unit 5.

> **Estado:** esqueleto inicial. El reparto de trabajo, la checklist de requisitos y el contrato de API están en [`docs/PLAN-EQUIPO.md`](docs/PLAN-EQUIPO.md). Alcance completo: [`requisitos-proyecto.md`](requisitos-proyecto.md).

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

Abrir http://localhost:5173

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

## Fuera de alcance

OAuth2, SSO, MFA, restablecimiento de contraseña por correo, correo electrónico, registro público, pagos, notificaciones, lectores de código de barras, despliegue en nube y APIs externas.

## Equipo

| Integrante | Aporte |
|---|---|
| Elkin | Dominio, casos de uso y seguridad |
| Andy | Persistencia, API REST y pruebas de integración |
| Maite | Frontend y documentación |

## Uso responsable de IA

Ver [`docs/USO-IA.md`](docs/USO-IA.md) (pendiente).
