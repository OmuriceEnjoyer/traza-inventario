# Traza — especificación del producto

Fuente: prototipo propuesto (`docs/prototipo.pdf`) + feedback de 5 usuarios (E7, S10). Datos de ejemplo del prototipo: Salsa de ají, Mayonesa, Crema de ají, Pollo, Aceite, Papa.

> Actualizado el 26 de octubre de 2026 con las decisiones de `docs/decisiones.md`. Cambios respecto de la primera versión: la regla de estado de stock (§2) y, desde D22, la cuarta sección deja de ser "Semana" (métricas de lo que se evitó perder) y pasa a ser **"Compras"** (§4): información accionable para la próxima compra.

## Usuario
Dueños y encargados de compras de restaurantes pequeños que hoy llevan su inventario de memoria, en un cuaderno o en Excel. Poco tiempo, poca paciencia para software, muchos usan celular o tablet.

## Promesa
> Para dueños y encargados de compras de restaurantes pequeños que hoy llevan su inventario de memoria, en un cuaderno o en Excel, les avisamos qué insumos vencen en los próximos días y cuáles se están acabando, sin que tengan que aprender un programa nuevo, para que boten menos comida por vencimiento y no saquen platos de la carta por quedarse sin insumos.

## Tres reglas de diseño (de las entrevistas)
- **Cero aprendizaje:** una pantalla que se entiende sola (2 de 8 entrevistados señalaron la falta de conocimiento técnico como barrera).
- **Imita su apaño:** colores y fechas a la vista, como las fichas de vencimiento caseras que una entrevistada pega en sus productos.
- **Avisa antes:** la alerta llega antes de que venza (5 de 8 reportaron pérdidas por vencimiento).

## Conceptos
- **Insumo:** lo que el restaurante compra (Salsa de ají). Tiene ID interno, nombre, unidad, **mínimo** definido por el dueño, y costo unitario de referencia, **obligatorio al crear el insumo** (es lo que permite que las cifras en soles de la sección Compras nunca salgan en cero por falta de costo; el costo de cada compra concreta sigue siendo opcional). Las unidades son una lista cerrada de 16: kg, gramo, litro, mililitro, unidad, balde, bidón, saco, caja, paquete, docena, lata, botella, bolsa, jaba, atado.
- **Lote:** una compra concreta de un insumo: cantidad, fecha de vencimiento (opcional para no perecibles), fecha de registro, costo. El stock de un insumo = suma de sus lotes vigentes. Se consume primero lo que vence primero (FEFO).
- **Movimiento:** compra (+), uso (−), merma "se malogró" (−, cuenta como pérdida). Alimenta el historial y los cálculos de la sección Compras (consumo y pérdidas).

## Navegación: 4 secciones
Barra lateral (escritorio) / barra inferior (celular): **Inicio · Stock · Alertas · Compras**.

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
- El stock de un insumo **no incluye los lotes vencidos**: un lote deja de sumar al día siguiente de su vencimiento, aunque sigue visible en Alertas y cuenta como pérdida en "Lo que se botó" (§4).

### 2b. Agregar insumo / registrar compra — "en 3 toques"
Una sola pantalla, tres columnas:
1. **¿Qué compraste?** — elegir de la lista (los más usados primero) u "Otro…" para crear uno nuevo.
2. **¿Cuánto?** — botones grandes con cantidades frecuentes + "Otra cantidad".
3. **¿Cuándo vence?** — "En 1 semana", "En 1 mes", "En 3 meses", "Elegir fecha".
Resumen en una línea ("Salsa de ají · 5 baldes · vence en 1 mes") + **Guardar**.

### 3. Alertas — "Avisa de lo que vence y de lo que se acaba"
- Tarjetas de **vencimiento** ("Vence mañana: Salsa de ají · 5 baldes · úsala primero") con **"Ya la usé"** y **"Se malogró"**.
- Tarjetas de **stock bajo** ("Stock bajo: Pollo · Quedan 8 kg · tu mínimo es 20 kg") con **"Agregar a compras"**, que lleva a la sección Compras (la lista se arma sola con lo que está bajo el mínimo).
- Panel "Cómo te avisamos": en la app (sí), hora del resumen diario (p. ej. 7:30 a. m.). WhatsApp automático **fuera de alcance** (ver abajo).
- Las alertas se generan de madrugada (00:05), al arrancar la aplicación y cada vez que se registra un movimiento. La hora que el restaurante configura es la del **resumen diario**, no la de generación: cuando llega el resumen, las alertas ya están al día.
- Una alerta de vencimiento se cierra sola cuando su lote se acaba, sin importar desde qué pantalla se registró el uso.

### 4. Compras — "Para tu próxima compra"
La pantalla que el dueño o el encargado abre antes de ir al mercado o llamar al proveedor. **No muestra medallas** (lo que "se evitó perder" o los "quiebres evitados" son contrafactuales que el usuario no puede comprobar y que no le ayudan a decidir nada); muestra lo que pasó de verdad y qué hacer con eso. Cada bloque abre con una línea que dice para qué sirve (E7 #4). Orden en pantalla:

**4.1 Lista de compras — "Qué comprar para volver a tu mínimo"** (antes colgaba de Alertas)
- Insumos bajo el mínimo con checkbox: "Hay 8 kg · Mínimo 20 kg · **Comprar 12 kg**". Cantidad sugerida = mínimo − lo que hay.
- Junto a cada ítem, si hay datos de consumo: "te alcanza para 2 días" (ver 4.2).
- **"Marcar como comprado"**: registra la compra y actualiza el stock (pide fecha de vencimiento si aplica, con las mismas opciones simples).
- **"Enviar lista por WhatsApp"**: abre `https://wa.me/?text=...` con la lista formateada. No usa la API de WhatsApp.

**4.2 Cuánto te dura** — "Pollo: usas ~4 kg al día. Te alcanza para **2 días**."
- Consumo promedio diario de cada insumo, calculado con sus usos reales de las últimas 4 semanas (las mermas no cuentan como consumo).
- Se traduce en días: "Se acaba hoy", "Te alcanza para 1 día", "… para N días". Color: rojo ≤ 1 día, ámbar 2–3 días, verde ≥ 4 días. Ordenado de lo que se acaba antes a lo que más dura.
- Debajo, en pequeño: "Tu mínimo de 20 kg te cubre 5 días" con un enlace **"Ajustar mínimo"**. Así el mínimo deja de ser un número puesto a ojo.
- Si un insumo tiene menos de 7 días de historia o menos de 2 usos: "Aún estamos aprendiendo cuánto usas". Nunca un número inventado.

**4.3 Qué estás comprando de más** — "Crema de ají: se botaron 2 de los últimos 5 baldes. Lo que usas alcanza para ~3 baldes antes de que venzan: **prueba comprando 3**."
- Aparece un insumo cuando, en los últimos 30 días, al menos un lote suyo se venció o se malogró y lo perdido es ≥ 20 % de lo comprado en esos lotes.
- La sugerencia de cantidad sale de cruzar su consumo diario (4.2) con cuánto suelen durar sus lotes antes de vencer. Solo se sugiere una cantidad si es menor a lo que suele comprar; si no hay datos de consumo, solo se informa lo perdido ("úsala primero o compra menos").
- Si no hay nada que mostrar: "Nada que ajustar: en los últimos 30 días no se botó nada por comprar de más."

**4.4 Lo que se botó** — "Últimos 7 días: **S/ 45** — 2 baldes de crema de ají, 1 atado de culantro. (La semana anterior: S/ 80.)"
- Pérdidas reales: lotes que vencieron sin usarse + mermas ("Se malogró"), en los últimos 7 días rodantes, con la comparación contra los 7 días anteriores.
- Cada pérdida se cuenta **una sola vez**: si un lote vence y después se marca "Se malogró", es la misma pérdida.
- Si no hubo pérdidas: "No se botó nada en los últimos 7 días". Nunca un número inventado.
- El monto en soles solo lo ve el dueño; el encargado ve qué se botó, sin montos.

**4.5 Cuánto gastaste en compras** *(opcional, solo si sobra tiempo)* — total en soles de las compras de los últimos 7 días y los 3 insumos que más pesan. Solo dueño.

**Por qué ya no hay "dinero que se dejó de perder".** Al dueño no le sirve que la app se ponga medallas: da por hecho que si usa el servicio va a evitar esos problemas. La prueba de valor para el pitch y para el precio se obtiene **fuera de la app**, en los pilotos: cuánto botaba el restaurante antes (dato de las entrevistas) frente a lo que muestra 4.4 después de un mes de uso.

## Ajustes por feedback de usuarios (E7) — obligatorios
1. **Editar lo registrado**, sobre todo la fecha de vencimiento y la cantidad de un lote, por si se equivocaron al tipear. (2 usuarios) Corregir la fecha también corrige los avisos: si el lote figuraba como vencido por un error de tipeo y la fecha nueva es futura, vuelve a contar como stock disponible.
2. **ID interno** para insumos y lotes, para no confundir entradas con el mismo nombre al buscar o registrar. Mostrar el ID de forma discreta (p. ej. `#0042`) donde ayude a distinguir. (1 usuario)
3. **Historial de modificaciones**: qué cambió, valor anterior y nuevo, qué cuenta lo hizo y cuándo. Visible por insumo/lote y en una vista general accesible al dueño. (1 usuario)
4. **Señalización / ayudas**: cada sección explica en una línea qué muestra y qué hacer ("Aquí ves lo que vence primero. Toca 'Ya la usé' cuando lo uses."). Leyenda de colores. Ayudas breves, descartables, sin tutoriales largos. (1 usuario + síntesis del equipo)

## Cuentas y roles
- Cada restaurante = una `Empresa`. Registro de restaurante + usuario dueño; el dueño puede crear usuarios encargados.
- Dueño: todo. Encargado: registrar compras/usos/mermas, ver alertas y la sección Compras **sin montos en soles** (ve qué se botó, pero no cuánto costó, ni el gasto en compras); no gestiona usuarios ni ve el historial general (sí ve el historial del insumo o lote que abre).
- El historial registra qué usuario hizo cada cambio.

## Fuera de alcance (por ahora)
- Envío automático por WhatsApp (requiere WhatsApp Business API / verificación de Meta).
- Ventas, recetas/escandallos, gastos operativos, facturación, multi-local.
- Directorio de proveedores (idea futura, sin validar).
- Correo: EasyMype tiene integración con Resend; mantenerla solo si es trivial (p. ej. resumen diario por correo) y como opcional.

## Datos de demo
Un restaurante de ejemplo con los insumos del prototipo y lotes que generen: 1 vence mañana, 2 en ≤7 días, 2 bajo el mínimo, el resto bien. Además, **unas 4 semanas de historia de usos** para que "Cuánto te dura" tenga datos, al menos un insumo (p. ej. crema de ají) con lotes vencidos o malogrados repetidos para que aparezca en "Qué estás comprando de más", y pérdidas tanto en los últimos 7 días como en los 7 anteriores. Todo **relativo a la fecha de ejecución**, nunca con fechas fijas. Activable solo en perfil de desarrollo/demo, nunca en producción real.
