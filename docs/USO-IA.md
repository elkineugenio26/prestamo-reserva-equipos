# Uso responsable de IA

> Borrador preparado para el equipo. **Cada integrante debe revisarlo y completar su párrafo con sus propias palabras** antes de la entrega: la nota tiene que describir lo que de verdad pasó.

## Herramientas utilizadas

| Herramienta | Uso |
|---|---|
| Claude Code (Anthropic), en la app de escritorio | Propuesta de estructura del proyecto y reparto de tareas, generación de código del backend, del frontend y de las pruebas, redacción de documentación y apoyo con Git/GitHub |

## Usos relevantes

- **Planificación:** convertir `requisitos-proyecto.md` en una checklist y en un reparto de tareas por integrante (`docs/PLAN-EQUIPO.md`), incluido el contrato de API para trabajar en paralelo.
- **Código:** dominio y casos de uso, seguridad con Spring Security, persistencia JPA y esquema PostgreSQL, controladores REST y pantallas React.
- **Pruebas:** pruebas del core, de casos de uso con repositorios en memoria, de seguridad, web, de adaptadores con Testcontainers y la prueba smoke.
- **Documentación:** README, guías internas y este borrador.

## Verificación humana

- Todo el código entró a `main` por Pull Request (`main` está protegida). Los PR de persistencia y de frontend los revisó y aprobó otro integrante antes de fusionarse.
- Se ejecutó la batería completa de pruebas (`.\mvnw.cmd test`): 111 pruebas en verde, incluidas las que usan PostgreSQL real.
- La verificación con PostgreSQL real **encontró dos errores** en el código generado para la persistencia que no aparecían sin base de datos (repositorios Spring Data no registrados y configuración de la prueba de adaptadores). Se corrigieron antes del commit. Esto muestra por qué los mocks y fakes no bastan para probar JPA y el esquema.
- El frontend se probó a mano con el backend y PostgreSQL: login correcto e incorrecto, aislamiento entre solicitantes, reserva, aprobación, error claro al intentar entregar antes del periodo, entrega, devolución, historial y logout.
- Un agente de IA de otro editor se activó sin intención en un equipo y modificó la versión de Java del proyecto; el cambio se detectó al revisar el estado de Git y se descartó.

## Relación con los aprendizajes de Unit 5

- **Autenticación vs. autorización:** la IA propuso las reglas, pero comprobamos con pruebas que un anónimo recibe 401, un perfil equivocado 403, y que un solicitante nunca ve solicitudes ajenas.
- **CSRF y sesión:** verificamos que el backend rechaza mutaciones sin token o con token inválido y que el token cambia tras login y logout.
- **Arquitectura hexagonal y Functional Core:** revisamos que el dominio no dependa de Spring ni lea el reloj (lo vigila `DomainPurityTest`).
- **Niveles de prueba:** entendimos qué demuestra cada nivel y qué no (un mock-user no prueba hashing ni persistencia).

## Datos y privacidad

No se usaron datos personales reales en los prompts ni en el proyecto. Las cuentas, unidades y fechas son inventadas.

## Reflexión individual

- **Elkin:** _(completar: qué pidió a la IA, qué revisó o cambió, qué aprendió)_
- **Andy:** _(completar)_
- **Maite:** _(completar)_
