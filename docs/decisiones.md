# Traza — registro de decisiones

Decisiones de producto y técnicas que no estaban cerradas en `docs/producto.md` y que afectan al código. Una línea por decisión, con su motivo. Se citan desde `docs/PLAN.md` como D1, D2, …

Cuando aparezca algo nuevo que `docs/producto.md` no responda: preguntar antes de inventarlo (regla de `CLAUDE.md`) y anotar la respuesta aquí como D31 en adelante, con su fecha.

---

## 26 de octubre de 2026 — las 12 preguntas abiertas del plan inicial

Decidió: Rafael. Contexto: redacción de `docs/PLAN.md` a partir de `producto.md`, `prototipo.pdf` y `feedback-E7.pdf`.

| # | Decisión | Motivo |
|---|---|---|
| **D1** | **Estado de stock por ratio:** `<50 %` del mínimo = **Stock bajo** (rojo), `50–99 %` = **Queda poco** (ámbar), `≥100 %` = **Bien** (verde). "Estar bajo el mínimo" (`hay < mínimo`) es un **concepto aparte** que manda en alertas, lista de compras y el contador de Inicio (que D13 rebautizó "Por comprar"). | La regla literal de `producto.md` ("rojo = por debajo del mínimo, ámbar ≤150 %") contradecía el prototipo: el Aceite (2 de mínimo 3) aparece ámbar y la Mayonesa (3 de mínimo 2) verde. El ratio reproduce las 5 filas del prototipo; separar "bajo el mínimo" explica que el contador diga 2 y la lista de compras tenga esos mismos 2 insumos. `producto.md` fue corregido. |
| **D2** | **El stock no incluye lotes vencidos.** Un lote deja de sumar al stock el día siguiente a su vencimiento; sigue visible en Alertas y cuenta como pérdida en Semana hasta que se resuelva. | Si lo vencido siguiera sumando, el restaurante creería tener pollo que en realidad hay que botar — justo el error que Traza promete evitar. |
| **D3** | **[Reemplazada por D22 — ya no existe esta métrica]** **Dinero "dejado de perder": cuenta todo lote usado antes de vencer que tuviera una alerta de vencimiento activa en ese instante**, sin importar si el uso se registró desde la alerta, desde Inicio o desde Stock. No depende de `movimiento.alertaOrigen`, sino de la vida de la alerta (`createdAt` ≤ fecha del movimiento ≤ `fechaResolucion`). | La lectura estricta (solo lo que nace de tocar el botón de la alerta) daba números artificialmente bajos para un dueño que trabaja desde Stock. Lo que la métrica mide es "lotes avisados como por vencer que se usaron a tiempo", y eso es cierto igual desde qué pantalla se registre. |
| **D4** | **[Sigue vigente, ahora para "Lo que se botó" (D25)]** **Ventana de Semana: 7 días rodantes** (`[hoy − 6 días, ahora]`, `America/Lima`), etiquetada en la UI como **"Últimos 7 días"**. | Rodante garantiza que siempre haya datos, incluido el día de la feria. La etiqueta evita que se confunda con una semana calendario. |
| **D5** | **Los 3 contadores de Inicio cuentan insumos**, no lotes. | Coincide con el "14" del prototipo y es lo que el dueño tiene en la cabeza ("me faltan 2 cosas"), no un recuento de compras. |
| **D6** | **Unidades (lista cerrada, 16):** `KG, GRAMO, LITRO, MILILITRO, UNIDAD, BALDE, BIDON, SACO, CAJA, PAQUETE, DOCENA, LATA, BOTELLA, BOLSA, JABA, ATADO`. | Enum y no texto libre para que "Kg" y "kilo" no sean unidades distintas y para poder pluralizar bien. Las 6 últimas se agregaron por ser del rubro gastronómico peruano. |
| **D7** | **[Modificada por D27]** **El encargado no ve Semana ni el historial general.** Sí ve el historial del insumo o lote que abre. Su barra de navegación tiene 3 destinos, no 4; `/semana` y `/historial` le responden 403. | El dinero y la auditoría general son del dueño. El historial puntual sí le sirve: necesita comprobar que corrigió bien una fecha. |
| **D8** | **Importador de CSV/Excel fuera de alcance**, pero es el **primer candidato a rescatar si sobra tiempo en F5**. | No está en `producto.md` ni en el prototipo, y la regla 5 manda "más simple". Pero varios entrevistados ya llevan su inventario en Excel y EasyMype trae el importador hecho, así que es el mejor uso del tiempo sobrante. |
| **D9** | **Resumen diario por correo fuera de F3**; se decide en F5 según el tiempo. Solo aviso en la app mientras tanto. | `producto.md` ya lo marcaba como opcional ("solo si es trivial"). Requiere cuenta propia de Resend y dominio verificado, que no es trivial. |
| **D10** | **Inicio muestra 10 lotes** en "Vence primero", con un "ver todos". | Suficiente para el vistazo que promete la pantalla, sin volverla una lista infinita. |
| **D11** | **Frontend en Vercel.** | EasyMype ya trae un `vercel.json` que funciona; es el camino con menos fricción. Backend y base de datos fuera de AWS. *(Dónde acabaron: Render y Neon, ver D37.)* |
| **D12** | **Borrado de insumos: baja lógica** (`activo = false`), bloqueada con `409` si el insumo tiene lotes vigentes. | Un borrado real rompería el historial de cambios (E7 #3) y las métricas de Semana, que referencian insumos pasados. |

### Decisión asociada, sin número: secretos

El `application.properties` de Traza **se escribe desde cero en F1**, no se copia el de EasyMype. Ni la clave de Resend (`re_...`) ni el JWT secret por defecto (`404E6352...`) llegan a `backend/`. `APP_JWT_SECRET` va **sin valor por defecto** (si falta la variable, la app no arranca: un secreto por defecto en producción es un secreto público) y `RESEND_API_KEY` por defecto vacío. Rafael revoca la clave de Resend expuesta por su cuenta.

---

## 26 de octubre de 2026 — revisión del plan

Decidió: Rafael, tras revisar `docs/PLAN.md` con otra persona. Son ajustes de robustez: ninguno cambia el alcance, varios evitan que una cifra salga mal en silencio.

| # | Decisión | Motivo |
|---|---|---|
| **D13** | El contador de Inicio se llama **"Por comprar"**, no "Stock bajo". El cálculo no cambia (`stock < mínimo`); en la API el campo es `porComprar`. | Con el nombre anterior había tres etiquetas parecidas en pantalla — el estado rojo "Stock bajo" de la tabla, el ámbar "Queda poco" y el contador — y la de Inicio no coincide con el estado rojo (D1). "Por comprar" dice lo que el dueño tiene que hacer y enlaza con la lista de compras. |
| **D14** | **[La marca de tiempo única sigue vigente; la condición (b) de la métrica de dinero quedó sin uso por D22]** Al resolver una alerta y registrar su movimiento se usa **la misma marca de tiempo** para ambos, capturada una vez. La condición (b) de la métrica de dinero es `movimiento.fecha.toLocalDate() <= lote.fechaVencimiento`. | Dos `now()` seguidos pueden dejar `fechaResolucion` unos milisegundos después del movimiento y tumbar la condición "la alerta estaba activa" sin que nadie lo note. Y comparar día contra día hace que usar algo el mismo día que vence cuente como a tiempo, que es lo que entiende un cocinero. |
| **D15** | Si un lote con alerta `VENCE_PRONTO` activa llega a `cantidadRestante = 0` **por cualquier vía** (FEFO, `uso-lote` desde Stock, `AJUSTE_SALIDA`), su alerta se cierra como `RESUELTA_USADA` **en la misma transacción**. | Si no, quedan alertas apuntando a lotes que ya no existen: el panel de Alertas y las métricas dirían cosas distintas sobre el mismo hecho. |
| **D16** | `costoUnitarioReferencia` es **obligatorio y > 0** al crear un insumo. `costoTotal` del lote sigue siendo opcional. | Es la red de seguridad del dinero: sin él, un lote sin `costoTotal` valoriza en 0 y "S/ dejado de perder" sale 0 sin explicación visible. Pedir un costo aproximado al crear el insumo cuesta un campo; que la cifra de la feria salga en cero cuesta mucho más. |
| **D17** | "S/ perdido" **sin doble conteo**: el valor de un lote vencido se cuenta una sola vez, al vencer; una merma posterior sobre un lote ya `VENCIDO` no vuelve a sumar. Los productos perdidos cuentan cada lote una vez aunque pase por los dos estados. | Lo natural es que el usuario marque "Se malogró" sobre algo que ya venció — es la misma pérdida contada dos veces, y exagerar las pérdidas propias le quita credibilidad a toda la sección. |
| **D18** | Generación de alertas: job a las **00:05 `America/Lima`** + **al arrancar la aplicación** + al registrar movimientos. La hora configurable (7:30 a. m.) es solo la del **resumen**, no la de generación. | A las 00:05 las etiquetas ya dicen "Vence hoy" al abrir la app en la mañana. El disparo al arrancar cubre que la instancia esté dormida o se reinicie a esa hora (en Render pasa a diario, D37). Separar generación de resumen evita que cambiar la hora del aviso retrase las alertas. |
| **D19** | `TipoMovimiento` usa **`AJUSTE_ENTRADA`** y **`AJUSTE_SALIDA`** en vez de un único `AJUSTE`. | `cantidad` siempre es positiva y el signo lo da el tipo; con un solo `AJUSTE` el signo quedaba implícito y cada consulta tendría que interpretarlo. Dos tipos hacen que los filtros ("qué salió esta semana") se escriban sin casos especiales. |
| **D20** | Se elimina `POST /alertas/{id}/a-compras`. El botón "Agregar a compras" **solo navega** a la lista de compras (desde D22, `/compras`). | La lista de compras se deriva de `stock < mínimo`; no hay nada que marcar. El endpoint habría creado un segundo estado que mantener sincronizado con el primero, sin aportar nada al usuario. |
| **D21** | Editar `lote.fechaVencimiento` **reevalúa sus alertas** en la misma transacción: sale de la ventana → `DESCARTADA`; entra → se crea; estaba `VENCIDO` por error y la nueva fecha es futura → vuelve a `VIGENTE` y su cantidad regresa al stock. | E7 #1 pedía poder corregir la fecha "por si se equivocaron al tipear". Sin reevaluar, la corrección arregla el dato pero deja la alerta vieja en pantalla y, en el peor caso, el stock enterrado para siempre en un lote marcado vencido por un error de dedo. |

---

## 26 de octubre de 2026 — de "Semana" a "Compras"

Decidió: Rafael. Motivo general: la sección Semana del prototipo era "darse una medalla a uno mismo". El dinero "dejado de perder" y los "quiebres evitados" son contrafactuales: el dueño no puede comprobarlos y no le ayudan a decidir nada; da por hecho que el servicio evita esos problemas. La cuarta sección pasa a responder "¿qué hago en mi próxima compra?".

| # | Decisión | Motivo |
|---|---|---|
| **D22** | La sección **Semana se reemplaza por "Compras"** ("Para tu próxima compra"), ruta `/compras`, cuarto destino de la barra. Se eliminan las métricas *dinero que se dejó de perder*, *productos usados a tiempo*, *quiebres de stock evitados* y la pregunta guía. La lista de compras se muda de Alertas a esta sección. | Información accionable en vez de autoelogio. Agrupar lista de compras + consumo + pérdidas da una sección coherente para el momento de comprar, y el botón "Agregar a compras" de Alertas lleva a un lugar natural. Además elimina la consulta más delicada del plan (D3). La prueba de valor para el pitch se mide en los pilotos, fuera de la app. |
| **D23** | **Cuánto te dura.** `consumoDiario = Σ USO de los últimos 28 días / díasObservados`, con `díasObservados = min(28, días desde el primer movimiento del insumo)`. No cuentan `MERMA` ni ajustes. Requiere `díasObservados ≥ 7` y ≥ 2 usos; si no, "Aún estamos aprendiendo cuánto usas". `díasCobertura = ⌊stock / consumoDiario⌋`; rojo ≤ 1, ámbar 2–3, verde ≥ 4. También `minimoCubreDias = minimo / consumoDiario`, con enlace "Ajustar mínimo". | Convierte "8 kg" en "me quedo sin pollo el jueves", que es lo que el dueño necesita. Y ayuda a fijar el mínimo con datos en vez de a ojo. El umbral de 7 días evita promedios absurdos con un solo uso. |
| **D24** | **Qué estás comprando de más.** Ventana 30 días. Un insumo aparece si ≥ 1 lote suyo se venció o se malogró en la ventana y `cantidadPerdida / cantidadComprada` de sus lotes cerrados en la ventana es ≥ 20 %. Sugerencia: `compraSugerida = ⌊consumoDiario × vidaUtilPromedio⌋`, donde `vidaUtilPromedio` = promedio de `fechaVencimiento − fechaRegistro` de sus lotes; solo se muestra si es menor que su compra típica (promedio de `cantidadInicial`). Sin datos de consumo, solo se informa lo perdido. | Es la idea de más valor: convierte la merma en una decisión de compra concreta, algo que un cuaderno no hace. Los umbrales (30 días, 20 %) son ajustables si en los pilotos resultan ruidosos. |
| **D25** | **Lo que se botó.** Últimos 7 días rodantes (D4): S/ y lista de lo perdido (lotes vencidos sin usar + mermas), sin doble conteo (D17), con comparación contra los 7 días anteriores. | Es un número real, no contrafactual, que el dueño reconoce. Si baja con el tiempo, la prueba de que Traza funciona la saca él mismo. |
| **D26** | **Cuánto gastaste en compras** (Σ valor de `COMPRA` de los últimos 7 días + top 3 insumos): **opcional**, solo si sobra tiempo en F5. | Útil para el flujo de caja de un negocio pequeño y los datos ya existen, pero no es parte de la promesa. |
| **D27** | **Roles (modifica D7):** el encargado **sí ve la sección Compras** (lista, cuánto te dura, qué compras de más, qué se botó) pero **sin montos en soles** (ni pérdidas en S/ ni gasto). La barra tiene 4 destinos para ambos roles. El historial general sigue siendo solo del dueño. | El encargado de compras es justamente quien más usa esta sección; el dinero sigue siendo del dueño. |

Siguen vigentes y ahora sirven a otras cosas: **D15** (consistencia del panel de Alertas), **D16** (sin costo, "Lo que se botó" y el gasto saldrían en S/ 0), **D17** (sin doble conteo en D25).

---

## 26 de octubre de 2026 — F1 (trasplante)

Propuestas por Claude al implementar la F1 y **confirmadas por Rafael el 26 de octubre de 2026**. Son dos huecos técnicos que el plan no respondía. Ninguna toca el producto.

| # | Decisión | Motivo |
|---|---|---|
| **D28** | **Los secretos locales se leen de `backend/.env`** mediante `spring.config.import=optional:file:./.env[.properties]` en `application.properties`. En producción las mismas claves llegan como variables de entorno y el import no hace nada. | El plan y `CLAUDE.md` mandan que los secretos vivan en `.env`, pero Spring Boot no lee `.env` por su cuenta: sin esto habría que exportar `APP_JWT_SECRET` a mano en cada terminal, y lo previsible es que acabe hardcodeado "un rato" en `application.properties`. El import es `optional:`, así que no estorba en Railway. |
| **D29** | **Una petición sin token (o con uno vencido) responde `401`, no `403`.** `SecurityConfig` monta un `HttpStatusEntryPoint(UNAUTHORIZED)`; el `403` queda para el caso real de rol insuficiente. | EasyMype devolvía `403` en los dos casos, pero el interceptor de `apiClient` solo devuelve al usuario a `/login` con un `401`: con el token vencido se quedaba viendo errores sin saber por qué. Además es lo que pide el "Cómo probarlo" de la F1 (200 / 401) y lo que necesitará la prueba de roles de la F3. |

---

## 26 de octubre de 2026 — F2 (modelo de datos)

Decidió: Rafael, sobre una propuesta de Claude al implementar la F2. Cierra la única pregunta que el plan dejaba abierta para esta fase.

| # | Decisión | Motivo |
|---|---|---|
| **D30** | **Cómo se congela el valor de un lote al vencer.** Dos registros para dos pérdidas que nunca se solapan: lo que alguien **bota a mano** ("Se malogró", total o parcial) vive en un `Movimiento` de tipo `MERMA` con su `valorizado`; lo que **sobra al vencer** se congela en el lote, en `cantidadPerdida` y `valorPerdido`, junto con `fechaCierre`. Una merma sobre un lote **ya vencido** no crea movimiento: solo cierra la alerta como `RESUELTA_MERMA`. Así, **"Lo que se botó" = Σ `valorizado` de las `MERMA` de la ventana + Σ `valorPerdido` de los lotes que pasaron a `VENCIDO` en la ventana**, y la `cantidadPerdida` de un insumo en D24 = restos vencidos + cantidades mermadas de sus lotes cerrados. | Las dos opciones que barajaba el plan fallaban por un lado. Meter el vencimiento como un `Movimiento MERMA` haría que `MERMA` signifique dos cosas —lo que alguien botó y lo que se pasó de fecha—, ensuciaría el historial y los filtros de "qué salió esta semana" con movimientos que nadie registró. Y congelar *toda* la pérdida en el lote se comía las mermas parciales: un balde del que se bota 1 y se usan 4 cerraría como agotado, con pérdida 0, borrando una pérdida real. Separándolas, **D17 queda garantizado por construcción y no por una regla aparte**: una merma baja la cantidad restante, así que al vencer solo queda por perder lo que no se mermó, y la merma posterior a un vencimiento no existe. No hay nada que deduplicar. Además encaja con D21: reabrir un lote vencido por un error de tipeo solo tiene que limpiar los tres campos del lote, sin inventar contra-movimientos. |

Consecuencia en la UI: la lista de "qué se botó" enseña **eventos de pérdida**, no lotes. Un lote mermado a medias el lunes y vencido el jueves aparece **dos veces**, porque son dos pérdidas distintas y reales; lo que ya no puede pasar es que la *misma* pérdida salga dos veces. En la API, "sin pérdidas" es `total = 0`, no `null` ni un mensaje: el texto lo pone la pantalla.

---

## 28 de octubre de 2026 — F4b (registro, Alertas y Compras)

Decidió: Rafael, sobre dos propuestas de Claude al planificar la F4b. Las dos
salen de huecos que el prototipo no cubría.

| # | Decisión | Motivo |
|---|---|---|
| **D31** | **"Otro…" es solo del dueño.** Al encargado no se le muestra el botón de crear un insumo sobre la marcha; en su lugar va "¿Falta un insumo? Pídeselo al dueño". | `POST /insumos` es `hasRole('DUENO')`, y D16 obliga a fijar unidad, mínimo y costo de referencia, que son decisiones del dueño. Enseñar un botón que acaba en 403 es peor que no enseñarlo. |
| **D32** | **Cantidades por defecto y "No vence".** Si un insumo no tiene compras ni usos todavía, los botones de cantidad son **1, 2 y 5**. Las cantidades de uso son las de los movimientos de `USO`, no las de compra. Y el paso 3 ofrece una quinta opción, **"No vence"**, además de las cuatro del prototipo. | Una columna vacía deja el teclado como único camino, que es justo lo que la pantalla de 3 toques quiere evitar. Se compra de cinco en cinco y se usa de uno en uno: ofrecer las de compra en "− Usé" obligaría a teclear siempre. Y un saco de papa no tiene fecha: inventarle una ensucia las alertas. |

Consecuencia en la API: `InsumoFrecuenteDTO` manda `{valor, etiqueta}` y suma
`cantidadesUsoFrecuentes`; `ItemCompraDTO` suma `usaVencimiento`, que dice si
el insumo ha tenido alguna vez un lote con fecha, para preseleccionar
"No vence" al marcar una compra.

---

## 28 de octubre de 2026 — F5 (demo, deshacer y cuenta)

Decidió: Rafael, sobre propuestas de Claude al planificar la F5.

| # | Decisión | Motivo |
|---|---|---|
| **D33** | **En la feria la aplicación corre con los perfiles `prod,demo`.** Eso deja expuestos los dos endpoints de `/dev`: `POST /dev/proceso-diario` (dueño o encargado) y `POST /dev/demo/reiniciar` (dueño **y** de la empresa de demo; cualquier otro recibe 404). El resto de `/dev` no existe. | La feria necesita el restaurante de ejemplo y poder reiniciarlo entre demostraciones: sin `demo` no hay datos que enseñar, y sin el reinicio una demostración estropea la siguiente. Exponer los dos se acepta a sabiendas: el proceso diario es idempotente y solo recalcula alertas de la empresa de quien llama, y el reinicio comprueba además la empresa, así que un visitante que se registre en la misma instancia no puede tocar la demo. Si en algún momento Traza se despliega para un restaurante de verdad, ese despliegue va **solo con `prod`** y los dos endpoints dejan de existir. |
| **D34** | **"Deshacer" compensa, no borra.** Deshacer un uso o una merma crea un `AJUSTE_ENTRADA` que devuelve la cantidad, marca el movimiento original como `revertido` y lo deja en su sitio; "Lo que se botó" (D25) y "Cuánto te dura" (D23) dejan de contarlo. La ventana del botón es de 8 s y la del servidor, de 10 minutos. | Borrar el movimiento haría imposible distinguir "me equivoqué y lo deshice" de "nunca pasó", que es justo lo que E7 #3 quiere poder contar; y dejarlo contando sería mentir en la única cifra que esa sección promete que es real. La ventana del servidor es mayor que la del botón porque el botón es una comodidad de la pantalla: el límite de verdad lo pone el backend, y pasado ese plazo la corrección se hace desde el detalle del insumo (E7 #1). |

---

## 29 de octubre de 2026 — F6 (despliegue)

Decidió: Rafael, sobre propuestas de Claude al planificar la F6.

| # | Decisión | Motivo |
|---|---|---|
| **D35** | **El perfil `prod` se queda en `ddl-auto=update`**, no pasa a `validate`. Si el modelo cambia, la base se recrea antes de la feria. | `validate` obliga a versionar el esquema a mano (Flyway o SQL escrito), y eso es trabajo de mantenimiento que una demo de feria con una sola base no devuelve. El riesgo real de `update` —dejar la base en un estado raro tras un cambio de modelo— se cubre recreándola, que con el cargador de demo cuesta 20 segundos. En un despliegue para un restaurante de verdad esta decisión se revisa: ahí los datos no se pueden recrear. Cierra el único punto técnico que quedaba abierto desde el plan inicial. |
| **D36** | **`/actuator/health` es público y no da detalles**; el resto de Actuator no existe. Y el healthcheck **no mira la base de datos**. | Render llama al healthcheck sin token: si estuviera protegido, el servicio se reiniciaría en bucle creyéndose caído. A cambio responde `{"status":"UP"}` pelado, sin versión, sin disco y sin estado de la base, que es lo que un endpoint público puede decir sin contar de más. Y no mira la base a propósito: Neon se suspende a los 5 minutos (D37), así que el primer sondeo tras la suspensión daría DOWN y Render reiniciaría el servicio justo cuando lo único que hacía falta era esperar unos segundos. |
| **D37** | **El despliegue es Render (backend) + Neon (base) + Vercel (frontend)**, los tres en plan gratuito. **No Railway** y **no el PostgreSQL de Render**. Render se duerme a los 15 minutos y Neon se suspende a los 5; se asume, y si hace falta se paga el Hobby de Render ($7) solo el mes de la feria. | El trial de Railway expiró y su plan gratuito (US$1 de crédito al mes) no alcanza para tener el servicio en pie. El PostgreSQL de Render queda descartado por una razón distinta y más grave: **caduca a los 30 días y se borra**, y la feria no puede depender de un servicio con fecha de muerte. Neon es gratuito, permanente y con 1 GB. El precio de todo esto es que el primer visitante del día espera ~1 min 30 s mientras despiertan los dos; a cambio, el proyecto no cuesta nada mientras se desarrolla. Las consecuencias técnicas están tomadas: el cargador de demo es idempotente (si no, cada despertar regeneraría los datos), Hikari está configurado para una base que se suspende, y el disparo de alertas al arrancar (D18) cubre las 00:05 que el servicio se pierda durmiendo. |

---

## 29 de octubre de 2026 — lo que salió de usar la app

Decidió: Rafael, probando Traza como la usaría un restaurante y reportando lo
que chirriaba. Ninguna cambia el alcance; todas vienen de que algo no se
entendía o avisaba tarde.

| # | Decisión | Motivo |
|---|---|---|
| **D38** | **Las cantidades que se ofrecen cuando un insumo no tiene historia dependen de la unidad**, y la tabla vive en el enum `Unidad`: gramos y mililitros van 50 / 100 / 250, las unidades sueltas 6 / 12 / 24, y el resto se queda en el 1 / 2 / 5 de D32. La pantalla las recibe con la lista de unidades, no las inventa. | «Nadie compra 1 gramo de culantro.» Con el relleno fijo, la columna de cantidades era inútil justo en los insumos que más se compran a ojo, y el único camino quedaba ser teclear, que es lo que D32 quería evitar. Van en el enum y no en el servicio porque son conocimiento de la unidad, y así la pantalla de «Otro…» puede ofrecerlas sin que haya dos tablas (D6). |
| **D39** | **Un insumo nuevo se crea junto con la compra, en una sola transacción.** El formulario de «Otro…» no llama a `POST /insumos`: devuelve un borrador, y `POST /lotes` acepta `insumoNuevo`. Cancelar a medias no deja nada, y la pantalla avisa antes de soltar lo tecleado. | Crear el insumo en el acto dejaba basura en cuanto alguien se arrepentía: una «zanahoria» sin stock, sin compras y sin historia, que además salía como sugerencia la próxima vez. Dos llamadas no se pueden deshacer a mano sin inventar una compensación; una transacción sí, y el backend ya la tenía a mano. Crear el insumo sigue siendo del dueño (D31) también por este camino. |
| **D40** | **El aviso de stock bajo sale en el momento, no solo a las 00:05.** Crear un insumo, editar su mínimo y cualquier ajuste —incluido «Deshacer»— publican el mismo evento que un uso, y es ese evento el que crea o resuelve la alerta. | La promesa de Traza es avisar antes, y un aviso que llega de madrugada de algo que se acabó a media tarde no avisa de nada: el dueño ya se enteró solo. Faltaban tres caminos por donde el stock se movía sin que nadie mirase el mínimo. El más visible: deshacer un uso devolvía la cantidad pero dejaba la alerta diciendo «quedan 0» con el lote lleno. Se descartó el margen de 30 segundos antes de avisar: retrasa lo que de verdad se acabó para arreglar un caso que el propio evento ya resuelve. |
| **D41** | **Cero no es «queda poco»: es «agotado».** En Stock la etiqueta dice **Agotado** cuando no queda nada, y el contador «Por comprar» de Inicio se pinta **rojo** —con la palabra al lado, «· 2 agotados»— en cuanto hay un insumo en cero. El estado interno no cambia; cambia la palabra y el color. | Ámbar significa «queda poco». Con todo en cero, Inicio enseñaba un número ámbar y tranquilo mientras la cocina no tenía nada, que es exactamente el momento en el que la app tiene que gritar. Y en una cocina «queda poco» y «no queda nada» son dos situaciones distintas: la segunda no admite esperar a mañana. |
| **D42** | **Dar de baja un insumo cierra sus avisos pendientes** (como `DESCARTADA`, no como resueltos: nadie los resolvió). | Un aviso de «compra zanahoria» para algo que decidiste dejar de vender no es una tarea pendiente, es ruido, y encima su botón «Agregar a compras» metería en la lista algo que ya no se usa. Dejarlo obligaría a marcarlo a mano una por una, y la lista de avisos solo sirve si todo lo que hay en ella es de verdad algo que hacer. |
| **D43** | **El eslogan es «Que no se te venza ni te falte»**, en lugar de «Lo que vence y lo que se acaba». Va bajo el logo, en el título de la pestaña y en el README. | El anterior describía lo que la app mira, no lo que el dueño gana: una lista de dos cosas malas, sin verbo. El nuevo dice las dos mitades de la promesa —botar menos y no quedarse sin insumos— en beneficio y en una línea, y ese «se te» es como se habla aquí. En Alertas, donde la frase vieja servía de descripción de la pantalla y no de eslogan, se reemplazó por una descripción explícita. |

---

## Pendientes de decidir

Ninguna. El `ddl-auto` del perfil `prod`, que era la última abierta, se cerró
en D35.
