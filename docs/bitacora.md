# Bitácora de trabajo

Lo que no está en `CLAUDE.md` (reglas del proyecto), `docs/PLAN.md` (qué hacer),
`docs/decisiones.md` (qué se decidió) ni `CLAUDE.local.md` (entorno de la
máquina): **cómo trabajamos Rafael y Claude**, y las trampas que ya costaron
tiempo una vez.

Si retomas el proyecto con el contexto perdido, lee esto después de `CLAUDE.md`
y antes de tocar nada.

---

## 1. Dónde estamos (28 de octubre de 2026)

| Fase | Estado |
|---|---|
| F1 Trasplante | cerrada |
| F2 Modelo de datos | cerrada |
| F3 API REST | cerrada |
| F4a Inicio y Stock | cerrada |
| **F4b 3 toques, Alertas, Compras** | **cerrada** |
| F5 Ajustes E7, F6 Despliegue, F7 Feria | pendientes |

Cifras que conviene no perder: **36 endpoints**, 34 con `@PreAuthorize` y los
2 de login/registro públicos a propósito (el nuevo es `GET /insumos/unidades`);
**141 pruebas** en verde, 12 de integración con Testcontainers incluidas.
Decisiones cerradas: **D1–D32**.

La F5 arranca con el frontend completo: Inicio, Stock, registro de compra y de
uso en 3 toques, Alertas, Compras con sus cuatro bloques y el detalle de
insumo con edición de lotes e historial.

Los datos de demo tienen **6 insumos**, no los ~20 que imagina el prototipo: por
eso Inicio dice "Todo bien: 1" y no 14. No es un error; se amplían en F5.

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

### De los datos que se enseñan

- **Un texto guardado envejece.** El mensaje de una alerta se congela cuando
  nace: al día siguiente la tarjeta decía "En 6 días" y, justo debajo, la
  etiqueta calculada al vuelo decía "En 5 días". Lo que se lee en pantalla sale
  de los datos de hoy; lo guardado se queda para el historial.
- **`GET /alertas` sin filtro devuelve también las resueltas.** La pantalla
  pide `estado=ACTIVA`.
- El historial de un insumo **no incluía el de sus lotes**, que es justo lo
  que la gente corrige (E7 #1): salía casi siempre vacío.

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

## 8. Lo siguiente: F5

Ajustes de E7, ayudas en pantalla y datos de demo. Lo que ya está anotado:

- **"Deshacer" de 5–10 s** en el toast de "Ya la usé" y de los registros: hoy
  la única salida es corregir el lote desde el detalle del insumo.
- **Más datos de demo**: con 6 insumos, "Todo bien" dice 1 y no los 14 del
  prototipo, y casi todo sale "Aún estamos aprendiendo cuánto usas" porque solo
  Pollo y Papa tienen 4 semanas de usos.
- **D8** (importador de CSV) y **D26** (cuánto gastaste en compras), si sobra
  tiempo.
- El usuario `encargado` / `Demo2026x` se creó a mano para probar los roles; si
  los datos de demo se recargan, hay que volver a crearlo o meterlo en el
  cargador.

Para probar las pantallas hay `scripts/capturar.mjs` (ver §5), que guarda
`docs/capturas/*.jpg` a 1280 y 375 sin tocar el navegador a mano.
