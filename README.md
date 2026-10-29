# Traza

> Que no se te venza ni te falte.

Control de inventario para restaurantes pequeños: avisa qué insumos **vencen** en los
próximos días y cuáles se están **acabando**, sin que haya que aprender un programa nuevo.

Proyecto final de AD6100 Emprendimiento I (UTEC 2026-2).

- Qué es y qué promete: [`docs/producto.md`](docs/producto.md)
- Plan de desarrollo por fases: [`docs/PLAN.md`](docs/PLAN.md)
- Decisiones cerradas (D1–D37): [`docs/decisiones.md`](docs/decisiones.md)
- Cómo desplegar: [`docs/despliegue.md`](docs/despliegue.md)
- Guía para Claude Code: [`CLAUDE.md`](CLAUDE.md)

## Estructura

```
backend/     Spring Boot 3.5 + Java 21 + PostgreSQL (API REST en /api/v1)
frontend/    React 19 + TypeScript + Vite + Tailwind v4
docs/        producto.md, PLAN.md, decisiones.md, despliegue.md, prototipo.pdf
```

## Requisitos

- Java 21 (JDK)
- Node 20 o superior
- PostgreSQL 16+ — nativo, o con `docker compose` desde `backend/`

## Levantar el backend

```bash
cd backend
cp .env.example .env          # y rellenar APP_JWT_SECRET
./mvnw spring-boot:run
```

`backend/.env` está en `.gitignore`. **`APP_JWT_SECRET` no tiene valor por defecto**:
si falta, la aplicación no arranca. Generar uno propio con `openssl rand -base64 48`.

Base de datos: la aplicación espera una base vacía llamada `traza` (el esquema lo crea
Hibernate con `ddl-auto=update`). Con Docker:

```bash
docker compose up -d db
```

Si ya hay un PostgreSQL nativo ocupando el puerto 5432, usar ese y apuntar `DB_*`
a él, o poner `DB_PORT=5433` en `.env` para que el de Docker use otro puerto.

La API queda en `http://localhost:8080/api/v1`.

## Levantar el frontend

```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```

Queda en `http://localhost:5173`.

## Comandos

| Dónde | Comando | Qué hace |
|---|---|---|
| `backend/` | `./mvnw spring-boot:run` | levanta la API |
| `backend/` | `./mvnw test` | pruebas |
| `backend/` | `./mvnw clean compile` | compila |
| `frontend/` | `npm run dev` | servidor de desarrollo |
| `frontend/` | `npm run build` | build de producción |
| `frontend/` | `npm run lint` | ESLint |

## Despliegue

Tres servicios gratuitos (D37): **Neon** la base, **Render** el backend
(Docker, 512 MB) y **Vercel** el frontend. Los pasos de cada panel, las
variables y el checklist de después están en
[`docs/despliegue.md`](docs/despliegue.md); aquí va lo mínimo.

```bash
# Construir y probar la imagen del backend como corre en Render
cd backend
docker build -t traza-backend .
```

Lo que hay en el repositorio: [`backend/Dockerfile`](backend/Dockerfile)
(dos etapas, JRE 21, usuario no root, JVM ajustada a medio giga),
[`render.yaml`](render.yaml) (Blueprint; los secretos se piden al crear el
servicio y no viven aquí) y
[`backend/src/main/resources/application-prod.properties`](backend/src/main/resources/application-prod.properties)
(sin trazas, sin SQL en los logs y solo `/actuator/health`).

**Ningún secreto está en el repositorio.** `APP_JWT_SECRET` y las dos claves de
la demo se generan para producción y se pegan en Render:

```bash
echo "APP_JWT_SECRET=$(openssl rand -base64 48)"
```

Render se duerme a los 15 minutos y Neon se suspende a los 5: la primera visita
del día tarda alrededor de un minuto y medio. Es a propósito (D37).

## Reiniciar la demo antes de la feria

Borra el restaurante de ejemplo y lo vuelve a generar con la fecha de hoy, para
que la demostración empiece limpia. Solo lo puede hacer el dueño de la demo
(D33) y hay que **volver a entrar** después, porque los usuarios se recrean.

```bash
TOKEN=$(curl -s -X POST https://TU-BACKEND.onrender.com/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"demo","password":"LA_CLAVE"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')

curl -s -X POST https://TU-BACKEND.onrender.com/api/v1/dev/demo/reiniciar \
  -H "Authorization: Bearer $TOKEN"
```

En local es lo mismo contra `http://localhost:8080`. Tarda unos 20 segundos.
