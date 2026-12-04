# HomeSecure · Backend

API REST en Spring Boot (Java 21) con arquitectura por capas (`domain`, `application`,
`infrastructure`, `interfaces`). El frontend está en
[front_proyecto](https://github.com/Loa001/front_proyecto) y esta aplicación lo entrega
junto con la API.

## Ejecutar en tu computadora

Requisito: JDK 21 o superior. Clona los dos repositorios **uno al lado del otro**:

```bash
git clone https://github.com/Loa001/front_proyecto.git
git clone https://github.com/Loa001/back_proyecto.git
cd back_proyecto
sh mvnw spring-boot:run     # Windows: .\mvnw.cmd spring-boot:run
```

Abre <http://localhost:8080> y pulsa **Regístrate**. En local los datos se guardan en `data/` (H2).

## Desplegar en Render con Neon

1. En [neon.tech](https://neon.tech) crea un proyecto y copia la cadena `postgresql://…`.
2. En [render.com](https://render.com): **New + → Blueprint** y elige este repositorio.
3. Pega la cadena en `DATABASE_URL`. Las demás variables pedidas pueden quedar vacías.

El `Dockerfile` descarga la rama `main` del frontend al construir. Si cambias solo el
frontend, en Render usa **Manual Deploy** para publicarlo.

## Variables de entorno

| Variable | Para qué sirve |
|---|---|
| `DATABASE_URL` | Conexión a PostgreSQL (Neon) |
| `REMEMBER_ME_KEY` | Mantiene válida la opción «Recordarme» entre reinicios |
| `SESSION_COOKIE_SECURE` | `true` en producción (HTTPS) |
| `APP_TIMEZONE` | Zona horaria (por defecto `America/Lima`) |
| `BREVO_API_KEY`, `MAIL_FROM`, `SUPPORT_EMAIL` | Envío de correos (opcional) |
| `GOOGLE_CLIENT_ID` | Entrar con Google (opcional) |
| `TELEGRAM_BOT_TOKEN` | Avisos por Telegram (opcional) |

Sin Brevo, el código de recuperación de contraseña solo aparece en los logs del servidor.

## Módulos (`src/main/java/com/utp/homesecure`)

| Módulo | Responsabilidad |
|---|---|
| `user` | Cuentas del hogar, roles y cámaras autorizadas |
| `security` | Sesión, registro, Google y recuperación de contraseña |
| `monitoring` | Dispositivos, alarma, incidentes y API para hardware |
| `home` | Preferencias, eventos, automatizaciones, panel y soporte |
| `notification` | Correo (Brevo) y Telegram |
| `shared` | Errores, configuración y utilidades comunes |

## Rutas principales (`/api/v1`)

| Ruta | Uso |
|---|---|
| `auth/*` | `config`, `me`, `register`, `login`, `google`, `forgot`, `verify`, `reset`, `logout` |
| `users` | Administración de usuarios (solo administrador) |
| `devices` | Cámaras y sensores; `POST devices/{id}/events` simula un evento |
| `alarm/arm`, `alarm/disarm`, `alarm/panic` | Control de la alarma |
| `incidents/{id}/confirm`, `incidents/{id}/close` | Atención de incidentes |
| `events`, `events/summary` | Historial y estadísticas |
| `automations` | Reglas automáticas |
| `settings` | Modo, preferencias y clave de dispositivos |
| `dashboard`, `status`, `health` | Panel y estado |
| `support` | Formulario de ayuda |
| `hardware/report` | Reporte de equipos físicos (cabecera `X-Device-Key`) |

El detalle de cada operación está en `/swagger-ui.html`.

Las peticiones que modifican datos usan la sesión y la cabecera `X-XSRF-TOKEN`
(protección CSRF). Las contraseñas llegan por HTTPS y se guardan cifradas con BCrypt en el servidor.

## Pruebas

```bash
sh mvnw test        # Windows: .\mvnw.cmd test
```
