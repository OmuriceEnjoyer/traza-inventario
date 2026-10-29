# Traza — guía para Claude Code

## Qué es
Traza es un SaaS de control de inventario para restaurantes pequeños (MYPE del sector gastronómico) en Perú.
Promesa: avisar qué insumos vencen en los próximos días y cuáles se están acabando, **sin que el usuario tenga que aprender un programa nuevo**, para que boten menos comida por vencimiento y no saquen platos de la carta por quedarse sin insumos.

Es el proyecto final del curso AD6100 Emprendimiento I (UTEC 2026-2). Lo desarrolla una sola persona (Rafael) con ayuda de Claude Code. Debe estar **totalmente funcional** (no maqueta) para la feria, en ~6 semanas.

La especificación del producto está en `docs/producto.md` y los diseños en `docs/prototipo.pdf`. **Léelos antes de diseñar o implementar cualquier cosa.**

Y lee `docs/bitacora.md`: cómo trabajamos, el estilo de código y commits, y las trampas que ya costaron tiempo una vez (proxies de Spring, lazy loading fuera de transacción, mockear filtros, Testcontainers…). Es lo que no cabe en los otros documentos.

## Estructura del repo (monorepo)
```
backend/                 Spring Boot (API REST)
frontend/                React + Vite (SPA)
docs/                    producto.md, prototipo.pdf, PLAN.md, decisiones
Material de Referencia/  Código de EasyMype (proyecto anterior). SOLO LECTURA. Ignorado por git.
```

## Punto de partida: EasyMype
Traza se construye **copiando y recortando** EasyMype (`Material de Referencia/easymype-back` y `easymype-front`), no desde cero.
- EasyMype es funcional pero tiene mucho más de lo que Traza necesita (ventas, gastos operativos, proyectos, tablas/celdas/plantillas dinámicas, reglas de relación). Lo que no sirva para Traza se elimina, no se deja comentado.
- Reutilizar sobre todo: autenticación JWT, `Empresa`/`Usuario`/`Role` (multi-tenant por restaurante), estructura de capas (controller/service/repository/dto/mapper), manejo de errores, `apiClient`, `AuthContext`, layout y componentes UI base.
- **Nunca** modificar, mover ni borrar nada dentro de `Material de Referencia/`. Solo leer y copiar.
- Al copiar, cambiar el paquete `com.easymype.backend` por `com.traza.backend` y renombrar todo lo que diga EasyMype.

## Stack
**Backend:** Java 21, Spring Boot 3.5, Maven (mvnw), Spring Data JPA, PostgreSQL (H2 solo para tests), Spring Security + JWT (jjwt), Bean Validation, Lombok, ModelMapper.
**Frontend:** React 19, TypeScript, Vite, Tailwind CSS v4, React Router 7, Zustand, react-hook-form + zod, axios, lucide-react, react-hot-toast, Recharts.
**Despliegue (fase final):** backend en Render (Docker, plan gratuito), base en Neon (PostgreSQL gratuito y permanente) y frontend en Vercel (D37). Sin AWS, sin Railway y sin el PostgreSQL de Render, que caduca a los 30 días. Los pasos están en `docs/despliegue.md`.

No introducir librerías ni frameworks nuevos sin una razón clara y sin mencionarlo explícitamente.

## Reglas de producto (no negociables)
1. **Cero aprendizaje.** Sin menús profundos ni manuales. Cada pantalla se entiende sola. Textos en español peruano, cortos y concretos ("Ya la usé", "Se malogró", "Vence mañana").
2. **Imita su apaño.** Colores y fechas a la vista (rojo = vence ya / stock bajo, ámbar = pronto / queda poco, verde = bien). Siempre color **y** palabra, nunca solo color.
3. **Avisa antes.** Las alertas llegan antes de que algo venza o se acabe, no como reporte después.
4. Registrar una compra o un uso debe tomar ~3 toques. Botones grandes, pensado también para tablet/celular.
5. Ante la duda entre más funciones o más simple: **más simple**.

## Reglas técnicas
- Secretos solo en `.env` (ignorado por git). Mantener `backend/.env.example` y `frontend/.env.example` actualizados. Nunca hardcodear claves, URLs de producción ni credenciales.
- Toda entidad de negocio pertenece a una `Empresa` (restaurante) y toda consulta se filtra por la empresa del usuario autenticado. Nunca exponer datos de otra empresa.
- Usar IDs internos (no nombres) para referirse a insumos y lotes; dos insumos pueden llamarse parecido.
- Toda creación/edición/eliminación de insumos y lotes queda en el historial de cambios (quién, qué, cuándo, valor anterior → nuevo).
- Validar en backend aunque el frontend ya valide.
- Fechas en zona horaria `America/Lima`.
- Escribir pruebas para la lógica de negocio (cálculo de vencimientos, estado de stock, lista de compras, consumo diario, sobrecompra y pérdidas de la sección Compras).

## Comandos
Backend (desde `backend/`):
- `./mvnw spring-boot:run` — levantar API (requiere PostgreSQL; `docker compose up db` para la BD local)
- `./mvnw test` — pruebas
Frontend (desde `frontend/`):
- `npm install` / `npm run dev` / `npm run build` / `npm run lint`

## Forma de trabajo
- Trabajar por fases según `docs/PLAN.md`. Al terminar una fase: compila, pruebas pasan, se actualiza el checklist de `docs/PLAN.md` y se hace **un commit** con mensaje descriptivo en español.
- No hacer `git push` salvo que Rafael lo pida.
- Si una decisión de producto no está en `docs/producto.md`, preguntar antes de inventarla. Registrar decisiones importantes en `docs/decisiones.md`.
- Al terminar cada fase, resumir qué se hizo, qué quedó pendiente y cómo probarlo.
