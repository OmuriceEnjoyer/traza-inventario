# Traza — registro de decisiones

Decisiones de producto y técnicas que no estaban cerradas en `docs/producto.md` y que afectan al código. Una línea por decisión, con su motivo. Se citan desde `docs/PLAN.md` como D1, D2, …

Cuando aparezca algo nuevo que `docs/producto.md` no responda: preguntar antes de inventarlo (regla de `CLAUDE.md`) y anotar la respuesta aquí como D22 en adelante, con su fecha.

---

## 26 de octubre de 2026 — las 12 preguntas abiertas del plan inicial

Decidió: Rafael. Contexto: redacción de `docs/PLAN.md` a partir de `producto.md`, `prototipo.pdf` y `feedback-E7.pdf`.

| # | Decisión | Motivo |
|---|---|---|
| **D1** | **Estado de stock por ratio:** `<50 %` del mínimo = **Stock bajo** (rojo), `50–99 %` = **Queda poco** (ámbar), `≥100 %` = **Bien** (verde). "Estar bajo el mínimo" (`hay < mínimo`) es un **concepto aparte** que manda en alertas, lista de compras y el contador de Inicio (que D13 rebautizó "Por comprar"). | La regla literal de `producto.md` ("rojo = por debajo del mínimo, ámbar ≤150 %") contradecía el prototipo: el Aceite (2 de mínimo 3) aparece ámbar y la Mayonesa (3 de mínimo 2) verde. El ratio reproduce las 5 filas del prototipo; separar "bajo el mínimo" explica que el contador diga 2 y la lista de compras tenga esos mismos 2 insumos. `producto.md` fue corregido. |
| **D2** | **El stock no incluye lotes vencidos.** Un lote deja de sumar al stock el día siguiente a su vencimiento; sigue visible en Alertas y cuenta como pérdida en Semana hasta que se resuelva. | Si lo vencido siguiera sumando, el restaurante creería tener pollo que en realidad hay que botar — justo el error que Traza promete evitar. |
| **D3** | **Dinero "dejado de perder": cuenta todo lote usado antes de vencer que tuviera una alerta de vencimiento activa en ese instante**, sin importar si el uso se registró desde la alerta, desde Inicio o desde Stock. No depende de `movimiento.alertaOrigen`, sino de la vida de la alerta (`createdAt` ≤ fecha del movimiento ≤ `fechaResolucion`). | La lectura estricta (solo lo que nace de tocar el botón de la alerta) daba números artificialmente bajos para un dueño que trabaja desde Stock. Lo que la métrica mide es "lotes avisados como por vencer que se usaron a tiempo", y eso es cierto igual desde qué pantalla se registre. |
| **D4** | **Ventana de Semana: 7 días rodantes** (`[hoy − 6 días, ahora]`, `America/Lima`), etiquetada en la UI como **"Últimos 7 días"**. | Rodante garantiza que siempre haya datos, incluido el día de la feria. La etiqueta evita que se confunda con una semana calendario. |
| **D5** | **Los 3 contadores de Inicio cuentan insumos**, no lotes. | Coincide con el "14" del prototipo y es lo que el dueño tiene en la cabeza ("me faltan 2 cosas"), no un recuento de compras. |
| **D6** | **Unidades (lista cerrada, 16):** `KG, GRAMO, LITRO, MILILITRO, UNIDAD, BALDE, BIDON, SACO, CAJA, PAQUETE, DOCENA, LATA, BOTELLA, BOLSA, JABA, ATADO`. | Enum y no texto libre para que "Kg" y "kilo" no sean unidades distintas y para poder pluralizar bien. Las 6 últimas se agregaron por ser del rubro gastronómico peruano. |
| **D7** | **El encargado no ve Semana ni el historial general.** Sí ve el historial del insumo o lote que abre. Su barra de navegación tiene 3 destinos, no 4; `/semana` y `/historial` le responden 403. | El dinero y la auditoría general son del dueño. El historial puntual sí le sirve: necesita comprobar que corrigió bien una fecha. |
| **D8** | **Importador de CSV/Excel fuera de alcance**, pero es el **primer candidato a rescatar si sobra tiempo en F5**. | No está en `producto.md` ni en el prototipo, y la regla 5 manda "más simple". Pero varios entrevistados ya llevan su inventario en Excel y EasyMype trae el importador hecho, así que es el mejor uso del tiempo sobrante. |
| **D9** | **Resumen diario por correo fuera de F3**; se decide en F5 según el tiempo. Solo aviso en la app mientras tanto. | `producto.md` ya lo marcaba como opcional ("solo si es trivial"). Requiere cuenta propia de Resend y dominio verificado, que no es trivial. |
| **D10** | **Inicio muestra 10 lotes** en "Vence primero", con un "ver todos". | Suficiente para el vistazo que promete la pantalla, sin volverla una lista infinita. |
| **D11** | **Frontend en Vercel.** | EasyMype ya trae un `vercel.json` que funciona; es el camino con menos fricción. Backend y PostgreSQL en Railway, sin AWS. |
| **D12** | **Borrado de insumos: baja lógica** (`activo = false`), bloqueada con `409` si el insumo tiene lotes vigentes. | Un borrado real rompería el historial de cambios (E7 #3) y las métricas de Semana, que referencian insumos pasados. |

### Decisión asociada, sin número: secretos

El `application.properties` de Traza **se escribe desde cero en F1**, no se copia el de EasyMype. Ni la clave de Resend (`re_...`) ni el JWT secret por defecto (`404E6352...`) llegan a `backend/`. `APP_JWT_SECRET` va **sin valor por defecto** (si falta la variable, la app no arranca: un secreto por defecto en producción es un secreto público) y `RESEND_API_KEY` por defecto vacío. Rafael revoca la clave de Resend expuesta por su cuenta.

---

## 26 de octubre de 2026 — revisión del plan

Decidió: Rafael, tras revisar `docs/PLAN.md` con otra persona. Son ajustes de robustez: ninguno cambia el alcance, varios evitan que una cifra salga mal en silencio.

| # | Decisión | Motivo |
|---|---|---|
| **D13** | El contador de Inicio se llama **"Por comprar"**, no "Stock bajo". El cálculo no cambia (`stock < mínimo`); en la API el campo es `porComprar`. | Con el nombre anterior había tres etiquetas parecidas en pantalla — el estado rojo "Stock bajo" de la tabla, el ámbar "Queda poco" y el contador — y la de Inicio no coincide con el estado rojo (D1). "Por comprar" dice lo que el dueño tiene que hacer y enlaza con la lista de compras. |
| **D14** | Al resolver una alerta y registrar su movimiento se usa **la misma marca de tiempo** para ambos, capturada una vez. La condición (b) de la métrica de dinero es `movimiento.fecha.toLocalDate() <= lote.fechaVencimiento`. | Dos `now()` seguidos pueden dejar `fechaResolucion` unos milisegundos después del movimiento y tumbar la condición "la alerta estaba activa" sin que nadie lo note. Y comparar día contra día hace que usar algo el mismo día que vence cuente como a tiempo, que es lo que entiende un cocinero. |
| **D15** | Si un lote con alerta `VENCE_PRONTO` activa llega a `cantidadRestante = 0` **por cualquier vía** (FEFO, `uso-lote` desde Stock, `AJUSTE_SALIDA`), su alerta se cierra como `RESUELTA_USADA` **en la misma transacción**. | Si no, quedan alertas apuntando a lotes que ya no existen: el panel de Alertas y las métricas dirían cosas distintas sobre el mismo hecho. |
| **D16** | `costoUnitarioReferencia` es **obligatorio y > 0** al crear un insumo. `costoTotal` del lote sigue siendo opcional. | Es la red de seguridad del dinero: sin él, un lote sin `costoTotal` valoriza en 0 y "S/ dejado de perder" sale 0 sin explicación visible. Pedir un costo aproximado al crear el insumo cuesta un campo; que la cifra de la feria salga en cero cuesta mucho más. |
| **D17** | "S/ perdido" **sin doble conteo**: el valor de un lote vencido se cuenta una sola vez, al vencer; una merma posterior sobre un lote ya `VENCIDO` no vuelve a sumar. Los productos perdidos cuentan cada lote una vez aunque pase por los dos estados. | Lo natural es que el usuario marque "Se malogró" sobre algo que ya venció — es la misma pérdida contada dos veces, y exagerar las pérdidas propias le quita credibilidad a toda la sección. |
| **D18** | Generación de alertas: job a las **00:05 `America/Lima`** + **al arrancar la aplicación** + al registrar movimientos. La hora configurable (7:30 a. m.) es solo la del **resumen**, no la de generación. | A las 00:05 las etiquetas ya dicen "Vence hoy" al abrir la app en la mañana. El disparo al arrancar cubre que la instancia de Railway esté dormida o se reinicie a esa hora. Separar generación de resumen evita que cambiar la hora del aviso retrase las alertas. |
| **D19** | `TipoMovimiento` usa **`AJUSTE_ENTRADA`** y **`AJUSTE_SALIDA`** en vez de un único `AJUSTE`. | `cantidad` siempre es positiva y el signo lo da el tipo; con un solo `AJUSTE` el signo quedaba implícito y cada consulta tendría que interpretarlo. Dos tipos hacen que los filtros ("qué salió esta semana") se escriban sin casos especiales. |
| **D20** | Se elimina `POST /alertas/{id}/a-compras`. El botón "Agregar a compras" **solo navega** a `/alertas/compras`. | La lista de compras se deriva de `stock < mínimo`; no hay nada que marcar. El endpoint habría creado un segundo estado que mantener sincronizado con el primero, sin aportar nada al usuario. |
| **D21** | Editar `lote.fechaVencimiento` **reevalúa sus alertas** en la misma transacción: sale de la ventana → `DESCARTADA`; entra → se crea; estaba `VENCIDO` por error y la nueva fecha es futura → vuelve a `VIGENTE` y su cantidad regresa al stock. | E7 #1 pedía poder corregir la fecha "por si se equivocaron al tipear". Sin reevaluar, la corrección arregla el dato pero deja la alerta vieja en pantalla y, en el peor caso, el stock enterrado para siempre en un lote marcado vencido por un error de dedo. |

---

## Pendientes de decidir

| Qué | Cuándo | Estado |
|---|---|---|
| `ddl-auto` del perfil `prod`: `validate` o `update` | F6 | Abierta. No bloquea nada antes de esa fecha. Lo previsible para una demo de feria con una sola base es quedarse en `update`. |
