# Traza

Control de inventario para restaurantes pequeños: avisa qué insumos **vencen** en los
próximos días y cuáles se están **acabando**, sin que haya que aprender un programa nuevo.

Proyecto final de AD6100 Emprendimiento I (UTEC 2026-2).

- Qué es y qué promete: [`docs/producto.md`](docs/producto.md)
- Plan de desarrollo por fases: [`docs/PLAN.md`](docs/PLAN.md)
- Decisiones cerradas (D1–D27): [`docs/decisiones.md`](docs/decisiones.md)
- Guía para Claude Code: [`CLAUDE.md`](CLAUDE.md)

## Estructura

```
backend/     Spring Boot 3.5 + Java 21 + PostgreSQL (API REST en /api/v1)
frontend/    React 19 + TypeScript + Vite + Tailwind v4
docs/        producto.md, PLAN.md, decisiones.md, prototipo.pdf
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
