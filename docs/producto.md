# Traza — especificación del producto

Fuente: prototipo propuesto (`docs/prototipo.pdf`) + feedback de 5 usuarios (E7, S10). Datos de ejemplo del prototipo: Salsa de ají, Mayonesa, Crema de ají, Pollo, Aceite, Papa.

> Actualizado el 26 de octubre de 2026 con las 12 decisiones de `docs/decisiones.md`. Lo que cambió respecto de la primera versión: la regla de estado de stock (§2) y las definiciones de las métricas de Semana (§4).

## Usuario
Dueños y encargados de compras de restaurantes pequeños que hoy llevan su inventario de memoria, en un cuaderno o en Excel. Poco tiempo, poca paciencia para software, muchos usan celular o tablet.

## Promesa
> Para dueños y encargados de compras de restaurantes pequeños que hoy llevan su inventario de memoria, en un cuaderno o en Excel, les avisamos qué insumos vencen en los próximos días y cuáles se están acabando, sin que tengan que aprender un programa nuevo, para que boten menos comida por vencimiento y no saquen platos de la carta por quedarse sin insumos.

## Tres reglas de diseño (de las entrevistas)
- **Cero aprendizaje:** una pantalla que se entiende sola (2 de 8 entrevistados señalaron la falta de conocimiento técnico como barrera).
- **Imita su apaño:** colores y fechas a la vista, como las fichas de vencimiento caseras que una entrevistada pega en sus productos.
- **Avisa antes:** la alerta llega antes de que venza (5 de 8 reportaron pérdidas por vencimiento).

## Conceptos
- **Insumo:** lo que el restaurante compra (Salsa de ají). Tiene ID interno, nombre, unidad, **mínimo** definido por el dueño, y costo unitario de referencia, **obligatorio al crear el insumo** (es lo que permite que las cifras de dinero de Semana nunca salgan en cero por falta de costo; el costo de cada compra concreta sigue siendo opcional). Las unidades son una lista cerrada de 16: kg, gramo, litro, mililitro, unidad, balde, bidón, saco, caja, paquete, docena, lata, botella, bolsa, jaba, atado.
- **Lote:** una compra concreta de un insumo: cantidad, fecha de vencimiento (opcional para no perecibles), fecha de registro, costo. El stock de un insumo = suma de sus lotes vigentes. Se consume primero lo que vence primero (FEFO).
- **Movimiento:** compra (+), uso (−), merma "se malogró" (−, cuenta como pérdida). Alimenta el historial y la sección Semana.

## Navegación: 4 secciones
Barra lateral (escritorio) / barra inferior (celular): **Inicio · Stock · Alertas · Semana**.

### 1. Inicio — "Lo que vence primero, de un vistazo"
- Fecha de hoy arriba a la derecha.
- Tres contadores: **Vencen esta semana**, **Por comprar** (insumos con `hay < mínimo`), **Todo bien**. El segundo se llama "Por comprar" y no "Stock bajo" para no confundirse con el estado rojo de la tabla de Stock, que usa otro cálculo.
- Lista "Vence primero": lotes ordenados por fecha de vencimiento; cada fila con nombre, cantidad, etiqueta de tiempo ("Vence mañana", "En 4 días") y color (rojo ≤1 día o vencido, ámbar ≤7 días).
- Botón **"Ya la usé"** en cada fila (un toque).

### 2. Stock — "Cuánto hay frente a lo que necesitas"
- Botones **"+ Compré"** y **"− Usé"**, y buscador de insumos.
- Tabla: Insumo · Hay · Mínimo · Nivel (barra) · Estado.
- Estado, según la proporción entre lo que hay y el mínimo (`ratio = hay / mínimo`):
  - **Stock bajo** (rojo): `ratio < 50 %`.
  - **Queda poco** (ámbar): `50 % ≤ ratio < 100 %`.
  - **Bien** (verde): `ratio ≥ 100 %`. Si el mínimo es 0, siempre Bien.
  - Los dos umbrales son configurables por restaurante, no fijos en el código.
- **"Estar bajo el mínimo" (`hay < mínimo`) es un concepto distinto del color**: es lo que dispara la alerta de stock bajo, lo que entra a la lista de compras y lo que cuenta el contador "Por comprar" de Inicio. Un insumo puede estar bajo el mínimo y pintarse ámbar ("Queda poco") en vez de rojo.
  - Ejemplo del prototipo: Pollo (8 de 20 kg, ratio 40 %) sale **rojo**; Aceite (2 de 3 bidones, ratio 67 %) sale **ámbar**; los dos están bajo el mínimo, por eso el contador "Por comprar" dice 2 y la lista de compras tiene esos mismos 2 insumos.
- El mínimo lo define el dueño por insumo.
- El stock de un insumo **no incluye los lotes vencidos**: un lote deja de sumar al día siguiente de su vencimiento, aunque sigue visible en Alertas y cuenta como pérdida en Semana.

### 2b. Agregar insumo / registrar compra — "en 3 toques"
Una sola pantalla, tres columnas:
1. **¿Qué compraste?** — elegir de la lista (los más usados primero) u "Otro…" para crear uno nuevo.
2. **¿Cuánto?** — botones grandes con cantidades frecuentes + "Otra cantidad".
3. **¿Cuándo vence?** — "En 1 semana", "En 1 mes", "En 3 meses", "Elegir fecha".
Resumen en una línea ("Salsa de ají · 5 baldes · vence en 1 mes") + **Guardar**.

### 3. Alertas — "Avisa de lo que vence y de lo que se acaba"
- Tarjetas de **vencimiento** ("Vence mañana: Salsa de ají · 5 baldes · úsala primero") con **"Ya la usé"** y **"Se malogró"**.
- Tarjetas de **stock bajo** ("Stock bajo: Pollo · Quedan 8 kg · tu mínimo es 20 kg") con **"Agregar a compras"**.
- Panel "Cómo te avisamos": en la app (sí), hora del resumen diario (p. ej. 7:30 a. m.). WhatsApp automático **fuera de alcance** (ver abajo).
- Las alertas se generan de madrugada (00:05), al arrancar la aplicación y cada vez que se registra un movimiento. La hora que el restaurante configura es la del **resumen diario**, no la de generación: cuando llega el resumen, las alertas ya están al día.
- Una alerta de vencimiento se cierra sola cuando su lote se acaba, sin importar desde qué pantalla se registró el uso.

### 3b. Lista de compras — "Qué comprar para volver a tu mínimo"
- Insumos bajo el mínimo con checkbox: "Hay 8 kg · Mínimo 20 kg · **Comprar 12 kg**". Cantidad sugerida = mínimo − lo que hay.
- **"Marcar como comprado"**: registra la compra y actualiza el stock (pedir fecha de vencimiento si aplica, con las mismas opciones simples).
- **"Enviar lista por WhatsApp"**: abre un enlace `https://wa.me/?text=...` con la lista formateada. No usa la API de WhatsApp.

### 4. Semana — "Cuánto dinero se dejó de perder"
Ventana: **los últimos 7 días** contados hacia atrás desde hoy (rodante, no semana calendario). La sección se titula "Semana" y lleva debajo la etiqueta "Últimos 7 días".

- Tres contadores calculados con datos reales (nunca inventados):
  - **S/ dinero que se dejó de perder:** suma del valor de lo usado, dentro de la ventana, en movimientos que cumplen las dos condiciones: (a) el lote tenía una alerta de vencimiento **activa en ese momento**, y (b) se usó **antes o el mismo día** de su vencimiento. No importa desde dónde se registró el uso: vale igual tocar "Ya la usé" en Alertas o en Inicio que registrar "− Usé" desde Stock.
  - **Productos usados a tiempo:** cuántos lotes distintos entran en el cálculo anterior.
  - **Quiebres de stock evitados:** alertas de stock bajo que, dentro de la ventana, se resolvieron porque el insumo se repuso **sin haber llegado a 0**.
- También mostrar lo perdido para que el contraste sea honesto: **S/ perdido** (mermas "Se malogró" + valor de los lotes que vencieron sin usar, dentro de la ventana) y **productos perdidos** (esos mismos lotes). Cada pérdida se cuenta **una sola vez**: si un lote vence y después se marca "Se malogró", es la misma pérdida, no dos.
- Si no hay movimientos en la ventana, mostrar S/ 0 y la frase "Aún no hay movimientos en los últimos 7 días". Nunca un número inventado.
- Pregunta guía: "¿Lo que se evitó perder cubre lo que cuesta la herramienta?" (referencia de precio objetivo: < S/49 al mes).
- Esta sección y el historial general **solo los ve el dueño**, no el encargado.

## Ajustes por feedback de usuarios (E7) — obligatorios
1. **Editar lo registrado**, sobre todo la fecha de vencimiento y la cantidad de un lote, por si se equivocaron al tipear. (2 usuarios) Corregir la fecha también corrige los avisos: si el lote figuraba como vencido por un error de tipeo y la fecha nueva es futura, vuelve a contar como stock disponible.
2. **ID interno** para insumos y lotes, para no confundir entradas con el mismo nombre al buscar o registrar. Mostrar el ID de forma discreta (p. ej. `#0042`) donde ayude a distinguir. (1 usuario)
3. **Historial de modificaciones**: qué cambió, valor anterior y nuevo, qué cuenta lo hizo y cuándo. Visible por insumo/lote y en una vista general accesible al dueño. (1 usuario)
4. **Señalización / ayudas**: cada sección explica en una línea qué muestra y qué hacer ("Aquí ves lo que vence primero. Toca 'Ya la usé' cuando lo uses."). Leyenda de colores. Ayudas breves, descartables, sin tutoriales largos. (1 usuario + síntesis del equipo)

## Cuentas y roles
- Cada restaurante = una `Empresa`. Registro de restaurante + usuario dueño; el dueño puede crear usuarios encargados.
- Dueño: todo. Encargado: registrar compras/usos/mermas, ver alertas y lista de compras; no gestiona usuarios, **no ve la sección Semana ni el historial general** (sí ve el historial del insumo o lote que abre).
- El historial registra qué usuario hizo cada cambio.

## Fuera de alcance (por ahora)
- Envío automático por WhatsApp (requiere WhatsApp Business API / verificación de Meta).
- Ventas, recetas/escandallos, gastos operativos, facturación, multi-local.
- Directorio de proveedores (idea futura, sin validar).
- Correo: EasyMype tiene integración con Resend; mantenerla solo si es trivial (p. ej. resumen diario por correo) y como opcional.

## Datos de demo
Un restaurante de ejemplo con los insumos del prototipo y lotes que generen: 1 vence mañana, 2 en ≤7 días, 2 bajo el mínimo, el resto bien. Activable solo en perfil de desarrollo/demo, nunca en producción real.
