# Desplegar Traza

Tres servicios, los tres en plan gratuito (D37):

| Qué | Dónde | Qué hay que saber |
|---|---|---|
| Base de datos | **Neon** | Gratis y permanente, 1 GB. Se **suspende a los 5 minutos** sin consultas y despierta sola en segundos. |
| Backend | **Render** | Web service con Docker, 512 MB de RAM. Se **duerme a los 15 minutos** sin visitas; despertarlo tarda alrededor de un minuto. |
| Frontend | **Vercel** | Archivos estáticos. No se duerme. |

> **No usar el PostgreSQL de Render**: el de su plan gratuito **caduca a los 30 días** y se borra. La feria no puede depender de eso.

El orden importa: **Neon → Render → Vercel → volver a Render** (a poner el dominio de Vercel en el CORS).

---

## 0. Antes de tocar ningún panel: generar las claves

En Git Bash, en tu PC. **Ninguna de estas claves se escribe en un archivo del repositorio.**

```bash
echo "APP_JWT_SECRET=$(openssl rand -base64 48)"
```

Las dos de la demo se teclean en el celular de un visitante, así que se quieren
fáciles: dos palabras y un número, todo en minúsculas y sin símbolos.

```bash
p=(pollo ceviche limon arroz chaufa brasa aji causa lomo yuca)
echo "DEMO_PASSWORD=${p[RANDOM%10]}${p[RANDOM%10]}$((RANDOM%90+10))"
echo "DEMO_PASSWORD_ENCARGADO=${p[RANDOM%10]}${p[RANDOM%10]}$((RANDOM%90+10))"
```

Sale algo como `pollolimon47`. Si no te gusta, inventa tú dos; lo único
innegociable es que **no sean las del CI, ni las de EasyMype, ni las de
`CLAUDE.local.md`**: esas viven en archivos y en historiales.

Pégalas en Render cuando toque y limpia la terminal (`clear`). Después se
pueden volver a ver en el panel de Render.

---

## 1. Neon (la base)

1. Entrar a [neon.tech](https://neon.tech) con GitHub → **Create project**.
2. Nombre `traza`, **región `AWS US West 2 (Oregon)`** y, en *Postgres
   version*, bajar de la 18 que viene puesta a la **16**: es la que usan el
   `docker-compose` local y las pruebas de integración, y la que conoce el
   dialecto de Hibernate que trae Spring Boot 3.5. El plan es el **Free** y
   no caduca.

   El *Database name* se deja en blanco (`neondb`). El nombre da igual —lo
   que manda es la URL que Neon genera—, y cambiarlo solo añade una pieza
   más que puede no coincidir.

   > La región que importa no es la cercana a Lima, sino la cercana al
   > **backend**: cada pantalla hace varias consultas seguidas, y el viaje
   > Render → base se paga en cada una. Render en su plan gratuito no tiene
   > Sudamérica, y `render.yaml` lo pone en **Oregon**; con la base en São
   > Paulo cada consulta cruzaría el continente dos veces. El celular habla
   > con Vercel y con Render, nunca con Neon, así que São Paulo no le ahorra
   > nada. Si algún día se mueve Render de región, hay que mover Neon con él.

   Deja **Better Auth apagado**: Traza tiene su propia autenticación (D28).
3. La pantalla que sale al crear el proyecto (o **Connect**, desde el panel)
   da la conexión en formato URI, no en JDBC, y da **dos**:

   ```
   DATABASE_URL="postgresql://neondb_owner:LACLAVE@ep-algo-123.c-4.us-west-2.aws.neon.tech/neondb?sslmode=require&channel_binding=require"
   DATABASE_URL_POOLED="postgresql://...-pooler.c-4...."
   ```

   Usar la **primera**, la que *no* lleva `-pooler`. La agrupada pasa por un
   PgBouncer en modo transacción, y el driver de Java manda sentencias
   preparadas del lado del servidor que ahí fallan. Agrupar ya lo hace Hikari
   dentro del backend, con tres conexiones (D37).

   Pulsar **Show credentials** para ver la contraseña, que viene tapada.

   De esa línea salen tres variables de Render, y hay que partirla a mano:

   | Variable | De dónde |
   |---|---|
   | `SPRING_DATASOURCE_URL` | `jdbc:postgresql://` + todo lo que va **después de la arroba**, con `?sslmode=require` |
   | `DB_USER` | lo que va entre `postgresql://` y los dos puntos (`neondb_owner`) |
   | `DB_PASSWORD` | lo que va entre los dos puntos y la arroba |

   Es decir, la URL de arriba se convierte en:

   ```
   jdbc:postgresql://ep-algo-123.c-4.us-west-2.aws.neon.tech/neondb?sslmode=require
   ```

   - **Tiene que llevar `?sslmode=require`**. Neon no acepta conexiones sin TLS.
   - **Quitar `&channel_binding=require`**: ese nombre es de `libpq`, no del
     driver de Java, que no lo entiende. Lo que protege ya lo da `sslmode`.
   - El usuario y la contraseña van **aparte**, en `DB_USER` y `DB_PASSWORD`
     (si la URL los trae dentro, quitarlos de ahí).
4. Dejar la rama `main` de Neon como está. No hace falta crear tablas: Hibernate
   crea el esquema en el primer arranque (D35).

---

## 2. Render (el backend)

Hay dos caminos. **Recomiendo el Blueprint**: la configuración vive en
`render.yaml`, dentro del repositorio, así que se puede leer, revisar y volver
a crear el servicio igual si algo se rompe. Por el panel sería a mano y sin
rastro de lo que se eligió.

**Con Blueprint (recomendado)**

1. [render.com](https://render.com) con GitHub → **New → Blueprint**.
2. Elegir el repositorio de Traza, rama `main`. Render lee `render.yaml` de la
   raíz y propone el servicio `traza-backend`.
3. Pedirá las variables marcadas como secretas. Rellenar:

   | Variable | Valor |
   |---|---|
   | `SPRING_DATASOURCE_URL` | la URL JDBC de Neon, con `?sslmode=require` |
   | `DB_USER` | el usuario de Neon (suele ser `neondb_owner`) |
   | `DB_PASSWORD` | la contraseña de Neon |
   | `APP_JWT_SECRET` | el que generaste en el paso 0 |
   | `DEMO_PASSWORD` | la del dueño (`demo`) |
   | `DEMO_PASSWORD_ENCARGADO` | la del encargado (`encargado`) |
   | `APP_CORS_ALLOWED_ORIGINS` | por ahora `http://localhost:5173`; se corrige en el paso 4 |

   `SPRING_PROFILES_ACTIVE=prod,demo` ya viene puesto en `render.yaml` (D33).
   **`PORT` no se toca**: la pone Render y el backend ya la lee.
4. **Apply**. El primer despliegue construye la imagen Docker (5–10 min).
5. Cuando termine, Render da una URL tipo `https://traza-backend.onrender.com`.
   Abrir `https://.../actuator/health` → tiene que decir `{"status":"UP"}`.

> Si Render se queja de la clave `runtime:` al leer el Blueprint, cambiarla por
> `env:` en `render.yaml` (son la misma opción; Render renombró la clave y
> acepta una u otra según la versión del esquema). Es el único punto del archivo
> que no he podido comprobar contra Render desde aquí.

**Por panel, si el Blueprint falla**

New → **Web Service** → el repositorio → Language **Docker**, Root Directory
`backend`, Dockerfile Path `backend/Dockerfile`, Instance Type **Free**, Health
Check Path `/actuator/health`; después las mismas variables de la tabla, más
`SPRING_PROFILES_ACTIVE=prod,demo`.

---

## 3. Vercel (el frontend)

1. [vercel.com](https://vercel.com) con GitHub → **Add New → Project** → el
   repositorio de Traza.
2. **Root Directory: `frontend`**. El framework (Vite) lo detecta solo.
3. Variable de entorno:

   | Variable | Valor |
   |---|---|
   | `VITE_API_URL` | la URL de Render, **sin barra final y sin `/api/v1`** — p. ej. `https://traza-backend.onrender.com` |

   `apiClient` le añade el `/api/v1`. Si se pone la barra final, las llamadas
   salen con `//api/v1` y fallan.
4. **Deploy**. Sale una URL tipo `https://traza.vercel.app`.

El `vercel.json` del repositorio ya trae el *rewrite* que hace que recargar
`/stock` o `/compras` devuelva la aplicación en vez de un 404.

---

## 4. Volver a Render: el CORS

En el servicio del backend, cambiar:

```
APP_CORS_ALLOWED_ORIGINS = https://traza.vercel.app
```

Sin barra final, y **solo el dominio de producción**. Render redespliega solo.

> Las *preview deployments* de Vercel (una URL distinta por cada push) **no**
> están en esa lista y fallarán al llamar a la API. Es a propósito: la demo se
> enseña desde el dominio de producción.

---

## Las variables, en una tabla

**Render** (backend)

| Variable | Qué es | De dónde sale |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod,demo` | ya está en `render.yaml` (D33) |
| `SPRING_DATASOURCE_URL` | URL JDBC de Neon con `sslmode=require` | panel de Neon |
| `DB_USER` / `DB_PASSWORD` | usuario y clave de Neon | panel de Neon |
| `APP_JWT_SECRET` | firma los tokens; **sin ella la app no arranca** (D28) | `openssl rand -base64 48` |
| `APP_CORS_ALLOWED_ORIGINS` | el dominio de Vercel, sin barra final | paso 4 |
| `DEMO_PASSWORD` | clave de `demo` (dueño) | generada (paso 0) |
| `DEMO_PASSWORD_ENCARGADO` | clave de `encargado` | generada (paso 0) |
| `PORT` | **no se toca**: la pone Render | — |
| `APP_JWT_EXPIRATION` | opcional; 24 h por defecto | — |
| `RESEND_API_KEY` | se deja sin poner: el correo (D9) está fuera de alcance | — |

**Vercel** (frontend): solo `VITE_API_URL`.

`VITE_API_URL` **no es un secreto**: acaba dentro del bundle y lo puede leer
cualquiera. Por eso en el frontend no entra ninguna clave.

---

## Dormir y despertar

| | Se duerme a los | Despertar tarda |
|---|---|---|
| Render (backend) | 15 min sin visitas | ~1 min (medido: el contenedor arranca en 31–43 s con 512 MB, más lo que Render tarda en programarlo) |
| Neon (base) | 5 min sin consultas | unos segundos |

Las dos cosas se suman en la primera visita del día: **cuenta un minuto y medio
largo** hasta que cargue la primera pantalla. Después va normal.

Esto ya está previsto en la aplicación:

- **Las alertas se recalculan al arrancar**, además de a las 00:05 (D18). Si el
  servicio estuvo dormido a esa hora, al despertar se pone al día solo: cierra
  los lotes vencidos y genera las alertas del día. No hay que tocar nada.
- **La demo no se regenera** en cada despertar: el cargador comprueba si el
  restaurante de ejemplo ya existe y, si está, no toca nada. Lo que cambiaste
  en una demostración sigue ahí hasta que lo reinicies a propósito.
- **Si la base está dormida**, la aplicación responde `503` con "La base de
  datos está despertando", no te echa al login, y la siguiente llamada ya va.
- **El healthcheck no mira la base**: si la mirara, Render reiniciaría el
  servicio cada vez que Neon se suspende.

---

## Antes de la feria

1. **Decidir si pagar.** Con el plan gratuito, quien llegue al puesto y abra la
   app en frío espera ~1 min 30 s. Si eso molesta, el **Hobby de Render
   ($7/mes)** quita el dormirse; se contrata el mes de la feria y se cancela
   después. Neon puede quedarse en el gratuito: sus segundos no se notan.
2. **Reiniciar la demo** (ver abajo), para empezar con los datos limpios y
   fechados hoy.
3. **Despertar los dos servicios 10 minutos antes.** Abrir la URL de Vercel y
   entrar con `demo`: eso levanta Render y, de paso, Neon. Y dejar una pestaña
   abierta: cada visita reinicia la cuenta de los 15 minutos.
4. **Comprobar en el celular** que entras, antes de que llegue el primer
   visitante.
5. **Plan B si Render no responde** (PLAN.md, F7): enseñar las capturas de
   `docs/capturas/` o el video. Es mejor que quedarse mirando una pantalla en
   blanco. Si lo que falla es solo la lentitud del primer arranque, decirlo en
   voz alta mientras carga ("está despertando el servidor, es gratis") y seguir
   hablando del problema que resuelve Traza.

---

## Reiniciar la demo

Borra el restaurante de ejemplo y lo vuelve a generar con la fecha de hoy. Solo
el dueño de la demo puede hacerlo (D33); a cualquier otro le responde 404.

```bash
# 1. Entrar y quedarse con el token
TOKEN=$(curl -s -X POST https://traza-backend.onrender.com/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"demo","password":"LA_CLAVE"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')

# 2. Reiniciar
curl -s -X POST https://traza-backend.onrender.com/api/v1/dev/demo/reiniciar \
  -H "Authorization: Bearer $TOKEN"
```

Tarda unos 20 segundos y responde con el resumen (insumos, lotes, movimientos,
alertas). **Después hay que volver a entrar**: los usuarios se recrean, así que
el token anterior ya no apunta a nadie.

---

## Checklist de después del despliegue

- [ ] Abrir la URL de Vercel **desde el celular con datos móviles**, no por wifi:
      así se comprueba que es pública de verdad.
- [ ] Entrar como `demo` (dueño) y como `encargado`. El encargado ve cuatro
      destinos en la barra y no tiene "Usuarios".
- [ ] Recorrido completo: registrar una compra → ver la alerta → "Ya la usé" →
      "Se malogró" → "Deshacer" dentro de los 8 segundos → mirar Compras.
- [ ] Recargar con F5 estando en `/stock` y en `/compras`: tiene que cargar la
      pantalla, no un 404 de Vercel.
- [ ] D33: como dueño de la demo, reiniciar funciona. Registrar **otro**
      restaurante desde la misma URL y comprobar que a ese le responde **404**
      (y que no ve ni un dato de la pollería).
- [ ] `https://<render>/actuator/env` → 404. Solo existe `/actuator/health`.
- [ ] Forzar un error (una ruta inventada): no sale ninguna traza ni nombre de
      clase, solo un mensaje.
- [ ] Mirar los logs de Render: ni SQL, ni contraseñas, ni nombres de insumos.
