# Traza — Plan de desarrollo

> Documento de trabajo. Fuentes: `CLAUDE.md`, `docs/producto.md`, `docs/prototipo.pdf`, `docs/feedback-E7.pdf` y el código de `Material de Referencia/easymype-back` y `easymype-front` (solo lectura).
> Las decisiones de producto y de diseño las cerró Rafael el 26 de octubre de 2026; están registradas una por una en `docs/decisiones.md` (D1–D27) y este plan ya las refleja. D13–D21 salen de la revisión del plan (robustez de alertas y cálculos). **D22–D27 reemplazan la sección "Semana" por "Compras"**: fuera las métricas contrafactuales (dinero dejado de perder, quiebres evitados); dentro lista de compras, "Cuánto te dura", "Qué estás comprando de más" y "Lo que se botó". `docs/producto.md` fue corregido en consecuencia.
> Fecha de redacción: 26 de octubre de 2026. Horizonte: ~6 semanas (feria ≈ 7 de diciembre de 2026).

---

## 0. Resumen en una página

Traza = EasyMype **recortado a la mitad** y reorientado de "inventario de productos con ventas" a "insumos con lotes y fechas de vencimiento".

Lo que se hereda casi intacto: el esqueleto de Spring Boot (seguridad JWT, multi-tenant por `Empresa`, capas controller/service/repository/dto/mapper, `GlobalExceptionHandler`), y del frontend el `apiClient`, el `AuthContext`, `PrivateRoute`, el layout y los componentes UI base.

Lo que desaparece por completo: ventas, gastos operativos, proyectos, tablas/columnas/celdas/plantillas dinámicas y reglas de relación. Es aproximadamente el 60 % del código de EasyMype.

Lo que es nuevo y no existe en EasyMype: **`Lote`** (la pieza central: cantidad + fecha de vencimiento), **`Movimiento`** (compra / uso / merma), **`CambioRegistro`** (historial de modificaciones, pedido en E7), el consumo **FEFO**, las alertas de **vencimiento** (EasyMype solo tiene alertas de stock) y los cálculos de la sección **Compras** (consumo diario, cobertura en días, sobrecompra y pérdidas).

El cambio conceptual más importante: en EasyMype `Producto.stockActual` es una columna que se escribe a mano. En Traza **el stock es derivado**: `stock = Σ cantidadRestante de los lotes vigentes`. Nadie escribe el stock; se escribe el movimiento y el stock sale solo. Esto obliga a repensar `ProductService` entero, no solo a renombrarlo.

---

## 1. Inventario de EasyMype

Criterio: **CONSERVAR** = se copia y solo cambia el paquete/nombre. **ADAPTAR** = se copia pero cambia su lógica o su modelo. **ELIMINAR** = no se copia (y no se deja comentado, según `CLAUDE.md`).

### 1.1 Backend — entidades

| Entidad | Decisión | Por qué |
|---|---|---|
| `Empresa` | **CONSERVAR** | Es el restaurante. Multi-tenant ya resuelto. Solo se quita la relación `ventas` y `proyectos`, y se agregan `insumos`. |
| `Usuario` | **ADAPTAR** | La estructura (implements `UserDetails`, `empresa_id`, `role`) sirve tal cual. Se quita la relación `List<Venta> ventas`. |
| `Role` | **ADAPTAR** | `ADMIN`/`USER` → `DUENO`/`ENCARGADO` (`producto.md` §Cuentas y roles). Mantener dos valores, nada más. |
| `Producto` | **ADAPTAR → `Insumo`** | Es el ancestro más cercano, pero cambia mucho: fuera `sku`, `upc`, `precioVenta`, `descripcion`, `categorias`, `stockActual` (pasa a derivado) y `estadoStock` (pasa a derivado). Entra `unidad`, `minimo`, `costoUnitarioReferencia`, `codigo` (el ID visible `#0042` de E7). |
| `Categoria` | **ELIMINAR** | No aparece en el prototipo ni en `producto.md`. Clasificar insumos es exactamente la función extra que la regla 5 ("más simple") manda no construir. |
| `EstadoStock` | **ADAPTAR** | `DISPONIBLE/BAJO/AGOTADO` → `BIEN/QUEDA_POCO/STOCK_BAJO` (§2.5). Deja de ser columna: se calcula. |
| `AlertaInventario` | **ADAPTAR → `Alerta`** | El patrón (tipo, mensaje, leída, `fechaLeida`, empresa, auto-resolución) es justo lo que se necesita. Pero cuelga de `Producto`; en Traza debe poder colgar de un **lote** (vencimiento) o de un **insumo** (stock bajo). Se agrega `estado` para poder cerrar la alerta con el resultado (usada / malograda / repuesta) y mantener el panel de Alertas consistente con el stock. |
| `TipoAlerta` | **ADAPTAR** | `STOCK_BAJO`, `STOCK_AGOTADO` → `VENCE_PRONTO`, `VENCIDO`, `STOCK_BAJO`. |
| `ConfiguracionAlertaEmpresa` | **ADAPTAR** | Hoy es "un registro por destinatario de correo". Traza necesita una sola fila por empresa con `horaResumenDiario` y `avisoEnApp`, que es lo que muestra el panel "Cómo te avisamos" del prototipo. Correo opcional. |
| `Venta`, `DetalleVenta` | **ELIMINAR** | Fuera de alcance explícito. |
| `GastoOperativo`, `CategoriaGasto` | **ELIMINAR** | Fuera de alcance explícito. |
| `Proyecto` | **ELIMINAR** | Fuera de alcance. |
| `TablaInventario`, `Fila`, `Columna`, `Celda`, `TipoColumna` | **ELIMINAR** | Tablas dinámicas tipo hoja de cálculo. Contradicen "cero aprendizaje". |
| `PlantillaTabla`, `PlantillaColumna` | **ELIMINAR** | Dependen de las tablas dinámicas. |
| `ReglaRelacion`, `AccionRegla`, `EfectoRegla`, `TipoDisparo`, `ModoCalculo` | **ELIMINAR** | Motor de reglas configurable. Es lo contrario de "una pantalla que se entiende sola". |
| `TipoPeriodo` | **ELIMINAR** | Sirve al dashboard de ventas. Traza usa una sola ventana fija (7 días). |
| — | **NUEVO: `Lote`** | No tiene equivalente. Pieza central de Traza. |
| — | **NUEVO: `Movimiento`** | No tiene equivalente (lo más parecido es `DetalleVenta`, que no sirve). |
| — | **NUEVO: `CambioRegistro`** | Historial de modificaciones, pedido en E7 #3. |

### 1.2 Backend — repositorios

| Repositorio | Decisión | Por qué |
|---|---|---|
| `EmpresaRepository`, `UsuarioRepository` | **CONSERVAR** | Sirven tal cual. |
| `ProductoRepository` | **ADAPTAR → `InsumoRepository`** | Se conserva el patrón `findByIdAndEmpresaId` / `findByEmpresaId` (la defensa multi-tenant). Se borran todas las consultas `@Query` de dashboard (valorización, inmovilizados, costo de ventas): dependen de `DetalleVenta`. |
| `AlertaInventarioRepository` | **ADAPTAR** | Se conservan `findByProductoIdAndLeidaFalse` y `existsByProductoIdAndTipoAndLeidaFalse` (anti-duplicado y auto-resolución, muy útiles); se reescriben contra `Lote`/`Insumo`. |
| `ConfiguracionAlertaEmpresaRepository` | **ADAPTAR** | Pasa a `findByEmpresaId` devolviendo una sola fila. |
| `CategoriaRepository`, `VentaRepository`, `GastoOperativoRepository`, `ProyectoRepository`, `TablaInventarioRepository`, `FilaRepository`, `ColumnaRepository`, `CeldaRepository`, `PlantillaTablaRepository`, `ReglaRelacionRepository` | **ELIMINAR** | Sus entidades se eliminan. |
| — | **NUEVO**: `LoteRepository`, `MovimientoRepository`, `CambioRegistroRepository` | |

### 1.3 Backend — servicios

| Servicio | Decisión | Por qué |
|---|---|---|
| `AuthService` | **CONSERVAR (ajuste menor)** | `register` crea `Empresa` + usuario dueño en una transacción: es exactamente el alta de restaurante que pide `producto.md`. Solo cambia `Role.ADMIN` → `Role.DUENO` y los nombres de campo. |
| `ProductService` | **ADAPTAR → `InsumoService`** | Se conserva la forma (CRUD + `getProductoOrThrow(id, empresaId)`), pero `create`/`update` ya no tocan el stock y `recalcularEstadoStock` se sustituye por el cálculo derivado de §2.5. Se borra `resolverCategorias`. |
| `AlertService` | **ADAPTAR** | `findAll` / `markAsRead` / `delete` por empresa se conservan. Se agrega la generación de alertas de vencimiento y el cierre con resultado (`YA_LA_USE` / `SE_MALOGRO` / `REPUESTO`). |
| `ConfiguracionAlertaService` | **ADAPTAR** | Se simplifica a leer/guardar una fila por empresa. |
| `DashboardService` | **ELIMINAR y reescribir → `ResumenComprasService`** | 230 líneas de margen bruto, rentabilidad, rotación, productos inmovilizados y evolución diaria de ventas. Ninguna de sus métricas existe en Traza. Se reescribe desde cero con los cálculos de §2.9 (D23–D26); se puede mirar su estructura de DTO de salida como referencia de forma, nada más. |
| `EmailService` | **ADAPTAR — fuera de F3 (D9)** | Se conserva la clase y el envío por Resend, pero queda fuera del alcance de F3: se decide en F5 según el tiempo, y solo para el resumen diario. ⚠️ El `application.properties` de EasyMype trae una **clave de Resend hardcodeada**; nunca copiarla (ver §6 Riesgos). |
| `ProductoStockTableService` | **ELIMINAR** | Sincroniza productos contra las tablas dinámicas. |
| `SaleService`, `GastoOperativoService`, `ProyectoService`, `TableService`, `ReglaRelacionService`, `CategoryService` | **ELIMINAR** | Sus entidades se eliminan. |
| — | **NUEVO**: `MovimientoService` (compra/uso/merma + FEFO), `HistorialService` (`CambioRegistro`), `ListaComprasService`, `InicioService` | |

### 1.4 Backend — controladores

| Controlador | Decisión | Por qué |
|---|---|---|
| `AuthController` | **CONSERVAR** | `/register` y `/login` sirven tal cual. |
| `ProductController` | **ADAPTAR → `InsumoController`** | Se conserva el patrón `@PreAuthorize` + `@AuthenticationPrincipal Usuario` (clave para el multi-tenant). Se borran `/low-stock` y `/out-of-stock` (los sustituye `/stock` con el estado ya calculado). |
| `AlertController` | **ADAPTAR** | Se agregan las acciones de resolución en un toque. |
| `ConfiguracionAlertaController` | **ADAPTAR** | GET/PUT de una fila. |
| `DashboardController` | **ELIMINAR → `ComprasController`** | Reescritura completa (lista de compras + resumen). |
| `SaleController`, `GastoOperativoController`, `ProyectoController`, `TableController`, `CellController`, `PlantillaController`, `ReglaRelacionController`, `CategoryController` | **ELIMINAR** | — |
| — | **NUEVO**: `LoteController`, `MovimientoController`, `ListaComprasController`, `HistorialController`, `UsuarioController` (el dueño crea encargados), `InicioController` | |

### 1.5 Backend — infraestructura (config, seguridad, errores, eventos)

| Pieza | Decisión | Por qué |
|---|---|---|
| `SecurityConfig` | **CONSERVAR (ajuste menor)** | JWT stateless + CORS por variable de entorno + `@EnableMethodSecurity` es justo lo que se necesita. Único cambio obligatorio: los `permitAll` siguen siendo solo `/auth/register` y `/auth/login`, y hay que **quitar `server.error.include-stacktrace=always`** del `application.properties`. |
| `JwtService` | **CONSERVAR** | Ya mete `empresaId` y `role` en los claims, que es de lo que vive el frontend. |
| `JwtAuthenticationFilter`, `CustomUserDetailsService` | **CONSERVAR** | Sin cambios de fondo. |
| `GlobalExceptionHandler` + las 8 excepciones (`ResourceNotFound`, `Conflict`, `BadRequest`, `Forbidden`, `Unauthorized`, `DuplicateResource`, `InvalidOperation`, `InsufficientStock`) | **CONSERVAR** | Cobertura completa y mensajes en español. `InsufficientStockException` encaja perfecto con "usar más de lo que hay". |
| `ErrorResponseDTO` | **CONSERVAR** | — |
| `ModelMapperConfig` | **CONSERVAR** | — |
| `AsyncConfig` | **CONSERVAR** | Solo cambia el `threadNamePrefix`. |
| `DataInitializer` | **ADAPTAR** | Se reescribe su contenido para los datos de demo de §Datos de demo, y se activa **solo con el perfil `demo`**, nunca en producción. |
| `StockAlertListener` | **ADAPTAR** | Su lógica es muy reutilizable: anti-duplicado (`existsBy...LeidaFalse`), auto-resolución al volver a normal, destinatarios configurables. Se reescribe contra `Insumo`/`Lote` y se le agrega el disparo de alertas de vencimiento. |
| `StockChangedEvent` | **ADAPTAR** | Pasa a llevar el insumo y el lote afectados. |
| `UserRegisteredEvent` + `UserRegisteredListener` | **CONSERVAR (opcional)** | Correo de bienvenida. Trivial, se queda si el correo se mantiene. |
| `SaleCreatedEvent`, `ProductoReglaListener` | **ELIMINAR** | — |
| `PeriodoUtils` | **ELIMINAR** | Sirve a los periodos del dashboard de ventas. Traza necesita utilidades distintas (zona `America/Lima`, "vence mañana", "en 4 días") que se escriben nuevas en `FechasUtil`. |
| `pom.xml` | **CONSERVAR** | Java 21, Spring Boot 3.5.2, JPA, Security, Validation, Web, Actuator, Mail, PostgreSQL, H2 (test), Lombok, ModelMapper, jjwt 0.12.6, Testcontainers. Exactamente el stack de `CLAUDE.md`. Solo cambian `artifactId` y `name`. |
| `docker-compose.yml` | **CONSERVAR** | PostgreSQL 16-alpine con healthcheck. Se puede quitar el servicio `app` y dejar solo `db` para desarrollo local. |
| `.github/workflows/ci.yml` | **ADAPTAR** | Útil para que `mvnw test` corra en cada push. `deploy-backend.yml` apunta a AWS: **ELIMINAR** (el despliegue es Render, D37). |
| Tests de EasyMype | **ELIMINAR, conservando el patrón** | Ninguno sirve por contenido. Pero `AbstractPostgresContainerTest`, el estilo de `ProductServiceTest` (Mockito) y de `ProductControllerTest` (`@WebMvcTest` + `spring-security-test`) son la plantilla con la que se escriben los de Traza. |

### 1.6 Frontend — páginas

| Página | Decisión | Por qué |
|---|---|---|
| `Login.tsx` | **CONSERVAR** | Formulario + `useAuth().login`. Solo se recambia la marca y los colores. |
| `Register.tsx` | **CONSERVAR (ajuste menor)** | Alta de restaurante + dueño. Simplificar copy a español peruano. |
| `NotFound.tsx` | **CONSERVAR** | — |
| `Dashboard.tsx` | **ADAPTAR → `Inicio.tsx`** | Se conserva la idea de "fila de StatCards arriba", nada más: los gráficos de Recharts, los KPIs financieros y las tablas de top ventas se van. Inicio son 3 contadores + la lista "Vence primero". |
| `Products.tsx` | **ADAPTAR → `Stock.tsx`** | Se conserva el armazón (tabla + buscador + estado de carga + modal). Cambian columnas (Insumo · Hay · Mínimo · Nivel · Estado), se quitan paginación y pestañas, y los dos botones pasan a ser "+ Compré" / "− Usé". |
| `Alerts.tsx` | **ADAPTAR** | De lista de alertas de stock a tarjetas con acción en un toque ("Ya la usé" / "Se malogró" / "Agregar a compras", que solo navega) + panel "Cómo te avisamos". |
| `Sales.tsx`, `Gastos.tsx`, `Proyectos.tsx`, `ProyectoDetail.tsx`, `Tables.tsx`, `TableDetail.tsx`, `ReglasRelacion.tsx`, `Categories.tsx` | **ELIMINAR** | — |
| — | **NUEVO**: `Compras.tsx` (lista de compras + Cuánto te dura + Qué compras de más + Lo que se botó), `RegistrarCompra.tsx` (la pantalla de 3 toques), `InsumoDetalle.tsx` (editar + historial), `Historial.tsx` (vista general del dueño), `Usuarios.tsx` | |

### 1.7 Frontend — hooks

| Hook | Decisión | Por qué |
|---|---|---|
| `useProducts.ts` | **ADAPTAR → `useStock.ts`** | El patrón (estado + `fetch` + `useMemo` para filtrar/ordenar + `toast` en guardar/borrar + `window.confirm`) es bueno y se replica. Se quitan paginación y pestañas `low`/`out`; se filtra por buscador contra nombre **y código** (`#0042`, E7 #2). |
| `useAlerts.ts` | **ADAPTAR** | Se agregan las acciones de resolución. |
| `useDashboard.ts` | **ELIMINAR → `useResumenCompras.ts`** | Reescritura. |
| `useCategories.ts`, `useSales.ts`, `useGastos.ts`, `useProyectos.ts`, `useTables.ts`, `useTableDetail.ts`, `useReglasRelacion.ts` | **ELIMINAR** | — |
| — | **NUEVO**: `useInicio`, `useLotes`, `useRegistrarCompra`, `useListaCompras`, `useHistorial` | |

### 1.8 Frontend — componentes

| Componente | Decisión | Por qué |
|---|---|---|
| `api/apiClient.ts` | **CONSERVAR (ajuste menor)** | Interceptores de token y de 401 → `/login`. Único cambio: quitar los `console.log` de cada respuesta. |
| `contexts/AuthContext.tsx` | **CONSERVAR** | `parseJwt`, persistencia en `localStorage`, `login`/`register`/`logout`. Sirve tal cual. |
| `components/layout/PrivateRoute.tsx` | **CONSERVAR** | — |
| `components/layout/Layout.tsx` | **ADAPTAR** | Hoy es `flex` fijo con sidebar. Traza necesita **sidebar en escritorio y barra inferior en celular** (`producto.md` §Navegación, regla 4). Es el cambio de layout más importante. |
| `components/layout/Sidebar.tsx` | **ADAPTAR** | De 8 ítems a 4 (Inicio · Stock · Alertas · Compras). Marca y paleta nuevas (§2.10). |
| `components/ui/StatCard.tsx` | **ADAPTAR** | Es exactamente la tarjeta de los 3 contadores de Inicio y del bloque "Lo que se botó". Se le agrega variante de color semántico (rojo/ámbar/verde). |
| `components/ui/Badge.tsx` (`StockBadge`) | **ADAPTAR** | La forma sirve; cambian los 3 estados y los textos ("Bien", "Queda poco", "Stock bajo"). Mantener **color + palabra** siempre (regla 2). |
| `components/ui/EmptyState.tsx`, `LoadingSpinner.tsx`, `PageHeader.tsx`, `Skeleton.tsx` | **CONSERVAR** | Genéricos y útiles. `PageHeader` con `description` encaja con la ayuda en una línea por sección (E7 #4). |
| `components/ui/Pagination.tsx` | **ELIMINAR** | Un restaurante pequeño maneja decenas de insumos, no cientos. Paginar es complejidad gratuita. |
| `components/products/ProductModal.tsx` | **ADAPTAR → `InsumoModal.tsx`** | Patrón react-hook-form + zod reutilizable. Campos nuevos. |
| `components/products/ImportCsvModal.tsx` + `utils/importCsv.ts`, `exportCsv.ts`, `parseGenericCsv.ts` | **ELIMINAR (D8)** | Fuera de alcance: no está en `producto.md` ni en el prototipo. Es el **primer candidato a rescatar si sobra tiempo en F5**, porque varios entrevistados ya llevan su inventario en Excel y el importador está hecho. Al eliminarlo en F1, dejar anotado el commit desde el que se puede recuperar. |
| `components/alerts/AlertasConfigPanel.tsx` | **ADAPTAR** | Es el panel "Cómo te avisamos". |
| `components/sales/*`, `gastos/*`, `tables/*`, `reglas/*`, `Proyectos/*` | **ELIMINAR** | — |
| `api/products.ts`, `api/alerts.ts`, `api/alertasConfig.ts` | **ADAPTAR** | Mismo patrón, rutas nuevas. |
| `api/sales.ts`, `dashboard.ts`, `categories.ts`, `gastos.ts`, `plantillas.ts`, `proyecto.ts`, `reglasRelacion.ts`, `tables.ts` | **ELIMINAR** | — |
| `types/index.ts` | **ADAPTAR** | Se conservan `AuthUser` y la forma de `Alert`; el resto se reescribe. |
| `package.json` | **CONSERVAR** | React 19, TS, Vite, Tailwind v4, Router 7, zustand, react-hook-form + zod, axios, lucide-react, react-hot-toast, recharts. Coincide con `CLAUDE.md`. **Recharts queda a prueba**: si Compras se resuelve con listas y tarjetas sin gráfico, se desinstala. |
| `vercel.json`, `vite.config.ts`, `eslint.config.js`, `tsconfig*.json` | **CONSERVAR** | — |

---

## 2. Modelo de datos de Traza

Paquete: `com.traza.backend`. Todo en `America/Lima`. Toda entidad de negocio cuelga de `Empresa`.

### 2.1 Enums

```
Role              : DUENO | ENCARGADO
Unidad            : KG | GRAMO | LITRO | MILILITRO | UNIDAD | BALDE | BIDON | SACO |
                    CAJA | PAQUETE | DOCENA | LATA | BOTELLA | BOLSA | JABA | ATADO
EstadoStock       : BIEN | QUEDA_POCO | STOCK_BAJO
EstadoLote        : VIGENTE | AGOTADO | VENCIDO | MERMADO
TipoMovimiento    : COMPRA | USO | MERMA | AJUSTE_ENTRADA | AJUSTE_SALIDA
TipoAlerta        : VENCE_PRONTO | VENCIDO | STOCK_BAJO
EstadoAlerta      : ACTIVA | RESUELTA_USADA | RESUELTA_MERMA | RESUELTA_REPUESTA | DESCARTADA | EXPIRADA
TipoEntidad       : INSUMO | LOTE            (para el historial)
TipoCambio        : CREACION | EDICION | ELIMINACION
```

`Unidad` como enum y no texto libre (**D6**): el prototipo muestra "baldes", "kg", "bidones"; un enum garantiza que "Kg" y "kilo" no se traten como unidades distintas, y permite pluralizar bien en la UI. Las 16 unidades son la lista cerrada; cada una lleva singular y plural ("1 jaba" / "3 jabas", "1 atado" / "2 atados") en una tabla de la UI.

### 2.2 `Empresa`

Heredada. Campos: `id`, `nombre`, `ruc` (opcional, único), `email` (único), `createdAt`. Relaciones: `usuarios`, `insumos`, `configuracionAlerta` (1:1).

### 2.3 `Usuario`

Heredado. `id`, `username`, `email`, `passwordHash`, `firstName`, `lastName`, `role: Role`, `enabled`, `empresa` (FK, obligatoria), `createdAt`. Implementa `UserDetails`; authority = `ROLE_` + role.

### 2.4 `Insumo`

| Campo | Tipo | Notas |
|---|---|---|
| `id` | Long | PK interna |
| `codigo` | String | **ID visible** `#0042` (E7 #2). Único por empresa. Se genera solo: correlativo por empresa, 4 dígitos. |
| `nombre` | String | "Salsa de ají". No único: dos insumos pueden llamarse parecido (`CLAUDE.md`). |
| `unidad` | Unidad | — |
| `minimo` | BigDecimal(12,3) | Lo define el dueño. ≥ 0. |
| `costoUnitarioReferencia` | BigDecimal(10,2) | **Obligatorio, > 0** (D16). Es la red de seguridad de las cifras en soles de Compras ("Lo que se botó", gasto): si el lote no trae `costoTotal`, se valoriza con este. |
| `activo` | boolean | Baja lógica: borrar en duro rompería el historial y las métricas. |
| `empresa` | FK | obligatoria |
| `createdAt` / `updatedAt` | — | — |

Derivados (no columnas; se calculan al servir): `stockActual`, `estadoStock`, `proximoVencimiento`.

Cantidades en `BigDecimal(12,3)` y no `Integer` como en EasyMype: "2.5 kg de pollo" es normal en una cocina; `Integer` lo haría imposible.

### 2.5 Stock y estado — las reglas de cálculo

**Stock de un insumo**

```
stockActual(insumo) = Σ lote.cantidadRestante
                      para los lotes del insumo con estado = VIGENTE
```

Un lote `VIGENTE` es uno con `cantidadRestante > 0` que no fue marcado `MERMADO` ni pasó a `VENCIDO`.

**El stock no incluye lo vencido (D2).** Un lote vencido deja de sumar al stock el día después de su `fechaVencimiento` (lo marca el proceso diario). Razón: si siguiera sumando, el restaurante creería tener pollo que en realidad hay que botar, y eso es exactamente el error que Traza promete evitar. El lote vencido no desaparece: queda visible en Alertas y cuenta como pérdida en "Lo que se botó" (D25).

**Estado de stock (los 3 colores de la tabla Stock)**

El prototipo y la versión original de `producto.md` no coincidían, y hubo que elegir (**D1**; `producto.md` ya quedó corregido). En el prototipo: Pollo 8 kg / mínimo 20 kg → **Stock bajo**; Aceite 2 bidones / mínimo 3 → **Queda poco**; Mayonesa 3 baldes / mínimo 2 → **Bien**. Con la regla literal de `producto.md` ("Stock bajo = por debajo del mínimo; Queda poco ≤ 150 % del mínimo") el Aceite saldría *Stock bajo* y la Mayonesa *Queda poco*, contradiciendo la pantalla.

**Regla adoptada (encaja con las 5 filas del prototipo):**

```
ratio = stockActual / minimo          (minimo = 0  →  BIEN)

ratio <  0.50          →  STOCK_BAJO   (rojo,  "Stock bajo")
0.50 ≤ ratio <  1.00   →  QUEDA_POCO   (ámbar, "Queda poco")
ratio ≥  1.00          →  BIEN         (verde, "Bien")
```

Los dos umbrales (`0.50` y `1.00`) van en `ConfiguracionAlertaEmpresa` como `umbralStockBajo` / `umbralQuedaPoco`, no hardcodeados.

**La distinción que resuelve la contradicción:** el *color* de la tabla usa la regla de arriba (3 niveles), pero **"estar bajo el mínimo" (`stockActual < minimo`) es un concepto aparte** y es el que manda en:
- la **alerta** `STOCK_BAJO`,
- la **lista de compras**,
- el contador **"Por comprar"** de Inicio (D13: se llama así, no "Stock bajo", para no chocar con la etiqueta "Queda poco" de la tabla ni con el estado rojo "Stock bajo"; el cálculo es el mismo, `stock < mínimo`).

Eso cuadra con el prototipo: en Inicio el contador (que el prototipo rotula "Stock bajo" y nosotros rotulamos **"Por comprar"**) dice **2**, y la lista de compras tiene exactamente **2** insumos (Pollo y Aceite) — los dos que están bajo el mínimo, aunque uno se pinte ámbar y el otro rojo.

**Barra "Nivel"** de la tabla Stock: `min(stockActual / minimo, 1) × 100 %`, pintada del color del estado.

### 2.6 `Lote`

| Campo | Tipo | Notas |
|---|---|---|
| `id` | Long | PK |
| `codigo` | String | ID visible `#L0137`, único por empresa (E7 #2) |
| `insumo` | FK | obligatoria |
| `empresa` | FK | denormalizada, para filtrar y validar coherencia (como hace `AlertaInventario`) |
| `cantidadInicial` | BigDecimal(12,3) | > 0 |
| `cantidadRestante` | BigDecimal(12,3) | ≥ 0; arranca igual a `cantidadInicial` |
| `fechaVencimiento` | LocalDate | **nullable** (no perecibles) |
| `fechaRegistro` | LocalDate | por defecto hoy; editable (E7 #1) |
| `costoTotal` | BigDecimal(10,2) | opcional; lo que costó la compra |
| `estado` | EstadoLote | VIGENTE / AGOTADO / VENCIDO / MERMADO |
| `createdAt` / `updatedAt` | — | — |

Derivado: `diasParaVencer = DAYS(hoy, fechaVencimiento)`; `null` si no vence.

`costoUnitario(lote) = costoTotal / cantidadInicial`, y si `costoTotal` es nulo se cae a `insumo.costoUnitarioReferencia`. Es la base de las cifras en soles de Compras.

**Etiquetas de tiempo y color** (prototipo, pantalla Inicio):

| `diasParaVencer` | Etiqueta | Color |
|---|---|---|
| < 0 | "Venció hace N días" | rojo |
| 0 | "Vence hoy" | rojo |
| 1 | "Vence mañana" | rojo |
| 2–7 | "En N días" | ámbar |
| > 7 | "En N días" | verde |
| `null` | "No vence" | neutro |

### 2.7 `Movimiento`

| Campo | Tipo | Notas |
|---|---|---|
| `id` | Long | PK |
| `empresa` | FK | obligatoria |
| `insumo` | FK | obligatoria |
| `lote` | FK | nullable: un USO puede repartirse entre varios lotes → se graba **un movimiento por lote afectado** |
| `tipo` | TipoMovimiento | COMPRA (+) / USO (−) / MERMA (−) / AJUSTE_ENTRADA (+) / AJUSTE_SALIDA (−) |
| `cantidad` | BigDecimal(12,3) | siempre positiva; el signo lo da el tipo |
| `valorizado` | BigDecimal(10,2) | `cantidad × costoUnitario(lote)` congelado en el momento |
| `usuario` | FK | quién lo hizo |
| `alertaOrigen` | FK → Alerta, nullable | si el movimiento nació de tocar un botón de una alerta. Sirve para trazabilidad y para cerrar la alerta correcta. No interviene en ningún cálculo de Compras. |
| `fecha` | LocalDateTime | America/Lima |
| `nota` | String(200) | opcional |

`AJUSTE_ENTRADA` y `AJUSTE_SALIDA` existen para las correcciones de E7 #1 (D19): si el dueño edita la cantidad de un lote de 5 a 3, queda un `AJUSTE_SALIDA` de 2 además de la fila de historial; si la sube de 3 a 5, un `AJUSTE_ENTRADA` de 2. Dos tipos en vez de uno con signo porque así ninguna consulta tiene que interpretar el signo de `cantidad`, que siempre es positiva, y los filtros de la UI ("qué salió esta semana") se escriben sin casos especiales.

**FEFO** — algoritmo de `USO` de cantidad *Q* sobre un insumo:

1. Tomar los lotes `VIGENTE` del insumo ordenados por `fechaVencimiento` ascendente, con los `null` (no vencen) al final, y a igualdad por `fechaRegistro` ascendente.
2. Ir descontando de `cantidadRestante` hasta cubrir *Q*. Por cada lote tocado, un `Movimiento`.
3. Lote que llega a 0 → `AGOTADO`.
4. Si los lotes no alcanzan → `InsufficientStockException` (heredada de EasyMype), con el mensaje de cuánto hay.

La `MERMA` ("Se malogró") es siempre sobre **un lote concreto**, nunca FEFO: el usuario señala el balde que se malogró. Deja el lote en `MERMADO` con `cantidadRestante = 0`.

### 2.8 `Alerta` y `CambioRegistro`

**`Alerta`**

| Campo | Notas |
|---|---|
| `id`, `empresa` | — |
| `insumo` | FK, siempre presente |
| `lote` | FK, nullable: presente en VENCE_PRONTO/VENCIDO, nulo en STOCK_BAJO |
| `tipo` | TipoAlerta |
| `estado` | EstadoAlerta (por defecto `ACTIVA`) |
| `mensaje` | texto ya armado en español ("Vence mañana: Salsa de ají · 5 baldes · úsala primero") |
| `leida`, `fechaLeida` | heredados de EasyMype |
| `createdAt`, `fechaResolucion`, `usuarioResolucion` | — |

Reglas (reusando el patrón de `StockAlertListener`):
- **Anti-duplicado**: no se crea una alerta del mismo tipo para el mismo lote/insumo si ya hay una `ACTIVA`.
- **Auto-resolución**: si el insumo vuelve a estar ≥ mínimo, sus alertas `STOCK_BAJO` activas pasan a `RESUELTA_REPUESTA`.
- **Generación (D18)**: tres disparos, no uno.
  1. Job `@Scheduled` **a las 00:05 de `America/Lima`**, para que al abrir la app en la mañana las etiquetas ya digan "Vence hoy" y no "Vence mañana".
  2. **Al arrancar la aplicación**, para cubrir el caso de que estuviera apagada a las 00:05 (en Render pasa a diario: la instancia se duerme a los 15 minutos).
  3. **Al registrar cualquier movimiento**, vía el listener adaptado.
  La hora configurable por el restaurante (7:30 a. m. en el prototipo) es la del **resumen diario**, no la de generación: las alertas ya existen cuando llega el resumen. Son dos cosas distintas y conviene no mezclarlas en el mismo campo.
- **Cierre automático al agotar el lote (D15)**: si un lote con alerta `VENCE_PRONTO` activa llega a `cantidadRestante = 0` **por cualquier vía** — FEFO desde `/movimientos/uso`, `uso-lote` desde Stock, o un `AJUSTE_SALIDA` por corrección — su alerta se cierra como `RESUELTA_USADA` **en la misma transacción** que el movimiento. Sin esto quedarían alertas fantasma de lotes que ya no existen en el panel de Alertas.
- **Reevaluación al editar la fecha de vencimiento (D21)**: al cambiar `lote.fechaVencimiento` se recalculan sus alertas en la misma transacción —
  - sale de la ventana de aviso → la alerta activa pasa a `DESCARTADA`;
  - entra en la ventana → se crea la alerta (respetando el anti-duplicado);
  - el lote estaba `VENCIDO` por una fecha mal tecleada y la nueva fecha es futura → **vuelve a `VIGENTE`** y su cantidad regresa al stock.
  Este último caso es justo el que pidieron dos usuarios en E7 ("por si se equivocaron al tipear"): sin él, un error de dedo deja stock enterrado para siempre.
- Alerta `VENCE_PRONTO` cuyo lote vence sin que nadie la toque → `EXPIRADA` + el lote pasa a `VENCIDO`.

**`CambioRegistro`** (E7 #3)

| Campo | Notas |
|---|---|
| `id`, `empresa` | — |
| `tipoEntidad` | INSUMO \| LOTE |
| `entidadId` | id del insumo o del lote |
| `tipoCambio` | CREACION \| EDICION \| ELIMINACION |
| `campo` | nombre legible: "Fecha de vencimiento", "Cantidad", "Mínimo" |
| `valorAnterior` / `valorNuevo` | String (se guarda ya formateado; `null` en creación) |
| `usuario` | FK — "qué cuenta lo hizo" |
| `fecha` | LocalDateTime |

Una fila **por campo modificado**, no una por operación: así la vista muestra "Fecha de vencimiento: 30/10 → 30/11" en vez de un JSON. Se escribe desde el servicio, en la misma transacción. Visible por insumo, por lote, y en una vista general accesible al dueño.

### 2.9 Sección Compras: lista de compras y resumen (D22–D26)

La cuarta sección ya no es "Semana" sino **Compras** ("Para tu próxima compra"). No calcula nada contrafactual (lo que "se evitó perder"): solo lo que pasó y qué hacer con eso. Todo en `America/Lima`. Ninguna cifra se inventa: sin datos suficientes, se dice.

**Lista de compras** (`producto.md` §4.1, prototipo pantalla 7) — se muda de Alertas a Compras.

```
Entran los insumos activos con  stockActual < minimo
cantidadSugerida = minimo − stockActual     (en la unidad del insumo)
```

"Marcar como comprado" sobre los seleccionados → por cada uno, crea un `Lote` con `cantidad = cantidadSugerida` (editable) y pide fecha de vencimiento con las mismas 4 opciones simples; registra `COMPRA`; cierra la alerta `STOCK_BAJO` como `RESUELTA_REPUESTA`. Si el insumo tiene `diasCobertura`, se muestra junto al ítem.

"Enviar por WhatsApp": se arma el texto en el **frontend** y se abre `https://wa.me/?text=...`. Sin API, sin backend.

**Cuánto te dura (D23)**

```
usos            = Σ cantidad de movimientos USO del insumo en [hoy − 27 días, ahora]
diasObservados  = min(28, días desde el primer movimiento del insumo)     (≥ 1)
consumoDiario   = usos / diasObservados
hayDatos        = diasObservados ≥ 7  AND  número de USO en la ventana ≥ 2
diasCobertura   = floor(stockActual / consumoDiario)                       (si consumoDiario > 0)
minimoCubreDias = floor(minimo / consumoDiario)
```

- No cuentan `MERMA`, `AJUSTE_ENTRADA` ni `AJUSTE_SALIDA`: no son consumo.
- Etiqueta y color de `diasCobertura`: 0 → "Se acaba hoy" (rojo); 1 → "Te alcanza para 1 día" (rojo); 2–3 → ámbar; ≥ 4 → verde. Lista ordenada por `diasCobertura` ascendente; los insumos sin datos van al final con "Aún estamos aprendiendo cuánto usas".
- `minimoCubreDias` se muestra en pequeño ("Tu mínimo de 20 kg te cubre 5 días") con enlace "Ajustar mínimo" al detalle del insumo.

**Qué estás comprando de más (D24)** — ventana de 30 días.

```
lotesCerrados    = lotes del insumo que pasaron a AGOTADO, VENCIDO o MERMADO dentro de la ventana
cantidadPerdida  = Σ (cantidad que tenía el lote al vencer)          para los VENCIDO
                 + Σ (cantidad de los movimientos MERMA)              de esos lotes
                   — sin doble conteo (D17): una MERMA sobre un lote ya VENCIDO no suma
cantidadComprada = Σ cantidadInicial de lotesCerrados
aparece si       : al menos 1 lote VENCIDO o MERMADO  AND  cantidadPerdida / cantidadComprada ≥ 0.20

vidaUtilPromedio = promedio de (fechaVencimiento − fechaRegistro) en días, de los lotes del insumo con vencimiento
compraTipica     = promedio de cantidadInicial de los lotes del insumo (últimos 90 días)
compraSugerida   = floor(consumoDiario × vidaUtilPromedio)            (solo si hayDatos de D23)
se sugiere si    : compraSugerida > 0  AND  compraSugerida < compraTipica
```

Mensaje: "Crema de ají: se botaron 2 de los últimos 5 baldes. Lo que usas alcanza para ~3 baldes antes de que venzan: prueba comprando 3." Sin sugerencia válida: "…úsala primero o compra menos". Sin nada que mostrar: "Nada que ajustar: en los últimos 30 días no se botó nada por comprar de más." Los umbrales (30 días, 20 %) van como constantes con nombre, fáciles de ajustar tras los pilotos.

**Lo que se botó (D25)** — ventana rodante de 7 días (D4): `[hoy − 6 días 00:00, ahora]`, comparada con los 7 días anteriores `[hoy − 13 días 00:00, hoy − 7 días 00:00)`.

| Cifra | Definición exacta |
|---|---|
| **S/ botado** | `Σ valorizado` de los `MERMA` de la ventana **+** `Σ cantidadRestante × costoUnitario` de los lotes que pasaron a `VENCIDO` dentro de la ventana, **sin doble conteo** (D17): el valor de un lote vencido se cuenta **una sola vez, al vencer**; una `MERMA` posterior sobre un lote que ya estaba `VENCIDO` **no vuelve a sumar**. |
| **Qué se botó** | lista de lotes `MERMADO` + `VENCIDO` en la ventana (insumo, cantidad, unidad, motivo), **cada lote una sola vez** aunque haya pasado por los dos estados. |
| **Semana anterior** | la misma `S/ botado` sobre los 7 días anteriores, para la frase "(La semana anterior: S/ 80.)" |

Sin pérdidas: "No se botó nada en los últimos 7 días". Para que el valor de un lote vencido quede congelado, al pasar a `VENCIDO` se registra su valor (p. ej. en un campo `valorPerdido` del lote o en un `Movimiento` de tipo `MERMA` con `nota = "vencido"`; se decide en F2 y se anota como D30).

**Cuánto gastaste en compras (D26, opcional)** — `Σ valorizado` de los `COMPRA` de los últimos 7 días + los 3 insumos con mayor monto. Solo si sobra tiempo en F5.

**Roles (D27):** el encargado recibe el resumen **sin** los campos en soles (`botado.total`, `botado.semanaAnterior`, `gasto` llegan `null`); el filtrado se hace en el backend, no solo en la UI.

### 2.10 Relaciones y paleta

```
Empresa 1─n Usuario
Empresa 1─n Insumo 1─n Lote 1─n Movimiento
Empresa 1─n Alerta        (n─1 Insumo, n─0..1 Lote)
Empresa 1─n CambioRegistro
Empresa 1─1 ConfiguracionAlertaEmpresa
Usuario 1─n Movimiento / CambioRegistro / Alerta(resolución)
Movimiento n─0..1 Alerta  (alertaOrigen)
```

Paleta tomada del prototipo (no la azul/slate de EasyMype): fondo `#F2EDE6`, tinta `#2B2018`, acento `#CB6843` (terracota), verde acción `#4E7A5E`, ámbar `#E0A82E`, rojo `#C0503A`. Todo estado se muestra con **color y palabra**.

---

## 3. Endpoints REST

Base `/api/v1`. Todo requiere JWT salvo `/auth/**`. Todo filtra por `usuario.empresa.id`; nunca se acepta un `empresaId` del cliente. Roles: **D** = DUENO, **E** = ENCARGADO.

### Auth y usuarios

| Método | Ruta | Request | Response | Rol |
|---|---|---|---|---|
| POST | `/auth/register` | `{username, email, password, firstName, lastName, empresaNombre}` | `201 {token, username, email, role, empresaId}` | público |
| POST | `/auth/login` | `{username, password}` | `200 AuthResponse` | público |
| GET | `/usuarios` | — | `200 [{id, username, nombre, email, role, enabled}]` | D |
| POST | `/usuarios` | `{username, email, password, firstName, lastName, role}` | `201 UsuarioResponse` | D |
| PATCH | `/usuarios/{id}` | `{role?, enabled?}` | `200` | D |

### Inicio

| Método | Ruta | Response | Rol |
|---|---|---|---|
| GET | `/inicio` | `{fecha, vencenEstaSemana, porComprar, todoBien, vencePrimero:[{loteId, codigo, insumoId, insumoNombre, cantidad, unidad, fechaVencimiento, diasParaVencer, etiqueta, nivel}]}` | D, E |

`vencePrimero` = lotes VIGENTE con vencimiento, ordenados ascendente, **los primeros 10** con un "ver todos" que lleva a la lista completa (D10). Los 3 contadores cuentan **insumos** (D5): `vencenEstaSemana` = insumos con ≥1 lote que vence en ≤7 días; **`porComprar`** = insumos con `stock < minimo` (D13 — el rótulo en pantalla es "Por comprar"); `todoBien` = el resto de los activos. Un insumo que esté en las dos primeras cuenta en las dos, pero nunca en `todoBien`, de modo que los tres contadores suman el total de insumos activos solo cuando no hay solapamiento.

### Insumos y stock

| Método | Ruta | Request / Response | Rol |
|---|---|---|---|
| GET | `/insumos` | `?buscar=` → `200 [{id, codigo, nombre, unidad, minimo, stockActual, estadoStock, nivelPct, proximoVencimiento, costoUnitarioReferencia}]` | D, E |
| GET | `/insumos/{id}` | `200` detalle + `lotes[]` + `ultimosMovimientos[]` | D, E |
| POST | `/insumos` | `{nombre, unidad, minimo, costoUnitarioReferencia}` — **`costoUnitarioReferencia` obligatorio y > 0** (D16) → `201` | D |
| PUT | `/insumos/{id}` | igual → `200` (graba `CambioRegistro` por campo) | D |
| DELETE | `/insumos/{id}` | `204` (baja lógica `activo=false`; `409` si tiene lotes vigentes) | D |
| GET | `/insumos/frecuentes` | `?limite=8` → `200 [{id, codigo, nombre, unidad, cantidadesFrecuentes:[...]}]` | D, E |

`/insumos/frecuentes` alimenta la columna 1 de la pantalla de 3 toques ("los más usados primero"), ordenado por número de movimientos de los últimos 30 días; `cantidadesFrecuentes` son los 3 valores de compra más repetidos, que llenan la columna 2.

### Lotes

| Método | Ruta | Request / Response | Rol |
|---|---|---|---|
| GET | `/insumos/{id}/lotes` | `?estado=` → `200 [LoteResponse]` | D, E |
| POST | `/lotes` | `{insumoId, cantidad, fechaVencimiento?, costoTotal?, fechaRegistro?}` → `201` (registra COMPRA) | D, E |
| PUT | `/lotes/{id}` | `{cantidadRestante?, fechaVencimiento?, costoTotal?}` → `200` — **E7 #1**; genera `CambioRegistro` + `AJUSTE_ENTRADA`/`AJUSTE_SALIDA` según suba o baje la cantidad, y **reevalúa las alertas del lote** si cambió la fecha (D21) | D, E |
| DELETE | `/lotes/{id}` | `204` — solo si no tiene usos; si no, `409` | D |
| GET | `/lotes/por-vencer` | `?dias=7` → `200 [LoteResponse]` | D, E |

### Movimientos

| Método | Ruta | Request / Response | Rol |
|---|---|---|---|
| POST | `/movimientos/uso` | `{insumoId, cantidad, alertaId?}` → `201 {movimientos:[...], stockResultante, estadoResultante}` (FEFO) | D, E |
| POST | `/movimientos/uso-lote` | `{loteId, cantidad, alertaId?}` → `201` — el botón "Ya la usé" de un lote concreto | D, E |
| POST | `/movimientos/merma` | `{loteId, cantidad?, motivo?, alertaId?}` → `201` — "Se malogró"; sin `cantidad` consume el resto del lote | D, E |
| GET | `/movimientos` | `?insumoId=&desde=&hasta=&tipo=` → `200 [MovimientoResponse]` | D, E |

Errores: `400` validación, `409 InsufficientStock` ("Solo quedan 8 kg de Pollo"), `404` no encontrado o de otra empresa, `403` rol insuficiente.

### Alertas, Compras, configuración, historial

| Método | Ruta | Request / Response | Rol |
|---|---|---|---|
| GET | `/alertas` | `?estado=ACTIVA` → `200 [{id, tipo, estado, mensaje, insumo{}, lote{}?, createdAt, acciones:[...]}]` | D, E |
| POST | `/alertas/{id}/usada` | `{cantidad?}` → `200` — "Ya la usé": movimiento USO con `alertaOrigen` + alerta `RESUELTA_USADA` | D, E |
| POST | `/alertas/{id}/malograda` | `{cantidad?}` → `200` — "Se malogró" | D, E |
| PATCH | `/alertas/{id}/leida` | `200` | D, E |
| DELETE | `/alertas/{id}` | `204` — descartar | D, E |
| GET | `/compras/lista` | `200 [{insumoId, codigo, nombre, unidad, hay, minimo, comprar}]` — la lista se **deriva** de `stock < minimo`, no se marca insumo por insumo (D20) | D, E |
| POST | `/compras/lista/comprado` | `{items:[{insumoId, cantidad, fechaVencimiento?, costoTotal?}]}` → `201 {lotesCreados:[...]}` | D, E |
| GET | `/compras/resumen` | `200 {cobertura:[{insumoId, codigo, nombre, unidad, stock, consumoDiario, diasCobertura, minimoCubreDias, hayDatos}], compraDeMas:[{insumoId, codigo, nombre, unidad, lotesPerdidos, lotesCerrados, cantidadPerdida, compraTipica, compraSugerida?}], botado:{desde, hasta, total?, semanaAnterior?, items:[{loteId, codigo, insumoNombre, cantidad, unidad, motivo}]}, gasto?:{total, top:[...]}}` — campos en S/ en `null` para el encargado (D27) | D, E |
| GET / PUT | `/configuracion-alertas` | `{avisoEnApp, horaResumenDiario, correoResumen, umbralStockBajo, umbralQuedaPoco, diasAvisoVencimiento}` | D |
| GET | `/historial` | `?tipoEntidad=&entidadId=&desde=&hasta=` → `200 [{fecha, usuario, tipoEntidad, entidadCodigo, tipoCambio, campo, valorAnterior, valorNuevo}]` | D |

**D7 / D27**: `/historial` general es **solo para el dueño**; un encargado ve el historial del insumo o lote que abre (necesita ver que corrigió bien una fecha). `/compras/*` lo ven ambos, pero el encargado recibe el resumen **sin montos en soles**. La barra tiene 4 destinos para los dos roles.

---

## 4. Mapa de pantallas

| Ruta | Pantalla | Reutiliza de EasyMype | Nuevo |
|---|---|---|---|
| `/login` | Login | `Login.tsx` casi entero, `AuthContext` | marca y paleta |
| `/registro` | Crear restaurante | `Register.tsx` | copy en español peruano |
| `/` | **Inicio** | `StatCard` ×3, `PageHeader`, `LoadingSpinner`, `EmptyState` | `FilaVencimiento` (nombre, cantidad, etiqueta de tiempo, color, botón "Ya la usé") |
| `/stock` | **Stock** | armazón de `Products.tsx`, `useProducts` → `useStock`, `StockBadge`, buscador | `BarraNivel`, botones "+ Compré" / "− Usé" |
| `/stock/nuevo` | **Registrar compra (3 toques)** | nada directamente; patrón de formulario de `ProductModal` | 3 columnas de botones grandes (`SelectorGrande`), resumen en una línea, `Guardar` |
| `/stock/:id` | **Detalle de insumo** | `PageHeader`, `InsumoModal` (ex `ProductModal`) | lista de lotes editables (E7 #1) + historial del insumo (E7 #3) |
| `/alertas` | **Alertas** | armazón de `Alerts.tsx`, `useAlerts`, `AlertasConfigPanel` | `TarjetaAlerta` con acción en un toque |
| `/compras` | **Compras** — "Para tu próxima compra" | `EmptyState`, `LoadingSpinner`, `StatCard` | 4.1 `ItemCompra` con checkbox, "Marcar como comprado", "Enviar por WhatsApp"; 4.2 `FilaCobertura` (días que te dura + "Ajustar mínimo"); 4.3 `TarjetaSobrecompra`; 4.4 bloque "Lo que se botó" (S/ solo dueño) |
| `/historial` | **Historial** (solo dueño) | armazón de tabla de `Products.tsx` | filtros por entidad y fecha |
| `/usuarios` | **Usuarios** (solo dueño) | patrón tabla + modal | — |
| `*` | NotFound | `NotFound.tsx` | — |

Navegación: `Layout` con `Sidebar` en ≥ `md` y `BarraInferior` en `< md`. Cuatro destinos para ambos roles: Inicio · Stock · Alertas · Compras (D22, D27). `/historial` general y `/usuarios` responden 403 al encargado si los pide a mano. "Agregar a compras" en Alertas navega a `/compras`; "Historial" y "Usuarios" cuelgan del menú del usuario, no de la barra principal — así la barra queda en 4 como manda `producto.md`.

Cada pantalla abre con una línea de ayuda en el `PageHeader` (E7 #4) y, donde hay colores, una leyenda descartable.

---

## 5. Plan por fases (~6 semanas)

Una fase = un commit (o unos pocos), con compilación verde y pruebas pasando, y el checklist de abajo marcado. Son 7 fases porque F4 (pantallas) es demasiado grande para una sola semana y conviene partirla.

---

### F1 · Trasplante — copiar y recortar EasyMype (semana 1, días 1–3)

**Objetivo:** que `backend/` y `frontend/` existan, compilen, arranquen y no contengan una sola línea de ventas, gastos, proyectos, tablas ni reglas.

- [x] Copiar `easymype-back` → `backend/` sin `.git`, `target/`, `.idea/`, `.mvn/wrapper/*.jar`
- [x] Renombrar el paquete `com.easymype.backend` → `com.traza.backend` (mover carpetas + buscar/reemplazar imports)
- [x] `pom.xml`: `artifactId=traza-backend`, `name=Traza`; `spring.application.name=Traza`
- [x] Borrar entidades, repos, servicios, controladores, DTOs, mappers y tests de ventas / gastos / proyectos / tablas / celdas / plantillas / reglas / categorías / dashboard (lista completa en §1)
- [x] Limpiar las relaciones que quedan colgando en `Empresa` y `Usuario`
- [x] **Secretos (obligatorio, D-Resend):** el `application.properties` de Traza se escribe desde cero, no se copia. Ni la clave de Resend ni el JWT secret de EasyMype llegan a `backend/`:
  - `app.jwt.secret=${APP_JWT_SECRET}` — **sin valor por defecto**; si la variable falta, la app no arranca (es lo correcto: un secreto por defecto en producción es un secreto público)
  - `resend.api.key=${RESEND_API_KEY:}` — vacío por defecto; el envío de correo se desactiva solo si no hay clave
  - credenciales de BD y `app.cors.allowed-origins` también por variable
  - **quitar `server.error.include-stacktrace=always`**
  - antes del primer commit: `grep -rE "re_[A-Za-z0-9]|404E6352" backend/` debe salir vacío
- [x] Crear `backend/.env.example` y `docker-compose.yml` con solo el servicio `db`
- [x] `./mvnw clean compile` verde; la app arranca contra PostgreSQL local
- [x] Copiar `easymype-front` → `frontend/` sin `node_modules/`, `dist/`, `.claude/`
- [x] Borrar páginas, hooks, api y componentes de las secciones eliminadas (§1.6–1.8); dejar el router con Login / Register / una página vacía
- [x] Renombrar a Traza (`package.json`, `index.html`, `Sidebar`); quitar los `console.log` de `apiClient`
- [x] Crear `frontend/.env.example` (`VITE_API_URL`)
- [x] `npm install && npm run build && npm run lint` verdes
- [x] Un README corto en la raíz con cómo levantar las dos partes

**Terminado cuando:** `./mvnw clean compile` y `npm run build` pasan, `grep -ri "easymype" backend/src frontend/src` no devuelve nada, el grep de secretos sale vacío, y un `register` + `login` por Postman devuelve un JWT válido.

> **F1 cerrada el 26 de octubre de 2026.** Los cuatro criterios se cumplen. Añadido sobre lo previsto: `.github/workflows/ci.yml` se movió a la raíz del monorepo (con un secreto de CI nuevo, nunca el de EasyMype) y ganó un job de frontend; `docker-compose.yml` quedó con solo `db`; README en la raíz. Decisiones nuevas: **D28** (secretos locales vía `.env`), **D29** (401 en vez de 403 sin token). Dos arreglos sobre código heredado que no estaban en el plan: `parseJwt` decodificaba mal el UTF-8 del token (nombres con ñ/tildes salían rotos) y `AuthContext` llamaba a `setState` dentro de un efecto. Pendiente para F4a: adaptar `Badge`, `StatCard` y `Layout`, que se copiaron tal cual.

**Cómo probarlo:** `docker compose up db` → `./mvnw spring-boot:run` → POST `/api/v1/auth/register` → copiar el token → GET de cualquier endpoint protegido con y sin token (200 / 401). En el front, `npm run dev`, registrarse y llegar a la pantalla vacía.

---

### F2 · Modelo de datos e historial (semana 1 día 4 – semana 2)

**Objetivo:** el dominio de Traza existe en la base y las reglas de cálculo están probadas, aunque todavía no haya API ni pantallas.

- [x] Enums de §2.1
- [x] `Insumo` (con `codigo` correlativo por empresa), `Lote`, `Movimiento`, `Alerta`, `CambioRegistro`, `ConfiguracionAlertaEmpresa` adaptada
- [x] Repositorios con sus consultas por empresa
- [x] `StockCalculator`: `stockActual`, `estadoStock`, `nivelPct` (§2.5)
- [x] `FechasUtil`: `America/Lima`, `diasParaVencer`, etiqueta de tiempo (§2.6)
- [x] `MovimientoService` con FEFO, merma y `InsufficientStockException`
- [x] `HistorialService`: registra un `CambioRegistro` por campo modificado
- [x] `ListaComprasService` y `ResumenComprasService` con las definiciones de §2.9 (D23–D25; D26 queda para F5). Decidir y anotar como D30 cómo se congela el valor de un lote al vencer
- [x] Pruebas unitarias: FEFO (reparto en varios lotes, lote exacto, insuficiente, lotes sin vencimiento al final), estado de stock en los 3 tramos y en los bordes (`ratio` 0.49/0.50/0.99/1.00, `minimo = 0`), lotes vencidos excluidos del stock (D2), etiquetas de tiempo (vencido, hoy, mañana, 4 días, no vence), lista de compras, y los cálculos de Compras (incluidos los casos sin datos)
- [x] Pruebas específicas de Compras: **D23** consumo diario ignora `MERMA` y ajustes, "aprendiendo" con < 7 días o < 2 usos, `diasCobertura` en 0/1/3/4 y con stock 0; **D24** insumo con 2 de 5 lotes perdidos aparece y uno con 10 % no, la sugerencia solo sale si es menor a la compra típica, sin consumo no hay sugerencia; **D25/D17** lote vencido y luego mermado cuenta una vez, ventana de 7 días (movimiento de hace 6 días dentro, de hace 8 fuera) y comparación con los 7 anteriores; **D27** el encargado recibe los montos en `null`. Siguen las pruebas de D15 y D21 (consistencia de alertas)
- [x] **Pruebas de D14 (marca de tiempo única):** resolver una alerta y su movimiento graba el **mismo** `LocalDateTime` en los dos; un uso registrado **el mismo día** que vence el lote (a cualquier hora, incluidas las 23:59) **sí** cuenta como usado a tiempo; uno del día siguiente no
- [x] **Pruebas de D15 (cierre automático):** un lote con alerta `VENCE_PRONTO` activa que llega a 0 por FEFO, por `uso-lote` y por `AJUSTE_SALIDA` deja la alerta en `RESUELTA_USADA` en los tres casos, y no queda ninguna alerta activa apuntando a un lote agotado
- [x] **Pruebas de D17 (sin doble conteo):** un lote que vence y luego se marca como merma suma su valor **una sola vez** a "S/ perdido" y cuenta como **un** producto perdido
- [x] **Pruebas de D21 (reevaluar al editar la fecha):** alargar la fecha fuera de la ventana deja la alerta `DESCARTADA`; acortarla dentro de la ventana crea la alerta sin duplicar una existente; un lote `VENCIDO` al que se le corrige la fecha a futuro vuelve a `VIGENTE` **y su cantidad reaparece en el stock del insumo**
- [x] Datos de demo en `DataInitializer` bajo perfil `demo`

**Terminado cuando:** `./mvnw test` verde con ≥ 25 pruebas de lógica de negocio, el esquema se crea solo y, con el perfil `demo`, la base tiene el restaurante de ejemplo (1 lote vence mañana, 2 en ≤7 días, 2 insumos bajo el mínimo, el resto bien).

> **F2 cerrada el 26 de octubre de 2026.** `./mvnw test` corre **100 pruebas** en verde. Con el perfil `demo` la base queda con los 6 insumos del prototipo: Salsa de ají vence mañana, Crema de ají en 4 días y Mayonesa en 6; **Pollo (8 de 20 kg) y Aceite (2 de 3 bidones)** son los 2 por comprar, y Papa queda bien. "Lo que se botó" sale con 2 eventos (S/ 120) frente a S/ 90 la semana anterior.
>
> **D30** quedó decidida y registrada. Añadido sobre lo previsto, por los ajustes de Rafael al plan: la consulta de stock **filtra también por fecha**, así que un lote vencido ayer no suma aunque el proceso diario no haya corrido; `LoteService.cerrarVencidos(hoy)` se escribió y se probó en esta fase (el `@Scheduled` de la F3 solo lo llamará); y toda fecha que participa en un cálculo se asigna desde un `Clock` inyectado, nunca con `@CreationTimestamp`.
>
> Decisión de alcance: el stack de `Producto` y el de `AlertaInventario` se borraron enteros, incluidos sus controladores. Tras esta fase **la API expone solo `/auth`**; la F3 escribe todos los endpoints de §3 contra el modelo nuevo. `Role` sigue en `ADMIN`/`USER` hasta la F3, tal como dice el plan.

**Cómo probarlo:** `./mvnw test`; luego `./mvnw spring-boot:run -Dspring-boot.run.profiles=demo` y revisar las tablas con `psql` o cualquier cliente: los stocks derivados deben coincidir con la suma de lotes.

---

### F3 · API REST y pruebas (semana 3)

**Objetivo:** todos los endpoints de §3 funcionando, con rol y empresa verificados.

- [x] `Role` → `DUENO`/`ENCARGADO` y `@PreAuthorize` en todos los controladores
- [x] `InsumoController`, `LoteController`, `MovimientoController`
- [x] `AlertaController` con las acciones de un toque y `alertaOrigen` en el movimiento
- [x] `ComprasController` (lista + resumen), `InicioController`
- [x] `ConfiguracionAlertaController`, `HistorialController`, `UsuarioController`
- [x] Generación de alertas (D18): `@Scheduled` a las **00:05 `America/Lima`** + **al arrancar la app** + al registrar movimientos (listener adaptado). La hora configurable del restaurante es solo la del resumen diario
- [x] Auto-resolución de `STOCK_BAJO` al reponer; cierre `RESUELTA_USADA` al agotar un lote avisado (D15); `EXPIRADA` + lote `VENCIDO` al pasar la fecha; reevaluación de alertas al editar la fecha de un lote (D21)
- [x] DTOs y mappers; validación Bean Validation en todos los request
- [x] Pruebas `@WebMvcTest` por controlador (200/400/403/404/409) y **una prueba explícita de aislamiento multi-tenant**: el usuario de la empresa A recibe 404 al pedir un insumo de la empresa B
- [x] Colección de Postman o archivo `.http` en `docs/`

**Terminado cuando:** `./mvnw test` verde, todos los endpoints de §3 responden, ninguno filtra datos de otra empresa y un encargado recibe 403 en los endpoints de dueño.

> **F3 cerrada el 27 de octubre de 2026.** `./mvnw test` corre **134 pruebas** en verde. **35 endpoints**, ninguno sin `@PreAuthorize` y ninguno aceptando un `empresaId` del cliente. `Role` pasó a `DUENO`/`ENCARGADO` en backend y frontend.
>
> Añadido sobre lo previsto, por los ajustes de Rafael: `POST /dev/proceso-diario` bajo `@Profile({"dev","demo"})`; el proceso diario trata **cada empresa en su propia transacción** y sigue con las demás si una falla; `DELETE /alertas/{id}` deja la alerta en `DESCARTADA` y nunca la borra; y `PATCH /usuarios/{id}` no deja que el dueño se cambie el rol ni se deshabilite siendo el único activo (409).
>
> Lo que §3 no decía y la F2 obligó a cambiar: `/compras/resumen` sin `gasto` (D26 es de F5); `botado.items[]` son **eventos de pérdida** y no lotes, porque con D30 un lote puede aparecer dos veces; y `/alertas/{id}/malograda` sobre un lote ya vencido no crea movimiento y lo dice en `movimientoCreado`.
>
> **Las 12 pruebas de integración encontraron un bug que las de mocks no podían ver:** `LazyInitializationException` al armar los DTO fuera de la transacción (las `@ManyToOne` son LAZY y `open-in-view` está desactivado). Listar alertas, listar movimientos y registrar una merma devolvían 500. Arreglado con `@EntityGraph` y `JOIN FETCH`.
>
> Las 12 **corren en local y en CI**. Hizo falta fijar `api.version=1.44` en `backend/src/test/resources/docker-java.properties`: Docker 29 exige API ≥ 1.44, docker-java negociaba una más antigua y el daemon respondía 400 a `/info`. Y el contenedor pasó a ser **singleton**, porque con `@Container` Testcontainers lo paraba al acabar cada clase mientras Spring reutilizaba el contexto, dejando a la segunda clase apuntando a un contenedor muerto. El CI conserva el paso que falla si aparecieran como saltadas.

**Cómo probarlo:** recorrer el flujo completo por Postman — registrar restaurante → crear insumo → crear lote que vence mañana → forzar el proceso de alertas → ver la alerta → POST `/alertas/{id}/usada` → comprobar que el stock bajó y la alerta quedó `RESUELTA_USADA`; registrar una merma y comprobar que aparece en `/compras/resumen` → `botado`, y que con token de encargado los montos vienen en `null`.

---

### F4a · Esqueleto del frontend, Inicio y Stock (semana 4)

**Objetivo:** las dos pantallas que el usuario mira todos los días.

- [x] Paleta y tipografía del prototipo en `index.css` (tokens Tailwind v4)
- [x] `Layout` responsive: sidebar en escritorio, barra inferior en celular
- [x] `types/index.ts` reescrito; `api/inicio.ts`, `insumos.ts`, `movimientos.ts` (los de `alertas` y `compras` los escribe la F4b, que es donde se usan)
- [x] `StatCard` con variantes semánticas; `EstadoBadge` con color **y** palabra; `BarraNivel`
- [x] **Inicio**: 3 contadores — "Vencen esta semana", **"Por comprar"** (D13) y "Todo bien" — + lista "Vence primero" + "Ya la usé" en un toque
- [x] **Stock**: tabla Insumo · Hay · Mínimo · Nivel · Estado, buscador por nombre y código, "+ Compré" / "− Usé"
- [x] Estados de carga, vacío y error en ambas

**Terminado cuando:** con la base en modo demo, Inicio muestra 3 / 2 / 14 en "Vencen esta semana" / "Por comprar" / "Todo bien" y la lista ordenada por vencimiento con los colores correctos; "Ya la usé" baja el stock sin recargar la página; Stock refleja los 5 insumos del prototipo con sus estados.

> **F4a cerrada el 27 de octubre de 2026.** Con el perfil `demo`, Inicio muestra **3 / 2 / 1** (los datos de demo tienen 6 insumos, no los 20 del prototipo), la lista ordenada con Salsa en rojo y Crema y Mayonesa en ámbar, y Stock los 6 insumos con Pollo en "Stock bajo" y Aceite en "Queda poco". "Ya la usé" baja el contador y quita la fila sin recargar, y deja un toast con lo registrado. Capturas en `docs/capturas/`.
>
> **Contraste verificado**, y dos pares del prototipo no llegaban a 4.5:1: blanco sobre el terracota `#CB6843` (3.75:1) y terracota sobre tinta (4.23:1). Se añadieron `--color-acento-fuerte` `#B45532` para fondos con texto blanco (4.90:1) y `--color-acento-claro` `#D37F5F` para texto sobre la barra oscura (5.27:1). Sobre ámbar y sobre los fondos tenues el texto va en tinta: blanco sobre `#E0A82E` es 2.14:1.
>
> Tres campos nuevos en la API para no duplicar textos en el frontend (requisito 5): `Lote.cantidadEtiqueta`, `Insumo.hayEtiqueta` y `Insumo.minimoEtiqueta`, ya pluralizados por `Unidad.etiqueta()`.
>
> Cambio sobre el plan: los tres contadores van **en fila también en celular**. Apilados empujaban "Vence primero" fuera de pantalla, y la promesa de Inicio es verlo de un vistazo.

**Cómo probarlo:** navegador a 1280px y a 375px (barra inferior visible, nada de scroll horizontal); registrar un uso y verificar que Inicio y Stock quedan consistentes.

---

### F4b · Registrar compra, Alertas y Compras (semana 5)

**Objetivo:** cerrar el ciclo completo de uso.

- [x] **Registrar compra en 3 toques**: 3 columnas (`/insumos/frecuentes`, cantidades frecuentes, 4 opciones de vencimiento), resumen en una línea, Guardar; "Otro…" crea el insumo sobre la marcha
- [x] **− Usé**: el mismo patrón, sin la columna de vencimiento
- [x] **Alertas**: tarjetas de vencimiento ("Ya la usé" / "Se malogró") y de stock bajo ("Agregar a compras", que **solo navega** a `/compras` — D20, D22) + panel "Cómo te avisamos"
- [x] **Compras** (`/compras`, ambos roles): 4.1 lista de compras (checkboxes, cantidad sugerida, días que te dura, "Marcar como comprado" con fecha de vencimiento, "Enviar por WhatsApp" vía `wa.me`); 4.2 Cuánto te dura (+ "Ajustar mínimo"); 4.3 Qué estás comprando de más; 4.4 Lo que se botó (S/ solo dueño, comparación con la semana anterior); cada bloque con su línea de ayuda y su mensaje de "sin datos"
- [x] **Detalle de insumo**: editar insumo, editar lotes (cantidad y fecha — E7 #1) e historial del insumo (E7 #3)

**Terminado cuando:** se puede registrar una compra en 3 toques sin teclear, resolver una alerta desde Alertas, enviar la lista por WhatsApp, y ver en Compras cómo una merma aparece en "Lo que se botó" y cómo un uso cambia los días que te dura.

**Cómo probarlo:** recorrido completo en el navegador partiendo de base vacía: crear restaurante → registrar 3 compras → registrar un uso → esperar/forzar alertas → resolver una → marcar otra como "Se malogró" → mirar Compras (con dueño y con encargado). Contar los toques de la compra: deben ser 3 + Guardar.

**Cerrada el 28 de octubre de 2026.** Añadido sobre lo previsto: una quinta
opción de vencimiento ("No vence", D32), cantidades de uso propias y un relleno
por defecto cuando el insumo no tiene historia (D32), `usaVencimiento` en la
lista de compras para preseleccionarla, y etiquetas nuevas en la API
(`ItemCompraDTO`, `CoberturaDTO`, `SobrecompraDTO`, `ItemBotadoDTO`,
`MovimientoResponseDTO`) más `GET /insumos/unidades`, para que ningún texto se
arme en el frontend. El historial de un insumo pasó a incluir el de sus lotes:
sin eso la pantalla salía casi siempre vacía, porque lo que se corrige es el
lote. El mensaje de una alerta de vencimiento se recalcula al leerla; el
guardado se congelaba el día que nació.

Fuera: el "Deshacer" del toast sigue anotado para F5, y D26 (cuánto gastaste en
compras) sigue sin implementarse, como estaba previsto. La marca de leídas es
un botón "Marcar como leídas", no automática.


---

### F5 · Ajustes de E7, ayudas en pantalla y datos de demo (semana 6, días 1–3)

**Objetivo:** cerrar los 4 puntos obligatorios del feedback E7 y dejar la demo lista.

- [x] **E7 #1 — editar lo registrado:** fecha de vencimiento y cantidad de un lote editables desde el detalle del insumo y desde la fila de Inicio; cada edición deja `CambioRegistro` + `AJUSTE_ENTRADA`/`AJUSTE_SALIDA`, y cambiar la fecha reevalúa las alertas del lote (D21), incluido devolver a `VIGENTE` un lote que estaba `VENCIDO` por un error de tipeo
- [x] **E7 #2 — ID interno:** `#0042` / `#L0137` visibles en gris pequeño en Stock, detalle, alertas e historial; el buscador encuentra por código
- [x] **E7 #3 — historial:** pestaña por insumo/lote y vista general `/historial` para el dueño, con qué cambió, de qué a qué, quién y cuándo
- [x] **E7 #4 — señalización:** una línea de ayuda por sección, leyenda de colores descartable (recordada en `localStorage`), textos en español peruano revisados uno por uno
- [x] `/usuarios`: el dueño crea encargados
- [x] Datos de demo pulidos y repetibles (un botón o comando que reinicie la demo), con ~4 semanas de usos, un insumo con pérdidas repetidas (para "Qué estás comprando de más") y pérdidas en los últimos 7 días y en los 7 anteriores, todo relativo a la fecha de ejecución
- [ ] Si sobra tiempo: "Cuánto gastaste en compras" (D26)
- [x] **Hecho: "Deshacer" de 5–10 s en el toast de "Ya la usé"**. Es un toque sin confirmación sobre algo que mueve el stock, y equivocarse de fila es fácil; hoy la única salida es editar el lote desde el detalle del insumo
- [x] Revisión de accesibilidad mínima: contraste, tamaño de toque ≥ 44 px, nunca solo color

**Terminado cuando:** los 4 ajustes de E7 se pueden demostrar en vivo uno por uno, y alguien que nunca vio la app entiende cada sección sin explicación.

**Cómo probarlo:** prueba con una persona ajena al proyecto: que registre una compra, se equivoque de fecha a propósito, la corrija y encuentre la corrección en el historial — sin ayuda.

---

**Cerrada el 28 de octubre de 2026.** Añadido sobre lo previsto: `/historial`
general con filtros de insumo, tipo y fechas; el menú "Mi cuenta" para no
meter un quinto destino en la barra (la barra sigue con cuatro para los dos
roles); `POST /dev/demo/reiniciar` con doble cerrojo (D33); y el usuario
encargado dentro del cargador, que antes había que crear a mano.

El "Deshacer" (D34) compensa con un ajuste y marca el movimiento como
revertido: "Lo que se botó" y "Cuánto te dura" dejan de contarlo, pero el
historial lo sigue contando como lo que pasó.

De E7 #1 falta una cosa: **la edición no se abre desde la fila de Inicio**,
solo desde el detalle del insumo. En Inicio la fila tiene un único botón —"Ya
la usé"— y el caso que se quería cubrir ahí (tocarlo sin querer) lo resuelve el
"Deshacer". Añadir un segundo botón a esa fila habría roto el "de un vistazo"
que la pantalla promete.

Fuera, a propósito: D8 (importador CSV) y D26 (gasto en compras) siguen sin
hacer, como estaba previsto. Y el resumen diario por correo (D9) sigue fuera.

---

### F6 · Despliegue (semana 6, días 4–5)

- [x] `Dockerfile` multi-stage del backend (JRE 21, usuario no root, JVM para 512 MB) y perfil `prod`. `ddl-auto` se queda en `update`: **D35**, con lo que se cierra la última decisión técnica abierta
- [x] **Render** en vez de Railway, y **Neon** en vez del PostgreSQL de Render (**D37**): `render.yaml` como Blueprint, con los secretos fuera del repositorio
- [x] `/actuator/health` público y sin detalles, sin mirar la base (**D36**)
- [x] El cargador de la demo es idempotente y Hikari aguanta que la base se suspenda; probado apagando y encendiendo la base
- [x] Frontend en **Vercel** (D11) con `VITE_API_URL` apuntando a Render; `vercel.json` con rewrite SPA y cabeceras
- [x] Imagen verificada en local con `--memory=512m`: arranca, carga la demo y se queda en ~315 MB; arranque en frío de 31–43 s
- [x] [`docs/despliegue.md`](despliegue.md): pasos de los tres paneles, variables, "Antes de la feria" y checklist posterior
- [x] `docs/decisiones.md` (D35, D36, D37) y este plan al día
- [ ] **Lo que hace Rafael:** crear los tres servicios, poner las variables y recorrer el checklist de `docs/despliegue.md`
- [ ] CORS de producción verificado; HTTPS; sin stacktraces expuestos
- [ ] Cuenta de demo cargada en producción y probada **desde un celular real**

**Terminado cuando:** la URL pública funciona desde un celular con datos móviles, el ciclo completo (compra → alerta → "Ya la usé" / "Se malogró" → Compras) corre en producción, y el `.env` no está en git.

**Cómo probarlo:** abrir la URL en un celular ajeno, crear un restaurante nuevo y hacer el recorrido completo cronometrando la compra.

---

### F7 · Colchón y feria (semana 6, resto)

- [ ] Arreglar lo que salga de la prueba con usuarios reales
- [ ] Guion de demo de 3 minutos
- [ ] Plan B: captura de pantalla o video por si falla el internet de la feria
- [ ] Revisión final de seguridad: ningún endpoint sin `@PreAuthorize`, ninguna consulta sin filtro de empresa, ningún secreto en git

> **Reserva deliberada.** Seis semanas para una persona sola es ajustado.
>
> Si **sobra** tiempo, el orden para gastarlo es: importador de CSV/Excel (D8, el gancho más fuerte para la feria porque varios entrevistados ya usan Excel) → resumen diario por correo (D9) → pulido visual.
>
> Si hay que **recortar**, el orden de sacrificio es: `/usuarios` (un solo usuario por restaurante en la demo) → vista general de historial (dejar solo el historial por insumo) → "Qué estás comprando de más" (D24; dejar "Cuánto te dura" y "Lo que se botó"). **Nunca** se sacrifican: las alertas de vencimiento, la pantalla de 3 toques, ni los 4 puntos de E7.

---

## 6. Riesgos y preguntas abiertas para Rafael

### Riesgos

| # | Riesgo | Mitigación |
|---|---|---|
| 1 | **Secretos heredados de EasyMype**: la clave de Resend (`resend.api.key=re_...`) y el JWT secret por defecto (`404E6352...`) están escritos en claro en su `application.properties`. Si se copian, quedan en el repo de Traza. | Rafael revoca la clave de Resend por su cuenta. En F1 el `application.properties` se **escribe desde cero**, con `APP_JWT_SECRET` sin valor por defecto y `RESEND_API_KEY` vacío, más un grep de verificación antes del primer commit (checklist de F1). |
| 2 | `server.error.include-stacktrace=always` en EasyMype filtra la estructura interna en cada error. | Quitarlo en F1. |
| 3 | **El stock derivado es el cambio más caro.** En EasyMype es una columna; en Traza es una suma sobre lotes. Si se calcula ingenuamente en cada fila de la tabla Stock, son N+1 consultas. | Una sola consulta agregada (`GROUP BY insumo_id`) en `InsumoRepository`. Si rinde mal, columna `stockCache` recalculada en cada movimiento — pero solo si se mide el problema. |
| 4 | **6 semanas, una persona.** Es el riesgo principal. | Fases cortas con commit al final de cada una, y el orden de sacrificio ya escrito arriba. |
| 5 | La sección Compras vacía el día de la feria ("aprendiendo cuánto usas" en todo) si la demo arranca sin historia. | Datos de demo con ~4 semanas de usos y pérdidas, generados relativos a la fecha de ejecución (F5). |
| 6 | Confusión entre "bajo el mínimo" y "Stock bajo (rojo)" (§2.5, D1): son dos cosas distintas y es fácil equivocarse al implementar. | Dos métodos con nombres distintos (`estaBajoElMinimo()` / `calcularEstado()`), probados por separado. |
| 7 | Promedios engañosos en "Cuánto te dura" y "Qué estás comprando de más" con poca historia (un insumo nuevo con un solo uso grande parecería consumirse rapidísimo). | Umbral mínimo de datos (D23: ≥ 7 días y ≥ 2 usos) y mensaje explícito "Aún estamos aprendiendo cuánto usas"; umbrales de D24 como constantes con nombre para ajustarlos tras los pilotos. `fechaResolucion` y la marca de tiempo única (D14) siguen importando para la consistencia del panel de Alertas (D15, D21). |
| 8 | La ventana rodante de 7 días de "Lo que se botó" (D4, D25) hace que las cifras **bajen solas** con el paso de los días si no hay actividad nueva. En la feria puede parecer un error. | Los datos de demo se generan **relativos a la fecha de ejecución**, no con fechas fijas, para que la ventana siempre los contenga. |
| 9 | El frontend de EasyMype no tiene ninguna prueba y el backend no tiene pruebas de integración de la lógica nueva. | El peso de las pruebas va en el backend (F2 y F3), que es donde está la lógica. El frontend se prueba a mano con el recorrido guion. |
| 10 | `ddl-auto=update` en producción puede dejar la base en un estado raro tras un cambio de modelo. | Mantener `update` durante el desarrollo y decidir en F6 (única decisión técnica abierta, ver abajo). |

### Preguntas abiertas

**Ninguna de producto.** Las 12 iniciales y las 9 que salieron de la revisión del plan se cerraron el 26 de octubre de 2026 y están en `docs/decisiones.md` (D1–D21); este plan y `docs/producto.md` ya las reflejan.

Queda una sola decisión técnica, que no bloquea nada antes de F6:

- **`ddl-auto` en producción.** Se trabaja con `update` durante el desarrollo. En F6 se decide si el perfil `prod` pasa a `validate` (más seguro: la app no arranca si el esquema no coincide, pero obliga a versionar el esquema a mano) o se queda en `update` (más simple, riesgo de dejar la base en un estado raro tras un cambio de modelo). Dado que es una demo de feria con una sola base, lo previsible es quedarse en `update`.

Si al implementar aparece algo que `docs/producto.md` no responde, la regla de `CLAUDE.md` sigue en pie: preguntar antes de inventarlo, y anotar la respuesta en `docs/decisiones.md` como D13 en adelante.
