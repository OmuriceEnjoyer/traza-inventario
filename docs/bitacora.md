# Bitácora de trabajo

Lo que no está en `CLAUDE.md` (reglas del proyecto), `docs/PLAN.md` (qué hacer),
`docs/decisiones.md` (qué se decidió) ni `CLAUDE.local.md` (entorno de la
máquina): **cómo trabajamos Rafael y Claude**, y las trampas que ya costaron
tiempo una vez.

Si retomas el proyecto con el contexto perdido, lee esto después de `CLAUDE.md`
y antes de tocar nada.

---

## 1. Dónde estamos (28 de octubre de 2026, tarde)

| Fase | Estado |
|---|---|
| F1 Trasplante | cerrada |
| F2 Modelo de datos | cerrada |
| F3 API REST | cerrada |
| F4a Inicio y Stock | cerrada |
| F4b 3 toques, Alertas, Compras | cerrada |
| **F5 Ajustes E7, demo y cuenta** | **cerrada** |
| F6 Despliegue, F7 Feria | pendientes |

Cifras que conviene no perder: **38 endpoints**, 36 con `@PreAuthorize` y los
2 de login/registro públicos a propósito; **154 pruebas** en verde, 18 de
integración con Testcontainers incluidas. Decisiones cerradas: **D1–D34**.

La demo ya no son 6 insumos escritos a mano: son **19 insumos de una pollería
con cuatro semanas de historia**, generados el día que se ejecuta y repetibles
(semilla fija). Se reinicia con `POST /dev/demo/reiniciar` y tarda unos 20 s.
Usuarios: `demo` (dueño) y `encargado`, los dos del cargador.

Queda la F6 (despliegue) y la F7 (feria). De lo que estaba en el alcance solo
faltan, a propósito, D8 (importador CSV) y D26 (gasto en compras).

Inicio ahora dice algo parecido al prototipo: **9 vencen esta semana, 6 por
comprar, 8 todo bien**. Si sale "Todo bien: 1", la demo es la vieja: hay que
reiniciarla.

---

## 2. Cómo trabajamos

### El ciclo de cada fase

1. Rafael manda un prompt largo con la fase, los requisitos numerados y
   **"entra en modo plan"**.
2. Claude lee los documentos, explora, y presenta un plan que **responde punto
   por punto** a lo que el prompt pidió ver.
3. Rafael aprueba **con ajustes numerados**. Casi siempre los hay, y casi siempre
   son correcciones de fondo, no de forma (ver §3).
4. Claude implementa **un commit por bloque lógico**, verificando entre bloques.
5. Al terminar: verificar los criterios de "Terminado cuando", marcar el
   checklist en `PLAN.md`, y dar **resumen + cómo probarlo yo**.
6. El prompt siempre acaba con **"no empieces la F_"**. Respetarlo.

### Reglas fijas

- **Nunca `git push`.** Todo se queda en `main` local.
- **Un commit por bloque lógico**, no uno por fase ni uno por archivo.
- Si una decisión de producto no está en `producto.md`, **preguntar** y anotarla
  en `decisiones.md` con el siguiente número libre.
- `Material de Referencia/` es **solo lectura**. Nunca modificar, mover ni borrar.

### Lo que la F5 anadio al ciclo

- La demo se reinicia con `POST /dev/demo/reiniciar` (dueño de la empresa de
  demo). Tarda unos 20 s. Después hay que **volver a entrar**: los usuarios se
  recrean y el token anterior ya no apunta a nadie.
- `scripts/capturar.mjs` toma las capturas; con la demo recién reiniciada los
  **ids de insumo cambian**, así que las rutas `stock/<id>` de una captura
  anterior ya no sirven.

### El reporte para la otra IA

Rafael trabaja también con otro modelo que le ayudó con el plan. Al cerrar cada
fase suele pedir **"el reporte para la otra IA"**: un bloque markdown listo para
copiar y pegar, que cuenta **qué se implementó y cómo**, no qué es el producto
(eso ya lo sabe). Incluye siempre:

- los commits con su hash,
- las decisiones nuevas y por qué,
- **los bugs encontrados y qué los destapó**,
- lo que cambió respecto del plan y la razón,
- lo pendiente para la fase siguiente.

Si un reporte anterior quedó desactualizado, se manda una **corrección que diga
qué sección reemplaza**, no un reporte nuevo entero.

---

## 3. Qué espera Rafael (y que conviene no olvidar)

Sus ajustes a los planes han sido sistemáticamente **correcciones reales**, no
preferencias. Vale la pena anticiparlos:

- **D30**: la propuesta inicial de Claude perdía las mermas parciales. Rafael lo
  vio y partió la pérdida en dos registros que no se solapan.
- **F3**: pidió transacción por empresa en el proceso diario, y cerrojos en
  `PATCH /usuarios` para no dejar el restaurante sin dueño.
- **F4a**: pidió verificar los ratios de contraste con números, no "a ojo". Dos
  pares del prototipo no llegaban a AA.
- **Testcontainers**: el diagnóstico correcto (propiedad `api.version`, no la
  variable `DOCKER_API_VERSION`) lo aportó él, después de que Claude diera el
  problema por imposible.

Lectura: **no dar nada por imposible sin haber agotado el diagnóstico**, y
cuando él corrige, suele tener razón.

### Cómo quiere que se le hable

- **Español peruano**, directo, sin relleno ni adulación.
- **Decir lo que no se verificó.** Si algo compila pero no se ejecutó, se dice.
- **Los errores propios se nombran.** `api.http` estaba mal escrito; se dijo
  antes de que lo probara, no después.
- Nada de prometer que algo "debería funcionar": o se probó, o se dice que no.

---

## 4. Estilo del código

### Comentarios

En **español**, y explican **por qué**, no qué. El qué ya está en el nombre.

```java
// Mal:  // Recorre las empresas y las procesa
// Bien: // Un restaurante con un dato raro no puede dejar a los demás sin
//       // alertas por la mañana: se anota y se sigue con el siguiente.
```

Citar la decisión cuando aplique: `(D13)`, `(E7 #2)`, `(Riesgo 3)`. Así el
código se puede leer contra el plan.

### Nombres

En español cuando son del dominio (`Insumo`, `Lote`, `cerrarVencidos`,
`estaBajoElMinimo`), en inglés cuando son del framework (`findByIdAndEmpresaId`,
`useStock`). Dos conceptos distintos → **dos nombres distintos**:
`calcularEstado()` y `estaBajoElMinimo()` no se mezclan (Riesgo 6).

### Pruebas

`@DisplayName` en español que se lee como una frase:

```java
@DisplayName("mermar un lote ya vencido no graba movimiento: esa pérdida ya se contó")
```

Sirven de documentación de las reglas. Ninguna depende del día en que corra:
hay `TestDatos.HOY` fijo y `Clock.fixed`.

### Mensajes de commit

- **Sin tildes ni ñ** (el terminal de Windows las rompe), aunque el código y los
  documentos sí las llevan.
- Primera línea corta; cuerpo que explica **por qué**, no qué archivos cambiaron.
- Si se arregló un bug, decir **qué habría pasado si no**.
- Terminan con la línea de `Co-Authored-By`.

---

## 5. Trampas que ya costaron tiempo

### De proceso

- **`str.replace` de Python falla en silencio** si la cadena no coincide. Varias
  ediciones se perdieron porque el archivo tenía tildes ("vida útil") y la
  búsqueda no. **Siempre comprobar y abortar** si no se encuentra.
- **Encadenar con `&&`, no con salto de línea**, cuando el commit depende de que
  las pruebas pasen. Una vez se commiteó con la suite en rojo.
- **`grep -E "slate-"` da falso positivo** con `translate-y-1/2`. Usar
  `(^|[^a-z-])slate-[0-9]`.
- `mvnw test` sin `clean` **reutiliza clases viejas**: tras cambiar una firma,
  limpiar.

### De Spring

- **`@Transactional(REQUIRES_NEW)` no funciona en una llamada interna.** Tiene
  que pasar por el proxy: otra clase, u otro bean.
- **Un `@EventListener` que devuelve valor republica ese valor como evento.**
  Los listeners van `void`.
- **`@EnableScheduling` hay que ponerlo.** `@EnableAsync` no lo implica.
- **Mockear un filtro de servlet se traga la cadena entera**: el mock no llama a
  `chain.doFilter()` y *todo* responde 200, incluso sin autenticar. En
  `@WebMvcTest` va el `JwtAuthenticationFilter` real con `JwtService` mockeado.
- **La validación corre antes que `@PreAuthorize`.** Una prueba de 403 con
  cuerpo inválido recibe 400 y no prueba nada sobre permisos.
- **`open-in-view` está desactivado a propósito.** Todo DTO que se arme en un
  controlador necesita que su finder traiga las relaciones con `@EntityGraph` o
  `JOIN FETCH`, o salta `LazyInitializationException` en tiempo de ejecución.
  **Los mocks no lo detectan**: devuelven objetos ya cargados.

### De Testcontainers

- El contenedor va **singleton** (bloque estático, sin `@Container`). Con
  `@Container` se para al acabar cada clase, pero Spring reutiliza el contexto y
  la siguiente clase apunta a un contenedor muerto.

### Del entorno

- **Git Bash convierte un argumento que empieza por `/` en una ruta de
  Windows**: `node script.mjs /stock` le llega al script como
  `C:/Program Files/Git/stock`. Se pasan sin la barra y se añade dentro.
- **`spring-boot:run` no recarga clases nuevas**: después de cambiar un DTO o
  un enum hay que reiniciar el backend, o la API contesta 500 con
  `NoSuchMethodError`. Pasó tres veces en la F4b, siempre con el mismo síntoma.
- Las capturas se toman con **Edge headless por CDP**
  (`scripts/capturar.mjs`): inicia sesión por la API, mete el token en
  `localStorage` y guarda la página entera. El puerto de depuración va
  sorteado, y hay que atacar la pestaña `about:blank`: si se engancha a la
  página de una extensión, Edge contesta "Cannot navigate to invalid URL".
- **Un navegador lanzado por script no se cierra con `child.kill()` en
  Windows, y se come el disco.** Es la trampa más cara hasta ahora: entre el
  27 y el 28 de octubre quedaron **31 Edge huérfanos** (317 procesos, 2,7 GB
  de RAM) y **25,3 GB** de perfiles en `%TEMP%`, con el disco en 8,4 GB
  libres. Dos causas que se suman: Edge **se relanza en otro proceso** que ya
  no es hijo de node, así que matar el pid que devolvió `spawn` no toca al
  navegador real; y el perfil `--user-data-dir`, que pesa entre 500 MB y
  930 MB por ejecución, **nadie lo borra**. Desde entonces `capturar.mjs`
  cierra con `Browser.close` por el propio protocolo, barre por
  `Get-CimInstance` los `msedge.exe` cuya línea de comandos lleva el nombre de
  **ese** perfil, y borra la carpeta — todo en una función `limpiar()`
  enganchada a `process.on('exit')`, para que una captura que falle a la mitad
  tampoco deje nada. Regla general para cualquier script que arranque algo:
  **lo que se abre, se cierra en un `finally`, y lo que se escribe en `%TEMP%`
  se borra ahí mismo.** Y comprobarlo después: `Get-Process msedge` tiene que
  dar cero.

### De Windows contra el CI (Linux)

- **El bit de ejecución vive en el índice de git, no en el disco.** Windows no
  lo tiene, así que `backend/mvnw` se commiteó como `100644` y el job del
  backend murió con `./mvnw: Permission denied` (exit 126) la primera vez que
  se hizo push. Se arregla **una vez** con
  `git update-index --chmod=+x backend/mvnw`; `chmod +x` en Windows no hace
  nada. Para comprobarlo: `git ls-files -s backend/mvnw` tiene que decir
  `100755`.
- **Los finales de línea tienen que ser LF en git.** Un script con CRLF en
  Linux falla con `bad interpreter: No such file or directory`, que no se
  parece en nada al problema real. Hay un `.gitattributes` en la raíz con
  `* text=auto`, `*.sh`/`mvnw`/`Dockerfile` en `eol=lf` y `*.cmd`/`*.bat` en
  `eol=crlf`. Aquí ya estaban bien porque `core.autocrlf=true` normaliza al
  commitear, pero eso depende de la máquina y el `.gitattributes` no.
- **Linux distingue mayúsculas y minúsculas en los nombres de archivo.** Un
  `import './components/Seccion'` sobre un archivo `seccion.tsx` funciona en
  Windows y rompe el build en el runner. Se revisaron los 186 imports
  relativos del frontend con un script que compara contra lo que devuelve
  `readdir` (`statSync` miente en Windows): ninguno falla. `tsc` también lo
  caza por su cuenta, porque `forceConsistentCasingInFileNames` viene activado.
- **Antes de fiarse de un workflow, correrlo en Linux.** Un contenedor
  `maven:3.9-eclipse-temurin-21` con un **clon hecho dentro** (no un bind mount
  de la carpeta de Windows, que da todo 777 y esconde justo el fallo de
  permisos) reproduce el job entero, socket de Docker incluido para
  Testcontainers.

### De React

- La regla `react-hooks/set-state-in-effect` **no ve a través del `await`**.
  Estructurar el `cargar()` para que el `await` vaya primero, y dejar el
  `eslint-disable` con su motivo solo en el efecto de montaje.
- **`parseJwt` con `atob` rompe el UTF-8**: "Lucía Ñopo" salía como
  `lucÃ­aÃ±opo`. Va con `TextDecoder`.
- **`new Date('2026-10-27')` es medianoche UTC** y, leída con los getters
  locales, en Lima devuelve el 26. Las cuentas con fechas van en UTC
  (`utils/fechas.ts`), y el día de hoy **siempre sale de la API**, nunca del
  reloj del navegador.
- Un `BigDecimal` **viaja como número JSON**, no como texto. Los tipos de la
  F4a decían `string` y nadie lo notó hasta que hubo que mandar cantidades de
  vuelta.

### De las migraciones

- **`ddl-auto=update` no puede añadir una columna `NOT NULL` a una tabla con
  filas.** Hibernate lo intenta, Postgres lo rechaza, Hibernate se lo traga con
  un aviso y la aplicación arranca; revienta en el primer `select`. La columna
  nueva lleva `@ColumnDefault`.

### De los datos que se enseñan

- **Un texto guardado envejece.** El mensaje de una alerta se congela cuando
  nace: al día siguiente la tarjeta decía "En 6 días" y, justo debajo, la
  etiqueta calculada al vuelo decía "En 5 días". Lo que se lee en pantalla sale
  de los datos de hoy; lo guardado se queda para el historial.
- **`GET /alertas` sin filtro devuelve también las resueltas.** La pantalla
  pide `estado=ACTIVA`.
- El historial de un insumo **no incluía el de sus lotes**, que es justo lo
  que la gente corrige (E7 #1): salía casi siempre vacío.
- **Todo lo que se genera "en el pasado" hay que fecharlo a mano**: los
  servicios toman la hora del `Clock`, así que los movimientos, las alertas y
  el historial de la demo nacen hoy. Si no se corrigen, la pantalla dice
  "Registró la compra" hoy junto a un lote comprado hace tres semanas.
- **Un lote histórico no puede nacer con su fecha de vencimiento ya pasada**:
  el servicio lo cierra como vencido en el acto y el generador se queda sin
  stock que gastar. Nacen sin fecha y se les pone al final.

---

## 6. Lo que siempre se verifica antes de cerrar una fase

1. `./mvnw test` y, si tocó el frontend, `npm run build` **y** `npm run lint`.
2. **Ningún endpoint sin `@PreAuthorize`** — hay un script de una línea que
   recorre los controladores; no mirarlo a ojo.
3. `grep -rE "re_[A-Za-z0-9]|404E6352" backend/` vacío.
4. Ni un `blue-`/`slate-` en `frontend/src`.
5. El árbol de git limpio y el checklist de `PLAN.md` marcado **con una nota**
   de lo que se añadió sobre lo previsto y lo que quedó fuera.
6. Probarlo de verdad: `docs/api.http` para la API, el navegador para las
   pantallas. **Lo que no se ejecutó, se dice.**
7. **No dejar nada encendido.** `Get-Process msedge` en cero y sin carpetas
   `traza-*` en `%TEMP%`; el backend y Vite, solo si Rafael los va a seguir
   usando, y dicho en el resumen. Una captura cuesta 900 MB de perfil: treinta
   capturas sin limpiar llenaron el disco (§5).

---

## 7. Para arrancar el entorno

```bash
# Base (desde backend/). Recrearla si cambió un enum o el modelo.
docker compose up -d db

# API con datos de demo (o perfil dev para /dev/proceso-diario)
JAVA_HOME="C:/Users/casti/.jdks/ms-21.0.10" ./mvnw spring-boot:run -Dspring-boot.run.profiles=demo

# Frontend (desde frontend/)
npm run dev
```

El log `Datos de demo cargados` llega **unos segundos después** de
`Started BackendApplication`. Consultar la base antes de eso da resultados a
medio cargar — ya pasó una vez.

Usuario de demo: `demo` / `Demo2026x` (la clave sale de `DEMO_PASSWORD`).

---

## 8. Del despliegue (Render + Neon + Vercel)

La F6 dejó la aplicación lista para desplegar; los pasos de los paneles están
en [`despliegue.md`](despliegue.md). Lo que conviene saber aquí es **por qué
está como está**, porque son decisiones que un cambio inocente deshace.

**Todo gratis tiene un precio, y aquí es dormirse.** Render apaga el servicio a
los 15 minutos sin visitas y Neon suspende la base a los 5 (D37). De eso salen
cuatro cosas que no se pueden tocar sin romper la feria:

1. **El cargador de la demo es idempotente.** Se ejecuta en *cada* arranque, y
   hay muchos al día. Si `yaCargada()` dejara de comprobar la empresa, cada
   despertar regeneraría el restaurante y se llevaría por delante lo que se
   acabara de enseñar.
2. **El healthcheck no mira la base** (`management.health.db.enabled=false`).
   Si la mirara, el primer sondeo tras una suspensión daría DOWN y Render
   reiniciaría el servicio cuando solo había que esperar unos segundos.
3. **Hikari con `minimum-idle=0`.** Con conexiones ociosas abiertas, Neon no
   llega a suspenderse nunca y el plan gratuito se agota.
4. **Las alertas se recalculan al arrancar** (D18). A las 00:05 el servicio
   está dormido casi siempre, así que ese disparo es el que de verdad mantiene
   las alertas al día.

**Dos cosas las delató apagar la base a propósito.** Es la prueba que vale la
pena repetir ante cualquier cambio de autenticación o de errores:

- Con la base caída, el filtro JWT devolvía **401**, y el interceptor del
  frontend trata el 401 como sesión vencida: borraba el token y mandaba al
  login. Perder la sesión a mitad de la feria porque Neon tardó dos segundos en
  despertar. Ahora distingue el fallo de base y responde **503**.
- Cualquier ruta inexistente respondía **500**, y el cuerpo traía el nombre de
  la clase de Spring que había fallado (`handleGeneric` de EasyMype hacía
  `ex.getClass().getName() + ": " + ex.getMessage()`, con un ✅ al lado). Ahora
  es 404, y los 500 de verdad llevan la traza al log y una frase al cliente.

**Medido, no supuesto** (contenedor con `--memory=512m`, la demo ya cargada):
la aplicación se queda en **~315 MB** de los 512 y arranca en **31–43 s**.
Cabe, pero sin holgura: subir `MaxRAMPercentage` o volver a los 200 hilos de
Tomcat por defecto es lo primero que la sacaría de ahí.

**Probar la imagen en local, no solo construirla.** Levantar un PostgreSQL de
usar y tirar en otro puerto (nunca el `backend-db-1` de desarrollo), arrancar
el contenedor con `--memory=512m`, `SPRING_PROFILES_ACTIVE=prod,demo` y
`SPRING_DATASOURCE_URL`, y recorrer: health sin token, login de los dos
usuarios, un uso, una merma, una ruta inventada (404 sin traza), `whoami`
dentro del contenedor (`traza`, no `root`) y `docker stats`.

## 9. Lo siguiente: F7 (colchón y feria)

El despliegue en sí lo hace Rafael desde los paneles. Después quedan, en este
orden: lo que salga de probar con gente de verdad, el guion de demo de 3
minutos, el plan B por si falla el internet de la feria y la revisión final de
seguridad.

Pendientes de alcance, si sobra tiempo: **D8** (importador CSV) y **D26**
(cuánto gastaste en compras).

Para probar pantallas hay `scripts/capturar.mjs` (ver §5), que guarda
`docs/capturas/*.jpg` a 1280 y 375 sin tocar el navegador a mano.
