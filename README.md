# cd2026mnd1g1 (guía rápida)

Este proyecto es una base completa con **backend Java (Spring Boot)**, **frontend Angular** y **base de datos**.  
La idea es que puedas arrancarlo, probarlo y entender la estructura sin necesitar experiencia avanzada.


- Iniciar sesión desde frontend.
- Consumir una API REST de usuarios (`/api/users`).
- Probar endpoints desde Swagger.
- Trabajar con 3 modos de ejecución del backend: `v`, `p`, `sp`.
- Usar una base en memoria, una base local persistente o PostgreSQL.


| Módulo/carpeta | Qué contiene |
|---|---|
| `cd2026mnd1g1-api` | Contratos: DTOs e interfaces de servicio (qué se expone). |
| `cd2026mnd1g1-model` | Lógica de negocio, entidades JPA y repositorios (cómo se guarda y valida). |
| `cd2026mnd1g1-ws` | Controladores REST y seguridad (endpoints HTTP y control de acceso). |
| `cd2026mnd1g1-openapi` | Especificación OpenAPI (`openapi.yaml` y `openapi-copilot.yaml`). |
| `cd2026mnd1g1-boot` | Arranque Spring Boot, configuración por perfiles y migraciones de base de datos. |
| `cd2026mnd1g1-frontend` | Aplicación Angular (login + pantalla privada + llamadas al backend). |
| `.run` | Lanzadores preparados para IntelliJ (`V`, `P`, `SP` y `DB`). |
| `.github/copilot-instructions.md` | Reglas del proyecto para asistente/copilot (fuente de verdad). |


Estas son las versiones que se utilizaron en este proyecto:

| Herramienta | Versión |
|---|---|
| Node.js | `23.6.0` |
| npm | `10.9.2` |
| Maven | `3.9.10` |
| Java | `25.0.4.1` (Eclipse Adoptium) |
| Angular CLI | `19.2.27` |

> Importante sobre Node.js: Angular CLI marca `23.6.0` como **Unsupported**, por no ser una versión LTS.


- Usa base **en memoria** (no guarda datos al cerrar).
- Es el más simple para practicar.

**En IntelliJ**
1. Ejecuta `V - cd2026mnd1g1Application`.

**Alternativa Maven**
```bash
mvn -pl cd2026mnd1g1-boot spring-boot:run -Dspring-boot.run.profiles=v
```

---

- Usa HSQLDB en archivo local (`.local/hsqldb/appdb`), así los datos **se conservan**.
- Necesita **arrancar la base de datos antes** que el backend.
- Puedes consultar la BD desde la consola H2 del navegador, pero para trabajo más cómodo normalmente también se usan clientes externos como **DBeaver**.

**En IntelliJ (orden obligatorio)**
1. Ejecuta `DB - HSQLDB Server`.
2. Ejecuta `P - cd2026mnd1g1Application`.

**Alternativa Maven (dos terminales)**
Terminal 1 (BD):
```bash
mvn -pl cd2026mnd1g1-boot -Prun_database validate exec:java
```
Terminal 2 (backend):
```bash
mvn -pl cd2026mnd1g1-boot -Prun_app_p spring-boot:run
```

---

- Usa PostgreSQL en `localhost:5432`, base `appdb`.
**En IntelliJ**
1. Asegúrate de tener PostgreSQL levantado con esa base.
2. Ejecuta `SP - cd2026mnd1g1Application`.

**Alternativa Maven**
```bash
mvn -pl cd2026mnd1g1-boot spring-boot:run -Dspring-boot.run.profiles=sp
```


| Uso | URL |
|---|---|
| Backend (base) | `http://localhost:8080` |
| Swagger UI | `http://localhost:8080/swagger-ui/index.html` |
| OpenAPI automática | `http://localhost:8080/v3/api-docs` |
| OpenAPI Copilot (manual) | `http://localhost:8080/openapi-copilot.yaml` |
| Consola H2 (navegador) | `http://localhost:8080/h2-console` |

> La consola web de BD incluida en el proyecto es la de H2 (`/h2-console`) y funciona bien para pruebas rápidas.  
> Aun así, para consultas más largas, filtros, exportaciones y manejo avanzado, lo habitual es usar un cliente externo.
> - En modo `p` (HSQLDB persistente): Suele resultar más práctico usar herramientas externas como **DBeaver**.
> - En modo `sp` (PostgreSQL): Normalmente se utiliza **pgAdmin** o **DBeaver**.


Abre una terminal en `cd2026mnd1g1-frontend` y ejecuta:

```bash
npm install
npm start
```

Luego abre:

```text
http://localhost:4200
```

Notas útiles:
- El frontend tiene proxy configurado: las llamadas a `/api` se redirigen a `http://localhost:8080`.
- Si backend no está levantado, el login mostrará error de conexión.


En el arranque se crea un usuario admin:

- usuario: `admin`
- contraseña: `admin1234`

Usuarios de demostración disponibles tras ejecutar las migraciones. La contraseña de estas cuentas es `admin1234`. Se puede iniciar sesión con el correo indicado:

| Correo de acceso | Perfil / uso en la demo |
|---|---|
| `vanessa.pallas@pawcare.es` | Recepcionista |
| `antia.lopez@pawcare.es` | Cuidadora |
| `alex.alonso@pawcare.es` | Gerente (el username sembrado es `alex.alonso`) |
| `marta.lopez@example.com` | Tutora de Luna |
| `hola@patasfelices.com` | Usuario de acceso para la guardería cliente Patas Felices |
| `lucia.fernandez@pawcare.es` | Peluquera |

La autenticación usa las tablas canónicas `USUARIOS` y `ROL`. Los permisos se asocian a los roles mediante `rol_permiso`; las migraciones Flyway consolidan las tablas históricas de usuarios y roles.

## Historial del cambio de autenticación
- Plan aplicado (aprobado el 17/11/2026): consolidar usuarios y roles, conservar el login por username/email, sembrar cuentas demo con rol asignado y mantener permisos asociados a `ROL`.

## Consulta de reservas para recepción
- Plan aplicado (aprobado el 17/11/2026): consulta de solo lectura por fecha, detalle protegido por rol y centro, presencia derivada de `check_registro`, sin cambios de esquema.
- La zona horaria para “hoy” es `Europe/Madrid`. La API permite consultar cualquier fecha con paginación (50 resultados por defecto, máximo 100).
- Recepcionista, Admin y Gerente pueden consultar las reservas de su propio centro. Tutor y usuario del centro cliente B2B no pueden acceder. No se acepta un centro enviado por el navegador.
- Se muestran también las reservas canceladas. Se distinguen del estado de presencia y no se presentan como llegadas pendientes. Una salida sin entrada previa se marca como incoherente.
- En el tablero, las acciones de llegada y salida quedan disponibles según las reglas de sus secciones. No permiten crear/editar reservas ni cancelarlas. Al recargar una ruta protegida habrá que iniciar sesión de nuevo; después se recupera la ruta y la fecha solicitadas.
- La base de datos no registra si `MEDIA_JORNADA` es de mañana o tarde. Los datos de Kira usan ese valor sin asignar una franja. Una reserva cancelada libera capacidad de grupo, pero la restricción única de perro y fecha impide una segunda reserva para el mismo perro y día.

### Cuentas y carga de datos manuales
Las cuentas `admin`, `recepcionista` y `tutor` se crean por migraciones existentes. Para los casos `gerente` y `cliente-b2b`, el script reutiliza hashes BCrypt ya guardados; no contiene contraseñas en texto plano.

1. Arranca la base local persistente y el backend con el perfil `p` (ver “Perfil p” arriba).
2. Desde DBeaver, conéctate al HSQLDB local y ejecuta `scripts/dev/seed-reception-demo.sql`. Está preparado para repetirse en la misma fecha sin duplicar tutores, perros, reservas ni registros de entrada/salida; guarda claves de fixtures en la tabla auxiliar local `dev_fixture_registry`.
3. El script es solo para desarrollo local: no lo ejecutes contra PostgreSQL compartido ni producción. No se carga automáticamente y no borra datos.
4. Comprueba que `SELECT CURRENT_DATE` en HSQLDB coincide con la fecha de `Europe/Madrid`; esa fecha es D. El script crea reservas D−1, D y D+1.

| Cuenta/rol | Centro o ámbito | Perros/tutores y fecha | Estado y registros | Resultado esperado |
|---|---|---|---|---|
| `recepcionista` / Recepcionista | Guardería Demo (propia) | Luna / Ana Núñez, D | Confirmada; sin entrada | Aparece como “Sin entrada registrada”. |
| `recepcionista` / Recepcionista | Guardería Demo (propia) | Bruno / Ana Núñez, D | Confirmada; entrada registrada | Aparece “En el centro”. |
| `recepcionista` / Recepcionista | Guardería Demo (propia) | Kira / Belén López, D | Confirmada, media jornada; sin entrada | Aparece sin franja horaria inventada. |
| `recepcionista` / Recepcionista | Guardería Demo (propia) | Coco / César Vázquez, D | Completada; entrada y salida | Aparece “Salida registrada”. |
| `recepcionista` / Recepcionista | Guardería Demo (propia) | Nala / Inés Peña, D | Cancelada; sin entrada ni salida | Aparece claramente como cancelada, no como llegada pendiente. |
| `recepcionista` / Recepcionista | Guardería Demo (propia) | Otra Luna / Inés Peña, D | Confirmada; sin entrada | Se distingue de la otra Luna por tutor y referencia. |
| `recepcionista` / Recepcionista | Guardería Demo (propia) | Kira / Belén López, D−1 | Confirmada; sin entrada | Solo aparece al consultar D−1. |
| `recepcionista` / Recepcionista | Guardería Demo (propia) | Luna y Bruno / Ana Núñez, D+1 | Confirmadas; sin entrada | Solo aparecen al consultar D+1. |
| `tutor` / Tutor | Guardería Demo (propia) | Cualquier fecha | Sin permisos de recepción | Respuesta de acceso denegado. |
| `cliente-b2b` / Tutor en centro CLIENTE | Guardería Cliente Demo | Sin reservas de guardería | Sin permisos de recepción | No puede consultar ni siquiera cambiando el ID. |
| `admin` / Admin y `gerente` / Gerente | Guardería Demo (propia) | Cualquier fecha | Solo consulta | Acceden al listado y detalle de su centro. |

El script deja vacío el campo opcional de raza de Coco. Para localizar un día sin reservas sin asumir una fecha fija, ejecuta en HSQLDB:

```sql
SELECT CURRENT_DATE + days.X AS fecha_sin_reservas
FROM SYSTEM_RANGE(2, 365) days
WHERE NOT EXISTS (
    SELECT 1
    FROM reserva r
    JOIN perro p ON p.id = r.perro_id
    JOIN centro c ON c.id = p.centro_id
    WHERE c.cif = 'B00000000'
      AND r.fecha = CURRENT_DATE + days.X
)
ORDER BY days.X
FETCH FIRST 1 ROW ONLY;
```

Los tests automatizados usan su propia base HSQLDB de pruebas y no dependen de este script ni de los datos manuales. En los tests, la presencia se comprueba desde `check_registro`; una salida sin entrada se muestra como registro incoherente.

## Mis datos como tutor
- Plan aplicado: el tutor consulta su ficha vinculada en `GET /api/tutor/mis-datos` y puede actualizar nombre, apellidos y teléfono con `PUT /api/tutor/mis-datos` e `If-Match`.
- DNI, email, centro, rol, usuario y contraseña siguen siendo datos no editables desde este flujo. No existe dirección en el modelo actual.
- Los cambios de nombre, apellidos y teléfono quedan registrados en `auditoria_perfil_tutor`, vinculados al tutor y a la cuenta que los realizó.
- El cambio de contraseña y el cambio sincronizado de email quedan fuera de alcance; el email no se modifica para evitar incoherencias entre `tutor.email` y `USUARIOS.email/username`.
- La navegación del tutor incluye **Mis datos** junto a **Mis perros** y **Mis reservas**.

## Consulta de reservas como tutor
- Plan aplicado (aprobado antes de implementar la Entrega 34): consultar reservas existentes de perros propios en centros `PROPIA`, sin cambios de esquema ni acciones de escritura. Se muestran los cinco estados definidos por el modelo; las reservas futuras y el historial se presentan por separado. El origen no se almacena y no se añade en esta entrega.
- `GET /api/tutor/reservas` y `GET /api/tutor/reservas/{id}` derivan usuario, tutor y centro de la sesión. Las consultas se limitan a perros vinculados al tutor autenticado y a centros propios; una reserva ajena o B2B no se expone. La respuesta solo incluye identificador, fecha, nombre del perro y estado.
- Para preparar datos manuales, arranca el perfil local `p` según las instrucciones de este README y ejecuta `scripts/dev/seed-tutor-reservations-demo.sql` en HSQLDB local. El script es aditivo, idempotente, no se ejecuta al arrancar y no borra ni actualiza datos existentes. No lo ejecutes en producción ni en una base compartida.
- Cuentas: `tutor-reservas-demo` / `admin1234` (tutor con reservas), `tutor-reservas-vacio` / `admin1234` (tutor sin reservas) y `otro-tutor-reservas-demo` / `admin1234` (tutor ajeno con reserva). Las claves se derivan de la cuenta demo `tutor`; el SQL no almacena contraseñas en texto plano.

| Cuenta | Datos iniciales y acción | Resultado esperado |
|---|---|---|
| `tutor-reservas-demo` | Abrir **Mis reservas**; consultar Luna Reservas Demo | Ver cancelada y completada en Historial; ver confirmada y pendiente en Próximas. |
| `tutor-reservas-demo` | Revisar Luna Reservas Demo y abrir su detalle | El detalle muestra fecha, perro y estado; solo ofrece volver. |
| `tutor-reservas-demo` | Buscar Nube Sin Reservas Demo en Mis reservas | No hay error ni reserva ajena; el listado solo presenta reservas existentes. |
| `tutor-reservas-vacio` | Comprobar Perro Sin Reservas Demo en **Mis perros** y abrir **Mis reservas** | El perro existe y el listado muestra estado vacío, sin error. |
| `otro-tutor-reservas-demo` | Anotar el ID de la reserva de Perro Ajeno Reservas Demo; iniciar sesión como `tutor-reservas-demo` y abrir `/mis-reservas/{id}` | La reserva ajena se muestra como no disponible. |

Para repetir la carga, vuelve a ejecutar el mismo SQL: las claves de `dev_fixture_registry` evitan duplicar las cuentas, perros y reservas registradas. La cuenta demo `tutor` original no se modifica. Los tests de integración crean datos propios y no dependen de este fixture. Comprobaciones manuales de interfaz documentadas; no se ejecutan automáticamente.

## Registro de llegada en recepción
- Plan aplicado (aprobado por el usuario): solo registrar llegada para reservas confirmadas del día en `Europe/Madrid`; preservar la transición `CONFIRMADA → EN_CURSO` y derivar presencia de `check_registro`. No se crean reservas, no se cambian bonos, grupo, modalidad ni aforo.
- `POST /api/recepcion/reservas/{id}/entrada` está protegido para Recepcionista, Admin y Gerente y limita la reserva al centro del usuario autenticado. La hora y el responsable proceden del servidor/sesión. No admite reservas canceladas, futuras, pasadas, entradas repetidas ni registros incoherentes.
- La reserva se bloquea dentro de la transacción y V7 añade unicidad por `(reserva_id, tipo)`: admite una entrada y una salida, pero no reentradas. Observaciones opcionales (máximo 2000 caracteres) incluyen las pertenencias descritas por recepción; no hay tabla de artículos. El detalle muestra hora, responsable y texto guardado.
- Como las pertenencias son texto y no filas estructuradas, no se puede cotejar ni auditar su devolución individual. El flujo de salida permite declarar en texto lo devuelto y lo pendiente, sin inventariar objetos.
- Antes de aplicar V7 a una base existente, comprobar que no haya duplicados históricos con `SELECT reserva_id, tipo, COUNT(*) FROM check_registro GROUP BY reserva_id, tipo HAVING COUNT(*) > 1;`. La migración no borra ni corrige duplicados: si existen, deben revisarse antes de actualizar.
- La vista muestra alergias y medicación ya registradas en modo de consulta. Una lista vacía significa “sin datos registrados”, no ausencia confirmada de necesidades. La ficha de cuidados es parcial; no se administran ni editan pautas desde la llegada.
- En el tablero, **Registrar llegada** solo aparece para una reserva confirmada de hoy sin entrada. El detalle y el tablero derivan presencia de los registros persistidos. Si se pierde la respuesta de red, consulta el detalle antes de reintentar; el servidor rechaza duplicados.

Para la prueba manual local, carga `scripts/dev/seed-reception-demo.sql` únicamente en la base HSQLDB local y entra con `recepcionista` / `admin1234`. Usa una reserva confirmada de hoy todavía sin entrada, por ejemplo Luna / Ana Núñez o Kira / Belén López si siguen disponibles. Prueba primero sin observaciones y, en otra reserva elegible, con texto como `Mochila azul; correa roja; recipiente de comida identificado`. Cada entrada se persiste y no debe borrarse para repetir pruebas; la repetición debe usar otra reserva de demostración válida y comprobar antes el aforo. El script existente aporta casos de entrada previa, entrada/salida, cancelación, fecha pasada/futura y nombres repetidos. Los escenarios de concurrencia y reintento deben ejecutarse en base de pruebas aislada; no se afirma que se hayan probado manualmente. No se preparan incoherencias en la base local.

| Comprobación | Preparación | Resultado esperado |
|---|---|---|
| Llegada sin texto | Reserva de hoy, confirmada y sin registros; recepción autorizada | `201`, una entrada con hora y usuario del servidor, estado `EN_CURSO`; aforo sin cambios |
| Llegada con pertenencias | Otra reserva elegible; observaciones con varias descripciones | Un solo texto guardado en `check_registro.observaciones`; sin filas de artículos |
| Reintento/duplicado | Repetir POST o concurrir con dos recepcionistas | Una entrada como máximo; segunda petición `409`; sin pertenencias duplicadas |
| Fecha/estado no elegibles | Reserva pasada, futura, cancelada o ya finalizada | Rechazo controlado; sin cambios persistidos |
| Autorización/ámbito | Sin sesión, tutor, cuidador o reserva de otro centro | `401`/`403`/`404`; no se registra la llegada |
| Persistencia en pantalla | Consultar tablero y detalle después del `201` | Presencia “En el centro”, hora, responsable y observaciones visibles |

Las verificaciones de construcción y automatización realizadas se informan por separado al cierre; los escenarios manuales de la tabla son pasos de aceptación, no pruebas manuales ejecutadas.

## Entrega 8: alta de perros y autorizaciones desde el portal tutor

- **Plan aplicado (aprobado por el usuario):** se reutilizan `perro`, `alergia`, `medicacion` y `persona_autorizada`. El tutor y el centro salen de la cuenta autenticada; no se aceptan sus IDs desde el navegador. V11 añade una marca de información declarada por el tutor, auditoría nullable para las autorizaciones existentes y almacenamiento de claves de idempotencia. No edita migraciones anteriores ni crea una tabla paralela de perros.
- En **Mis perros**, **Añadir perro** está disponible también cuando la lista está vacía. Nombre y tamaño son obligatorios; raza, fecha de nacimiento, alergias, medicación y foto son opcionales. La alimentación la gestiona el centro y el temperamento es interno; el portal no los recibe. Se rechazan fechas futuras, valores de catálogo no válidos y filas incompletas. No se registra peso ni se declara que un apartado vacío signifique “sin alergias”.
- El alta marca el perro activo, igual que el alta de recepción. No existe un estado separado de admisión; según la regla existente, ese perro podrá utilizarse para reservar si cumple los demás requisitos. El alta no crea ni modifica reservas, aforo, llegadas o salidas.
- Las alergias y pautas de medicación aportadas por el tutor quedan marcadas para recepción como información declarada, sin implicar revisión, aprobación ni administración. No se crean tareas ni avisos de medicación. La alimentación y el temperamento no se editan desde el portal.
- Las personas nuevas se vinculan al tutor autenticado y autorizan la recogida de cualquiera de sus perros actuales o futuros. Solo se guardan nombre y teléfono; no se crean cuentas. Las autorizaciones existentes se muestran y no se copian ni modifican. La etapa 6 conserva la referencia y el nombre histórico de las salidas existentes.
- `POST /api/tutor/mis-perros` recibe `multipart/form-data`: parte JSON `request`, foto opcional y cabecera `Idempotency-Key` UUID. Devuelve `201` en una alta nueva; un reintento con la misma clave y datos devuelve `200` y el perro original. Reutilizar la clave con datos diferentes produce `409`. La clave se conserva para el reintento mientras se mantiene el formulario abierto; no hay expiración automática del registro de idempotencia, y una interrupción abrupta entre el guardado del archivo y la transacción puede dejar un archivo huérfano.
- Las fotos aceptan JPEG/PNG de hasta 5 MiB, se decodifican y normalizan en almacenamiento privado. Por defecto se usa `${user.home}/.cd2026mnd1g1/dog-photos`; `DOG_PHOTOS_DIR` permite sobrescribir esa ruta, por ejemplo para desarrollo o despliegue. No se aceptan URLs ni rutas del cliente. El sistema de archivos no comparte transacción con la base de datos. Una imagen ausente no bloquea el alta.
- La especificación manual `cd2026mnd1g1-openapi/src/main/resources/openapi-copilot.yaml` documenta el alta, idempotencia, consulta de autorizaciones, límites y errores.

### Datos de desarrollo y pasos manuales

1. En HSQLDB local con perfil `p`, carga primero `scripts/dev/seed-reception-demo.sql` si falta el centro/cuenta base, después `scripts/dev/seed-tutor-portal-demo.sql` y finalmente `scripts/dev/seed-tutor-dog-create-demo.sql`. Los scripts son manuales y repetibles, no borran datos y no deben ejecutarse en una base compartida ni en producción. El último solo añade autorizaciones generales ficticias a `portal-a` y `portal-b`; no precarga el perro que se debe crear.
2. Entra como `portal-c / admin1234` (tutor vinculado sin perros), añade un perro con nombre y tamaño, guarda y verifica que se abre su ficha. Vuelve a **Mis perros**: el perro debe aparecer una sola vez. Cancela otro formulario para verificar que no crea nada.
3. Entra como `portal-a / admin1234` para probar un alta adicional. Puedes introducir alergias, pauta de medicación y una persona autorizada; si hay una coincidencia exacta de nombre y teléfono, la interfaz pide confirmación y no fusiona ni impide registrar otra persona. El formulario no carga la foto de prueba por defecto: selecciona un JPEG/PNG local menor de 5 MiB si quieres comprobar la subida.
4. En la ficha, comprueba los datos aportados, la indicación de datos ausentes y las autorizaciones generales con nombre y teléfono. Las autorizaciones existentes de `portal-a` permanecen sin cambios; `portal-b` solo ve sus propios datos. La cuenta `portal-d` sigue mostrando el error de cuenta sin vínculo.
5. Entra como `recepcionista / admin1234`, busca el perro en **Perros** y abre la ficha: debe usar el mismo registro y mostrar las autorizaciones generales de su tutor. Para verificar la recogida, utiliza una reserva de prueba válida y el flujo normal de llegada/salida; registrar una autorización por sí solo no crea una salida. No reutilices ni modifiques salidas históricas.
6. La ruta de foto es `/api/tutor/mis-perros/{id}/foto` y requiere autenticación del tutor propietario. El almacenamiento usa por defecto `${user.home}/.cd2026mnd1g1/dog-photos`; configura `DOG_PHOTOS_DIR` antes de iniciar el backend solo si necesitas elegir otra ubicación. El fixture de imagen previo `scripts/dev/private-dog-photos/portal-dog-a1.png` es solo para lectura y no se asocia a los perros que se creen manualmente.

### Pruebas y estado de verificación

- Se añadieron pruebas de integración para permisos, aislamiento, cuenta sin vínculo, alta, transacción ante una autorización incompleta, repetición idempotente y consulta de autorizaciones desde recepción. Se añadieron pruebas unitarias de foto válida, rechazo de contenido falso, límite de tamaño y limpieza. No se ejecutó `mvn test` durante esta implementación.
- Verificaciones ejecutadas en esta implementación: `mvn -q -pl cd2026mnd1g1-boot -am test-compile` y `npm run build` desde `cd2026mnd1g1-frontend`, ambos finalizaron correctamente. Angular informa advertencias de presupuesto SCSS, incluida la hoja de estilos del portal; no son errores de compilación.
- No se ejecutaron pruebas manuales ni una prueba real de subida HTTP. El paso manual anterior describe cómo comprobarlo; los tests añadidos usan datos aislados y no dependen de la base local.

## Edición de perros y autorizaciones desde el portal tutor

- **Plan aplicado (decisiones aprobadas):** se reutilizan las fichas y relaciones existentes. La identidad, el tutor y el centro se resuelven desde la sesión; el tutor no puede cambiar titularidad ni editar perros ajenos. El alcance de autorización sigue siendo general para perros presentes y futuros del mismo tutor.
- Desde la ficha se puede editar nombre, raza, tamaño, nacimiento, foto, alergias y medicación declaradas por el tutor, y añadir, modificar o revocar personas autorizadas. No se alteran alergias ni medicación registradas por el centro. Las autorizaciones omitidas del conjunto se revocan lógicamente y conservan auditoría; las salidas históricas no se modifican.
- Alimentación: el tutor la consulta, pero no la edita. Temperamento: es información interna para la gestión de grupos y no se devuelve en las respuestas del portal tutor. Ambos campos se conservan en la ficha y recepción mantiene su acceso. Los datos de cuidado quedan separados por procedencia; la edición no los convierte en pautas aprobadas ni administradas.
- `GET /api/tutor/mis-perros/{id}` devuelve `ETag`; `PUT /api/tutor/mis-perros/{id}` requiere `If-Match` y recibe un formulario multipart con los campos permitidos, foto opcional y el conjunto de autorizaciones. Un ETag obsoleto devuelve `409`. La transacción cubre datos relacionales; el sistema de archivos se compensa por separado al fallar la persistencia.
- La foto puede conservarse, reemplazarse o retirarse. Sigue siendo JPEG/PNG de hasta 5 MiB en almacenamiento privado; el cambio de archivo no comparte transacción con la base de datos. No se aceptan rutas ni URLs del cliente.
- Migración V12 añade procedencia y auditoría de edición/revocación; no modifica migraciones aplicadas. `openapi-copilot.yaml` documenta el contrato actualizado.

### Comprobaciones

- Para verificar la edición, abre un perro propio en **Mis perros**, usa **Editar ficha**, cambia datos básicos y filas propias de alergia/medicación y guarda. Confirma que la ficha actualizada se abre, que recepción ve los mismos cambios y que los registros de cuidados del centro permanecen intactos.
- Añade una persona autorizada desde la edición; modifica su nombre o teléfono y luego retírala tras confirmar. La autorización se aplica a todos los perros actuales y futuros del tutor. En recepción, las nuevas recogidas solo deben ofrecer autorizaciones activas; las salidas pasadas conservan el destinatario registrado.
- Alimentación aparece solo como lectura en la ficha tutor. Temperamento no aparece en el portal tutor y continúa disponible en recepción. Cancelar no persiste cambios; una edición concurrente exige recargar la ficha y revisar el formulario.
- La prueba de integración genera cuentas, perros, alergias, medicación y autorizaciones aleatorios en HSQLDB en memoria; no requiere ni modifica los fixtures locales. Cubre aislamiento, modificación versionada, conservación de datos del centro, actualización y revocación de autorizaciones e idempotencia del alta.
- Verificado: `mvn -q -pl cd2026mnd1g1-boot -am -Dtest=TutorPortalControllerITTest -Dsurefire.failIfNoSpecifiedTests=false test`, `npm run build` en `cd2026mnd1g1-frontend`, análisis sintáctico de `openapi-copilot.yaml` y `git diff --check`. No se ejecutó una prueba manual de interfaz ni se levantó el servidor.

## Registro de salida y entrega en recepción
- Plan aplicado (aprobado por el usuario el 19/11/2026): registrar una salida solo para una estancia EN_CURSO con entrada válida y sin salida; preservar la entrada y cerrar con `COMPLETADA`, sin cambiar fecha, modalidad, grupo ni bono. El centro, responsable y hora actual se obtienen del servidor. Una estancia abierta de una fecha anterior puede cerrarse ahora, con aviso en pantalla; no se retrocede ni inventa la hora.
- `POST /api/recepcion/reservas/{id}/salida` y los datos auxiliares están protegidos para Recepcionista, Admin y Gerente, y limitados al centro autenticado. La reserva se bloquea dentro de la transacción y V7 permite como máximo una entrada y una salida. Una repetición o carrera devuelve un conflicto; no sobrescribe al destinatario ganador. La ruta genérica de check-registros ya no acepta `SALIDA`.
- La persona que recoge se representa mediante una referencia inequívoca al tutor del perro o a una persona autorizada de ese tutor, junto con una copia histórica del nombre. Al guardar se vuelve a validar la autorización dentro de su tutor; no se admiten personas escritas libremente, IDs ajenos, excepciones administrativas ni alta rápida. La relación existente es por tutor, así que su autorización puede aplicarse a varios perros de ese tutor; no hay autorización por perro, estados inactivos ni caducidad en el modelo.
- V8 conserva el esquema ya aplicado (`recogido_nombre VARCHAR(120)`); V9 amplía esa columna a `VARCHAR(281)` mediante una migración nueva. No se debe modificar una migración aplicada ni ejecutar `repair` para ocultar diferencias de checksum.
- **Dependencia operativa pendiente:** aunque la tabla `persona_autorizada` existe, el producto aún no ofrece una pantalla/procedimiento aprobado para mantenerla. Las altas de demostración solo se cargan localmente con el fixture. Si no existe un registro autorizado utilizable (y el tutor no está vinculado), la salida se bloquea; no se debe presentar la gestión operativa como terminada.
- La entrada y la salida se conservan. La presencia cambia de “En el centro” a “Salida registrada”; el estado de reserva pasa de `EN_CURSO` a `COMPLETADA`, transición ya existente. El aforo cuenta reservas no canceladas, por lo que la salida no libera plaza ni cambia modalidad o fecha. Tampoco consume ni devuelve bonos. Peluquería no se finaliza ni bloquea automáticamente.
- La salida solicita únicamente observaciones opcionales (máximo 2000 caracteres), en texto libre e independientes de las pertenencias. Se guardan sin prefijos en `check_registro.observaciones`. No se registra ni se declara devolución o pendiente de pertenencias. Las observaciones guardadas por salidas anteriores no se modifican.
- Las observaciones de salida no sustituyen incidencias. No hay reentradas, anulación/corrección de salidas, alta rápida de autorizados ni cambios de reserva. Información de cuidados pendiente del MVP y cancelación de reservas siguen fuera de alcance.

### Comprobación manual de salida
1. Carga `scripts/dev/seed-reception-demo.sql` solo en la base HSQLDB local y entra como `recepcionista / admin1234`. El fixture deja a Bruno / Ana Núñez en el centro con la entrada y las pertenencias declaradas `Arnés rojo; bolsa azul; recipiente de comida`, y añade a `María Autorizada Demo` como persona autorizada de Ana. No se reinician datos ni se borran salidas para repetir el ejercicio.
2. Desde el detalle de Bruno, registra una salida como tutor o selecciona a María como persona autorizada; confirma la salida y las observaciones opcionales. El tablero y detalle deben mostrar salida, responsable y destinatario. Para probar una nueva entrega, utiliza otra reserva abierta válida; no reutilices una reserva ya completada.
3. La reserva Kira / Belén o Luna / Ana puede servir para probar primero el flujo normal de llegada, y después la salida como tutor, siempre que siga disponible hoy. Una reserva futura, una reserva sin entrada o una entrada ya cerrada debe rechazarse. Una estancia antigua solo puede probarse si existe una entrada válida de fecha anterior; se cierra con la hora actual.
4. Verifica los datos sin modificar la base: `SELECT * FROM check_registro WHERE reserva_id = <id> ORDER BY fecha_hora;` y `SELECT estado, fecha, modalidad, grupo_id, bono_id FROM reserva WHERE id = <id>;`. No ejecutes `DELETE` ni `TRUNCATE`. El script no crea incidencias ni salidas de prueba para poder revertir.

| Comprobación | Resultado esperado |
|---|---|
| Tutor recoge; entrada válida | Una sola salida con hora y usuario del servidor, referencia al tutor y nombre histórico. |
| Persona autorizada recoge | Solo se acepta si se mantiene vinculada al tutor de la reserva; persona de otro tutor rechazada. |
| Observaciones | Campo opcional de texto libre; se guarda literalmente y no representa el estado de pertenencias. |
| Sin entrada, salida previa o reserva ajena | Rechazo controlado; sin mutaciones parciales. |
| Dos solicitudes concurrentes o reintento | Como máximo una salida; el segundo intento recibe conflicto y no sustituye al destinatario. |
| Presencia y aforo | Presencia “Salida registrada”; fecha, modalidad, grupo y bono no cambian; no se libera plaza por salida anticipada. |
| Roles y ámbito | Recepción autorizada del centro puede operar; sin sesión `401`, rol no autorizado `403`, reserva ajena `404`. |

Las pruebas automatizadas independientes no dependen de estos fixtures manuales. La concurrencia se cubre en pruebas con peticiones concurrentes y base HSQLDB de pruebas; no se debe probar simultaneidad en la base local persistente.

## Personas autorizadas en la ficha del perro
- La ficha de recepción (`GET /api/recepcion/perros/{id}`) muestra los nombres de las personas autorizadas asociadas al tutor del perro. No añade datos de contacto ni permite editarlas.
- Las autorizaciones dependen del tutor y pueden aplicar a varios perros de su titularidad. El listado se obtiene solo en la consulta individual de la ficha; los resultados paginados no cargan autorizaciones.
- Si el perro no tiene tutor o no hay personas autorizadas registradas, la ficha indica que no hay personas disponibles. El endpoint conserva la autorización de Recepcionista, Admin y Gerente y el aislamiento por centro.

## Gestión de tutores para recepción
- Plan aplicado (aprobado el 18/11/2026): conservar la tabla `tutor`, separar las fichas de tutor de las cuentas de `USUARIOS`, permitir consulta/alta/edición solo dentro del centro del usuario autenticado y no modificar el esquema.
- Recepcionista, Admin y Gerente pueden buscar, crear, consultar y editar tutores de su centro. No se crean cuentas, no se vinculan usuarios y no se cambian perros, bonos ni reservas.
- Nombre, apellidos, DNI, teléfono y email son obligatorios. Se recortan espacios exteriores; el DNI se guarda en mayúsculas y el email en minúsculas. El teléfono se trata como texto y no se limita a un país ni a un formato numérico concreto.
- El DNI no se puede repetir dentro del mismo centro. No hay unicidad para teléfono o email: si se encuentra otro tutor con el mismo teléfono (ignorando espacios exteriores) o email (sin distinguir mayúsculas), la aplicación pregunta si se desea continuar. La confirmación no fusiona ni altera otras fichas.
- La actualización usa `If-Match`/`ETag` calculado a partir de los datos de la ficha. Si desde que se abrió otra persona guardó cambios, se avisa y no se sobreescribe esa versión. Es una detección sencilla, no un bloqueo transaccional: dos guardados exactamente simultáneos podrían superar la comprobación; no se añadió una columna de versión.

- El API se encuentra bajo `/api/recepcion/tutores`: listado/búsqueda paginada, alta, ficha y edición. El centro no se recibe desde el navegador. Los errores para fichas ajenas e inexistentes no revelan información del otro centro.

### Datos de demostración y comprobación manual
1. En la base local `p`, ejecuta manualmente `scripts/dev/seed-tutors-demo.sql`. No se carga al arrancar, no borra datos y puede repetirse sin duplicar tutores ni el perro de prueba. No lo ejecutes en producción ni en una base compartida.
2. Inicia sesión con `recepcionista` / `admin1234` y abre **Tutores** desde el tablero. Los datos se localizan por DNI, no por identificadores numéricos.
3. Prueba buscar `Alex Martín`: deben aparecer dos fichas diferentes. `DEMO-TUTOR-COMPARTIDO` comparte contacto con `DEMO-TUTOR-ANA` y debe mostrar una confirmación antes de guardar coincidencias nuevas.
4. `DEMO-TUTOR-PERRO` ya tiene un perro asociado; editar sus datos debe conservar esa relación. `DEMO-TUTOR-EDITAR` es la ficha manual de prueba: valores iniciales `Elena Prueba de edición`, `+1 202 555 0107`, `elena.inicial@example.com`; se puede cambiar, por ejemplo, el teléfono a `+1 202 555 0198` y el email a `elena.actualizada@example.com`.
5. Para comprobar un alta que no forma parte del fixture, puedes usar `Noa`, `Prueba Interfaz`, `DEMO-ALTA-NOA-2026-11-18`, `+1 202 555 0199`, `noa.prueba.20261118@example.com`. Si repites la prueba, comprueba primero que ese DNI siga libre en el centro.
6. La cuenta `tutor` no puede entrar a estos endpoints. Las fichas de centros ajenos responden como no encontradas. La tabla de HSQLDB y los tests automatizados son independientes de las modificaciones manuales.

| Ficha de prueba | Datos principales | Comprobación esperada |
|---|---|---|
| `DEMO-TUTOR-ANA` | Ana García López; email y teléfono | Búsqueda, ficha y coincidencia de contacto. |
| `DEMO-TUTOR-INAKI` | Iñaki Muñoz; contacto ficticio | Búsqueda de caracteres con tilde; email obligatorio. |
| `DEMO-TUTOR-MARIA` | María del Mar O'Neill | Nombre compuesto y apóstrofo. |
| `DEMO-TUTOR-ALEX-1` y `DEMO-TUTOR-ALEX-2` | Alex Martín; teléfonos distintos | Dos personas con el mismo nombre no se confunden. |
| `DEMO-TUTOR-COMPARTIDO` | Comparte email y teléfono con Ana | Confirmación explícita de coincidencia. |
| `DEMO-TUTOR-PERRO` | Tutor con perro ya relacionado | La edición no altera la relación existente. |
| `DEMO-TUTOR-EDITAR` | Elena Prueba de edición | Cambiar contacto, guardar y recargar conserva los cambios. |

El email es obligatorio según el esquema actual y la decisión aprobada; por eso Iñaki también tiene un email ficticio `example.com`. El fixture no crea cuentas en `USUARIOS`. La edición puede comprobar cambios simultáneos abriendo la misma ficha en dos sesiones: guardar desde la primera y luego intentar guardar desde la segunda debe mostrar un aviso de versión desactualizada.

1. Arranca backend en modo `v`.
2. Arranca frontend (`npm start`).
3. Entra en `http://localhost:4200` con `admin / admin1234`.
4. Revisa Swagger en `http://localhost:8080/swagger-ui/index.html`.


En la raíz del proyecto:

```bash
mvn compile
mvn test-compile
```


El proyecto incluye reglas específicas en:

```text
.github/copilot-instructions.md
```

Ahí se define, entre otras cosas:
- estructura esperada de módulos
- convenciones de código/documentación
- cómo mantener los ficheros de openapi
- reglas de ejecución en terminal para el equipo

## Gestión básica de perros para recepción
- Plan aplicado (decisiones aprobadas por el usuario): reutilizar el modelo existente, asociar el perro al centro del usuario autenticado y exigir un tutor del mismo centro solo en el flujo interno. No se modifican migraciones ni tablas de la aplicación; los scripts locales crean únicamente la tabla auxiliar `dev_fixture_registry`.
- Recepcionista, Admin y Gerente pueden buscar, registrar, consultar y editar perros de su centro. Tutor y usuarios B2B no acceden a esta API.
- El nombre es obligatorio; raza y fecha de nacimiento son opcionales; tamaño es obligatorio según el esquema y admite `PEQUENO`, `MEDIANO` o `GRANDE`. No existe una columna de peso.
- El formulario no modifica centro, tutor, estado, fecha de creación, temperamento, pautas de alimentación ni foto. En edición, tutor se muestra como solo lectura y las reservas y demás relaciones se conservan.
- La búsqueda admite nombre del perro y nombre/apellidos del tutor; está paginada y ordenada por nombre e identificador. El selector de tutor reutiliza la búsqueda ya existente de tutores.
- Si otro perro del mismo tutor y centro tiene el mismo nombre, se solicita confirmación. No hay unicidad ni fusión automática. La confirmación no evita dobles envíos simultáneos.
- La edición utiliza `If-Match`/`ETag` para avisar si la ficha cambió desde que se abrió. Es detección sencilla, no bloqueo transaccional; dos escrituras exactamente simultáneas aún podrían competir. La raza y fecha omitidas en un PUT se conservan; para vaciarlas se envía `clearBreed` o `clearBirthDate`.
- El API está bajo `/api/recepcion/perros`: listado, alta, detalle y edición. El centro no se recibe desde el navegador; el tutor elegido se valida en backend contra el mismo centro. No se acepta modificar tutor o centro en la edición.
- El cambio de tutor queda pendiente para una entrega futura. La siguiente entrega de cuidados (alergias, pautas de medicación, observaciones relevantes y consulta de contactos/autorizaciones) también queda pendiente; registrar una pauta no significa administrar una dosis.
- La entrega 2B de peluquería, incluidos los flujos B2B, queda fuera del MVP y no se implementa en esta entrega.

### Datos y recorrido manual
1. En desarrollo local, ejecuta `scripts/dev/seed-reception-demo.sql` y `scripts/dev/seed-tutors-demo.sql` si sus datos aún no están cargados. No se ejecutan al arrancar, no deben usarse en producción y no borran datos. Usa el perfil local `p` descrito al principio de esta guía.
2. Inicia sesión como `recepcionista` / `admin1234` y abre **Perros** desde el tablero. Los fixtures existentes incluyen dos perros llamados Luna de `DEMO-REC-01` (Ana Núñez), otra Luna de `DEMO-REC-04` (Inés Peña), Bruno y un perro de `DEMO-TUTOR-PERRO`.
3. Para comprobar alta con nombre acentuado, busca primero `Bóreas Prueba 20261118`; si no existe, registra ese nombre con el tutor `DEMO-TUTOR-INAKI`, sin raza ni fecha de nacimiento, y tamaño `MEDIANO`. Al repetir, abre la ficha existente en lugar de crear otro registro.
4. Para probar la advertencia de coincidencia, intenta registrar un tercer perro llamado `Luna` para `DEMO-REC-01`, revisa el aviso y confirma solo si se trata de un perro distinto. En el listado, distingue los dos perros existentes por raza y tamaño. No se fusionan fichas.
5. Para comprobar edición y persistencia, abre `Perro de prueba de tutor` de `DEMO-TUTOR-PERRO`, cambia raza o fecha, guarda y recarga. Para comprobar conservación de una reserva, edita `Bruno` de `DEMO-REC-01` en la base local de desarrollo y verifica que su reserva sigue asociada; no uses datos reales.
6. La edición simultánea se puede comprobar en dos pestañas: abre la misma ficha en ambas, guarda un cambio en la primera e intenta guardar desde la segunda. Debe avisar que la ficha está desactualizada y ofrecer recargarla.
7. El enlace **Abrir alta de tutor** se abre en otra pestaña para no perder el formulario de perro; al volver, busca el nuevo tutor en el selector.

Los scripts usan `dev_fixture_registry`, una tabla auxiliar exclusiva de las bases locales de desarrollo; no forma parte del modelo de aplicación ni de las migraciones. Sus claves relacionan fixtures con sus IDs generados, por lo que cambiar el nombre de un perro después de registrarlo no provoca que se vuelva a crear ni que se restablezcan ediciones. En una base que ya tenía estos datos, la primera ejecución asocia los perros con su nombre inicial; si ya se habían renombrado antes de esa primera ejecución, revisa y resuelve esas filas manualmente antes de volver a sembrar. Los tests de integración crean sus propios tutores, perros y reserva dentro de la base de pruebas; no dependen de estos fixtures. Las pruebas manuales anteriores son pasos reproducibles, no ejecuciones realizadas durante la implementación.

## Alta de reservas y aforo para recepción
- Plan aplicado (decisiones aprobadas por el usuario): reserva individual por perro, fecha y grupo elegido expresamente; capacidad `grupo.capacidad_max` independiente para mañana y tarde; fechas de hoy o futuras de lunes a sábado en `Europe/Madrid`; alta directamente confirmada. No se asigna grupo automáticamente ni se consume bono.
- Las modalidades nuevas son `DIA_COMPLETO`, `MANANA` y `TARDE`. La modalidad histórica `MEDIA_JORNADA`, al no guardar franja, consume mañana y tarde. Consumen aforo todos los estados salvo `CANCELADA`; no hay caducidad automática de pendientes. La capacidad no se agrega entre grupos.
- Solo Recepcionista, Admin y Gerente pueden buscar perros elegibles, consultar grupos/disponibilidad y crear reservas dentro de su centro. Se exige perro activo con tutor del mismo centro. Centro, tutor, estado, bono y grupo no se aceptan como datos libres del cliente (el grupo sí se elige entre los grupos autorizados). El API es `GET /api/recepcion/grupos`, `GET /api/recepcion/disponibilidad?date=YYYY-MM-DD&groupId=...` y `POST /api/recepcion/reservas`; la alta devuelve `201` y la ruta del detalle en `Location`.
- Un alta consume una plaza por franja elegida. Día completo exige capacidad simultánea en ambas. La interfaz muestra disponibilidad informativa; al crear, el backend bloquea primero la fila del perro y después la del grupo, comprueba duplicado/aforo y persiste dentro de la misma transacción. El bloqueo del grupo serializa altas que compiten por capacidad, incluidas fechas sin reservas previas. En las limitaciones de HSQLDB/PostgreSQL descritas por la aplicación, la garantía depende del bloqueo pesimista de esa fila de grupo y no coordina operaciones que escriban reservas fuera de la aplicación.
- Se permite como máximo una reserva no cancelada por perro y fecha. No se permiten dos medias jornadas separadas para el mismo perro/día. Tras cancelar se puede reservar de nuevo; el histórico cancelado se conserva. No hay clave idempotente: un reintento de un alta ya persistida se informa como duplicado (`409 DUPLICATE_RESERVATION`), no repite la operación. El aforo completo devuelve `409 CAPACITY_FULL`, la ausencia de grupos `409 CAPACITY_NOT_CONFIGURED` y una fecha pasada o domingo `422 DATE_NOT_ALLOWED`.
- Cancelar reservas queda expresamente para la siguiente entrega. Modificar reservas sigue pendiente de decisión de alcance. Esta entrega no añade interfaz de cancelación/modificación.

### Fixture local de capacidad y escenarios manuales
1. En HSQLDB local con perfil `p`, arranca la base y el backend como se indica arriba. Ejecuta primero `scripts/dev/seed-reception-demo.sql` si aún no existen el centro y tutor de demostración; a continuación ejecuta manualmente `scripts/dev/seed-reservation-capacity-demo.sql`. No se carga automáticamente, no borra filas y no se debe ejecutar en producción ni en una base compartida.
2. El segundo script crea un grupo propio de fixture con capacidad 3, perros de prueba asociados por claves de `dev_fixture_registry` y fechas operativas F1–F9. Al final imprime la fecha real de cada escenario y la capacidad del grupo; comprueba que la capacidad es 3 antes de interpretar los resultados. Las fechas se fijan en la primera ejecución y el script no las actualiza ni restablece cambios manuales. Usa el nombre del grupo **Reserva Demo Aforo** y los perros indicados en la tabla. El tutor de fixture es `DEMO-REC-01`.
3. Entra como `recepcionista` / `admin1234`. Abre **Nueva reserva** desde el tablero, elige expresamente perro y grupo, y consulta disponibilidad antes de confirmar. Las observaciones de plazas son previas; el alta vuelve a validar capacidad en backend.
4. Comprueba primero las filas de forma solo lectura y los rechazos; después ejecuta una sola vez las altas permitidas y la competencia F9. Las altas modifican deliberadamente la ocupación. El script es repetible sin duplicar filas ni borrar datos, pero no reinicia escenarios alterados; no borres reservas ni cambies las fechas para repetir. Para otra ejecución destructiva o un reinicio hace falta una decisión explícita.
5. F10 (día cerrado) no aplica: no existe calendario de cierres ni de días no operativos en el esquema; solo se aprobó que el centro no opera en domingo.

| Escenario | Fecha real | Capacidad | Reservas precargadas | Plazas esperadas (mañana/tarde) | Perro / acción | Resultado esperado |
|---|---|---:|---|---:|---|---|
| F1 — Centro vacío | Consultar salida del script | 3 | Ninguna | 3 / 3 | `F1-Perro`; alta de día completo (una vez) | Debe crearse una reserva confirmada; después quedan 2 / 2. |
| F2 — Mañana completa | Consultar salida del script | 3 | 3 mañana | 0 / 3 | Rechazo de mañana y día completo; luego otro perro para tarde | `CAPACITY_FULL` para mañana/día completo; tarde consume solo tarde. |
| F3 — Tarde completa | Consultar salida del script | 3 | 3 tarde | 3 / 0 | Rechazo de tarde y día completo; otro perro para mañana | `CAPACITY_FULL` para tarde/día completo; mañana consume solo mañana. |
| F4 — Día completo | Consultar salida del script | 3 | 3 día completo | 0 / 0 | Intentar cualquier modalidad con un perro sin reserva ese día | Se rechazan todas por aforo. |
| F5 — Ocupación mixta | Consultar salida del script | 3 | 1 día completo, 1 mañana, 1 tarde | 1 / 1 | Intentar día completo con un perro sin reserva | Debe caber en ambas y dejarlas a 0 / 0. |
| F6 — Canceladas | Consultar salida del script | 3 | 1 activa de día completo, 2 canceladas | 2 / 2 | Consultar disponibilidad; no reservar con perros precargados | Canceladas no cuentan; la activa sí ocupa ambas franjas. |
| F7 — Duplicado | Consultar salida del script | 3 | 1 mañana activa | 2 / 3 | `F7-Duplicado`, reservar con otra modalidad | `409 DUPLICATE_RESERVATION`, aunque quede aforo. |
| F8 — Re-reserva | Consultar salida del script | 3 | 1 tarde cancelada | 3 / 3 | `F8-ReReserva`, reservar una vez | Alta nueva confirmada; la cancelada permanece en histórico. |
| F9 — Última plaza/concurrencia | Consultar salida del script | 3 | 2 mañana activas | 1 / 3 | Competir con `F9-Competidor-1` y `F9-Competidor-2` | Exactamente una alta; la otra recibe conflicto y ocupación final 3 / 3 para mañana. |

## Entrega 7: consulta de Mis perros para tutor

- **Plan aplicado (aprobado por el usuario):** se reutilizan las tablas existentes `USUARIOS`, `tutor`, `perro`, `alergia` y `medicacion`; la relación es explícita mediante `USUARIOS.tutor_id`, nullable y única. La migración V10 no asocia usuarios existentes ni busca coincidencias por nombre, email o DNI. La asociación de cuentas reales debe verificarse y establecerse explícitamente por el personal autorizado.
- El login consulta `GET /api/users/me` para obtener identidad y rol; ya no consulta el listado de usuarios. `GET /api/users` y `/api/users/{id}` quedan restringidos a Admin. El rol Tutor entra directamente en **Mis perros**; las rutas de recepción conservan su pantalla y están limitadas a Recepcionista, Admin y Gerente.
- El API de lectura es `GET /api/tutor/mis-perros?page=0&size=50` y `GET /api/tutor/mis-perros/{id}`. El tutor y el centro se resuelven desde la cuenta autenticada; listado, ficha y foto filtran por tutor y centro. Un identificador ajeno responde como no encontrado. El tamaño de página máximo es 100.
- El listado devuelve solo identificador, nombre, raza, tamaño y disponibilidad de foto. La ficha devuelve nombre, raza, tamaño, nacimiento y alimentación de solo lectura, además de alergias, medicación y autorizaciones aplicables. El temperamento no se expone al tutor porque es información interna de organización de grupos. No hay peso ni campos estructurados de frecuencia o vigencia; no se indican tratamientos activos/finalizados ni dosis administradas. Las listas vacías se presentan como ausencia de registros, no como afirmaciones clínicas.
- **Política de campos compartidos:** `perro.pautas_alimentacion` la gestiona el centro y el tutor puede consultarla; `perro.temperamento` es interno y solo se expone a los usuarios operativos. No se deben guardar notas privadas, incompatibilidades ni evaluaciones internas en estos campos. El DTO del portal no incluye incompatibilidades, notas, incidencias, centro, tutor ni datos de usuarios.
- `GET /api/tutor/mis-perros/{id}/foto` autoriza de nuevo el acceso al perro y solo sirve nombres de archivo de imagen desde almacenamiento privado fuera de recursos públicos. La ubicación predeterminada es `${user.home}/.cd2026mnd1g1/dog-photos` y se puede sobrescribir mediante `DOG_PHOTOS_DIR`. No acepta ni descarga URLs remotas; no devuelve rutas internas. Si falta el archivo o falla su lectura, la interfaz muestra un avatar neutro.
- Si una cuenta Tutor no tiene vínculo, se responde con `409 TUTOR_ACCOUNT_NOT_LINKED` y la interfaz muestra una incidencia de configuración diferente de la lista vacía. Una incoherencia cuenta/tutor/centro se rechaza y registra técnicamente sin seleccionar otra ficha.

### Fixture local y recorrido manual

1. En HSQLDB local (perfil `p`), ejecuta primero `scripts/dev/seed-reception-demo.sql` si aún no existen centro y cuentas base; después ejecuta manualmente `scripts/dev/seed-tutor-portal-demo.sql`. El script es idempotente por claves estables de fixture, no borra filas y no se ejecuta al arrancar. No usar en producción ni en una base compartida.
2. El script crea `portal-a`, `portal-b`, `portal-c` y `portal-d` con rol Tutor. Para no tocar contraseñas existentes, cada cuenta nueva reutiliza el hash BCrypt ya sembrado del usuario `tutor`; para la prueba local, la contraseña es `admin1234`. A y B tienen ficha asociada; C está asociado sin perros; D no tiene ficha asociada. Las fichas se enlazan mediante DNI estable del fixture, nunca por email/nombre.
3. Entra con `portal-a / admin1234`: deben aparecer **Luna** y **Milo**; Luna tiene foto, datos compartidos, alergia y una pauta de medicación. Milo no tiene registros opcionales. Entra con `portal-b / admin1234`: solo aparece su propia Luna. `portal-c / admin1234` muestra exactamente “Todavía no tienes perros registrados”. `portal-d / admin1234` muestra el mensaje de configuración, no la lista vacía.
4. La incompatibilidad ficticia entre los perros de A es interna: no debe aparecer en listado, ficha ni JSON. Abre Luna, comprueba los datos permitidos y vuelve al listado. Recarga directamente `/mis-perros/{id}` y prueba que el perro B no se puede consultar desde A.
5. Para servir la foto de fixture, configura `DOG_PHOTOS_DIR` apuntando a `scripts/dev/private-dog-photos` antes de iniciar el backend. El registro apunta a `portal-dog-a1.png`; Milo no tiene foto. Sin esa variable, la subida y consulta usan el almacenamiento privado predeterminado en el directorio de usuario.
6. Para vincular una cuenta real existente, primero verifica la identidad de la cuenta y la ficha de tutor con el procedimiento administrativo del centro; después asigna explícitamente su `tutor_id` en `USUARIOS`. La migración y el portal no realizan ese backfill. No vincules por coincidencia de email, nombre ni DNI.

### Cuentas de tutor para datos locales existentes

- Ejecuta manualmente `scripts/dev/seed-tutor-user-accounts.sql` en la BD HSQLDB local (perfil `p`). Crea una cuenta propia por ficha de tutor que aún no tenga vínculo: el usuario y el email de acceso son el email de la ficha; el centro, nombre, apellidos y DNI se copian de esa ficha. Las cuentas nuevas tienen rol Tutor y se vinculan por `tutor_id`, no por una búsqueda de coincidencias.
- Para esta BD local, las cuentas nuevas reutilizan el hash BCrypt de `tutor`; la contraseña inicial es `admin1234`. No se cambian ni se eliminan las cuentas demo `admin`, `recepcionista` y `tutor`. El usuario demo `tutor` permanece separado de las cuentas individuales.
- Si una ficha no tiene perros, el script no reasigna perros existentes. Para los datos actuales crea únicamente `Perro demo de Vanessa` (tamaño mediano, sin datos clínicos), ya que Vanessa es la única ficha sin perro. El registro auxiliar mantiene la carga repetible.
- El script solo está destinado a desarrollo local; no es una migración ni debe ejecutarse en producción. Su consulta final permite comprobar que cada tutor tiene cuenta y al menos un perro, y que las cuentas demo conservan sus roles.

### Comprobaciones de la entrega

- Prueba de integración añadida en `cd2026mnd1g1-boot/src/test/java/com/campusdual/cd2026mnd1g1/TutorPortalControllerITTest.java`: autenticación/rol, identidad, aislamiento por tutor, DTO sin campos internos/peso/URL, lista vacía frente a cuenta sin vínculo, acceso a perro ajeno y consulta de foto ajena. Sus datos se crean dentro de la base de pruebas y no dependen de fixtures manuales.
- Comprobaciones ejecutadas: `mvn test-compile` y `mvn -pl cd2026mnd1g1-boot -am test` desde la raíz finalizaron correctamente; la suite backend ejecutó 43 pruebas, con 0 fallos y 0 errores. También pasó `mvn -pl cd2026mnd1g1-boot -am '-Dtest=ReceptionReservationControllerITTest' '-Dsurefire.failIfNoSpecifiedTests=false' test` (18 pruebas) y `npm run build` desde `cd2026mnd1g1-frontend`. Una ejecución previa de la suite completa falló de forma aislada en la prueba concurrente de salidas; tanto la clase focalizada como una repetición completa posterior pasaron. El build Angular terminó correctamente con advertencias existentes de presupuesto SCSS.
- No existe automatización E2E de navegador para login, navegación, error/fallback de imagen ni cierre de sesión entre cuentas; esos recorridos quedan como pasos manuales reproducibles.

## Consulta de perros de hoy para cuidadores

- **Plan aplicado:** el cuidador responsable se asigna una vez al grupo mediante `grupo.cuidador_id`. No se añade una tabla separada ni planificación de turnos. V13 crea la relación, el índice operativo y el rol `CUIDADOR`; no modifica migraciones aplicadas.
- “Hoy” usa `Europe/Madrid`. Una reserva aparece únicamente si pertenece a un grupo del cuidador autenticado, está `EN_CURSO`, tiene una entrada registrada hoy y todavía no tiene salida.
- El listado devuelve identificador de reserva y perro, nombre, raza, tamaño, foto disponible, hora de entrada, estado de estancia y grupo. El detalle añade nacimiento, alimentación, temperamento, alergias, pautas de medicación e incompatibilidades internas.
- La ficha completa añade nombre y teléfono del tutor asociado. No expone DNI, email ni datos de otros tutores. Las pautas de medicación muestran su procedencia (tutor o centro), pero no se presentan como autorizadas ni administradas; el esquema no tiene vigencia ni estado activo/finalizado.
- No existe un modelo de notas internas de cuidado. La ficha no inventa notas ni alertas clínicas; las incompatibilidades son registros explícitos existentes y se muestran por nombre y motivo.
- No se muestran tutor, datos personales de usuarios, incidencias, registros diarios ni datos de otras reservas. Las pautas de medicación son únicamente información registrada; no representan dosis administradas.
- Las fotos siguen almacenadas en el directorio privado existente y solo se sirven si la reserva activa pertenece al cuidador. Esta entrega no permite subir, sustituir ni eliminar fotos.
- Para datos locales, ejecuta manualmente `scripts/dev/seed-reception-demo.sql` y después `scripts/dev/seed-caregiver-portal-demo.sql`. Crea cuentas `cuidador-a` a `cuidador-d` con la contraseña demo existente `admin1234`, sin cambiar contraseñas existentes.
- Escenarios: A tiene dos perros activos en su grupo, B tiene uno distinto, C no tiene grupos asignados y recibe lista vacía, D representa un cuidador sin asignación válida según los datos de fixture. Manipular el ID de reserva ajeno debe devolver `404`.

### Recuperación de una ejecución fallida de V13

- V13 fue corregida para comprobar si la columna, la FK, el índice y el rol ya existen. No se debe editar una migración que haya terminado con `success=true`; en una ejecución fallida solo se elimina la fila fallida y se inicia nuevamente la aplicación.
- La base persistente local ya fue corregida retirando únicamente `flyway_schema_history` con `installed_rank=13`, `version=13` y `success=false`. La columna `grupo.cuidador_id`, la FK y el índice existentes se conservan; V13 Java los reconocerá al próximo arranque sin duplicarlos.
- No se utilizó `flyway repair` ni se borraron tablas, perros, reservas, usuarios o grupos.

## Registro diario del cuidador

- Se reutiliza `registro_diario`, vinculado a una reserva y al usuario cuidador autenticado. Permite varios registros por estancia y usa los tipos `COMIDA`, `PASEO`, `JUEGO`, `DESCANSO` y `OTRO`.
- El tipo es obligatorio. Las observaciones son opcionales, aceptan hasta 2000 caracteres y una cadena vacía se guarda como ausencia de observaciones.
- Los endpoints son `POST` y `GET /api/cuidador/mis-perros-hoy/{reservationId}/registros-diarios`. Solo se permite la reserva asignada al cuidador para hoy, en estado `EN_CURSO`, con entrada y sin salida.
- La hora se obtiene del servidor en `Europe/Madrid`. No se crean incidencias, resúmenes, notificaciones ni registros de administración de medicación.
- El formulario de la ficha permite registrar un cuidado y consultar el historial interno. Cancelar no guarda; el envío conserva el formulario ante errores y bloquea envíos simultáneos.

## Resumen diario publicado para el tutor

- V14 amplía `resumen_diario` con autor cuidador, centro, estado `PUBLICADO` y fecha de publicación. Conserva `reserva_id`, `destinatario=TUTOR`, `texto_ia` y `generado_en`.
- Solo el cuidador asignado hoy puede publicar mediante `POST /api/cuidador/mis-perros-hoy/{reservationId}/resumen`. El texto es obligatorio y tiene máximo 4000 caracteres.
- Existe un único resumen publicado por reserva/destinatario. No hay borrador ni edición posterior en esta entrega. Repetir la publicación devuelve `409`.
- `GET` devuelve el resumen publicado o una respuesta vacía si aún no existe. El contenido se redacta manualmente a partir de información autorizada; no incluye incompatibilidades, incidencias, notas internas ni administración de medicación.
- No se envían notificaciones externas. La consulta del tutor y el contador in-app se describen en la Entrega 21. Publicar no modifica registros diarios, reservas, llegadas, salidas, fichas ni aforo.

## Entrega 21: consulta de resúmenes diarios para tutor

- **Plan aplicado (aprobado por el usuario el 28/11/2026):** el tutor consulta el histórico de resúmenes publicados de sus perros, ordenado por fecha de reserva descendente. Solo se exponen registros con `destinatario=TUTOR` y `estado=PUBLICADO`; la consulta nunca permite crear, cambiar ni publicar resúmenes.
- `resumen_diario` se vincula a la reserva y conserva el contenido `texto_ia`; la fecha visible procede de `reserva.fecha`. V14 añadió autor, centro, estado y fecha de publicación, y migró registros históricos sin estado a `PUBLICADO`. El modelo de cuidador actual no implementa borradores, por lo que no se inventa ni precarga el estado `BORRADOR`; cualquier fila que no tenga estado `PUBLICADO` queda excluida.
- El acceso cuenta → tutor procede de `USUARIOS.tutor_id`, y `perro.tutor_id` vincula cada perro a un único tutor. No existe relación de varios tutores por perro en el modelo; las lecturas independientes entre varios tutores no aplican sin un cambio de propiedad fuera de alcance.
- V20 crea `resumen_diario_lectura`, con una marca única por resumen y tutor. `POST /api/tutor/mis-perros/{dogId}/resumenes/{summaryId}/lectura` es idempotente y se ejecuta al abrir el detalle. El detalle se consulta por separado; no altera el resumen publicado.
- `GET /api/tutor/mis-perros/{dogId}/resumenes` lista fecha, perro, estado y marca de lectura; `GET /api/tutor/mis-perros/{dogId}/resumenes/{summaryId}` devuelve además el texto y fecha de publicación. `GET /api/tutor/notificaciones/contador` calcula en el backend los resúmenes publicados no vistos del tutor autenticado. No acepta tutor/centro/contador desde el cliente ni incorpora incidencias, lista desplegable, email, SMS o push.
- Los cuatro endpoints requieren rol Tutor y una cuenta vinculada. Perro/resumen ajenos o no publicados se muestran como no encontrados. El vínculo y el centro se derivan de la sesión y se verifican en cada consulta/lectura. Una cuenta sin vínculo conserva el error de configuración existente.
- Para datos ficticios locales, aplica las migraciones y carga `scripts/dev/seed-reception-demo.sql` si aún faltan el centro y la cuenta base; después ejecuta `scripts/dev/seed-tutor-portal-demo.sql` y `scripts/dev/seed-tutor-daily-summaries-demo.sql`, solo en HSQLDB local. El último añade un perro demo para `portal-a`, dos resúmenes (uno visto y otro nuevo), un resumen propio de `portal-b` y un perro sin resúmenes para `portal-c`; no precarga estados inexistentes ni borra o restablece filas. Las cuentas usan la contraseña local existente `admin1234`. No ejecutar en PostgreSQL compartido ni producción.
- Comprobación manual: entra como `portal-a / admin1234`; la campanilla debe indicar una novedad, abre **Resúmenes diarios** en **Perro Demo Resúmenes E21** y comprueba fechas y contenido. Al abrir el no visto, el contador debe bajar a cero y el resumen quedar como visto. El otro resumen ya figura visto. `portal-c` muestra un perro con lista vacía y sin badge; `portal-b` solo debe ver sus propios resúmenes/contador. Intenta acceder con `portal-a` a un ID de `portal-b`: debe responder como no encontrado. Estos son pasos reproducibles, no una prueba manual ejecutada.
- La integración automatizada cubre orden, estado vacío, exclusión de registros no publicados, detalle, lectura idempotente, actualización del contador, cuenta sin vínculo, sesión, rol y aislamiento de perro/resumen. La cardinalidad del modelo impide preparar el escenario de un perro compartido por varios tutores. No hay automatización E2E de navegador para esta entrega.
- Verificado: `mvn -q -pl cd2026mnd1g1-boot -am test-compile`, la prueba focalizada `mvn -q -pl cd2026mnd1g1-boot -am '-Dtest=TutorPortalControllerITTest' '-Dsurefire.failIfNoSpecifiedTests=false' test` (8 pruebas, 0 fallos/errores), `npm run build` en `cd2026mnd1g1-frontend`, parseo de `openapi-copilot.yaml` con `js-yaml` y `git diff --check`. El build Angular informa el presupuesto del bundle inicial y presupuestos SCSS existentes. No se ejecutó el fixture local ni se probó manualmente el navegador.

## Entrega 22: avisos de incidencias para tutor

- **Plan aplicado (aprobado por el usuario el 28/11/2026):** se conserva el historial de resúmenes de la Entrega 21 y se añade un listado in-app conjunto con avisos de incidencias. Se muestran elementos leídos y no leídos, ordenados por fecha descendente. La configuración de protocolo se añadió en la Entrega 23.
- `incidencia` conserva gravedad `LEVE`, `MODERADA` o `GRAVE`, descripción de hasta 2000 caracteres, fecha/hora, usuario creador y referencia a reserva o cita. El perro se deriva de esa relación y se verifica su tutor y centro. No hay categoría, estado de seguimiento, resolución ni historial de cambios; por tanto, el portal no inventa esos campos y muestra el tipo genérico «Incidencia».
- V21 introdujo preferencias por gravedad en `tutor`, que V22 migra a `perro` para configurar cada ficha individualmente. Cada incidencia guarda la opción vigente al registrarse; el listado y el contador solo incluyen incidencias cuyo snapshot es `NOTIFICACION`. Las incidencias existentes conservan el valor migrado y un cambio posterior del protocolo no las altera.
- V21 crea `incidencia_lectura`, única por incidencia y tutor. `POST /api/tutor/avisos/incidencias/{incidentId}/lectura` registra la lectura de forma idempotente y `GET /api/tutor/avisos/incidencias/{incidentId}` entrega el detalle solo si la incidencia sigue siendo notificable para ese tutor. Un aviso ajeno o filtrado por preferencia responde como no encontrado.
- `GET /api/tutor/notificaciones` devuelve resúmenes publicados de perros propios y avisos comunicables de incidencias, incluidos los ya leídos. `GET /api/tutor/notificaciones/contador` suma resúmenes no vistos y avisos no leídos según el snapshot de cada incidencia. La campanilla enlaza al listado; los resúmenes conservan su detalle y marca de lectura anteriores. No se reutiliza la tabla genérica `notificacion`, que no tiene vínculo con la incidencia ni uso en el código actual.
- Las operaciones requieren rol Tutor y cuenta vinculada. No aceptan tutor, perro, estado ni preferencia desde el cliente. Listado, detalle, lectura y contador derivan el tutor de la sesión y filtran por sus perros/centro. No se modifican incidencias, resúmenes, reservas, fichas, entradas, salidas ni aforo.
- Para datos ficticios locales, después de las migraciones carga `scripts/dev/seed-reception-demo.sql`, `scripts/dev/seed-tutor-portal-demo.sql`, `scripts/dev/seed-tutor-daily-summaries-demo.sql`, `scripts/dev/seed-caregiver-portal-demo.sql` y finalmente `scripts/dev/seed-tutor-incidents-demo.sql`, solo en HSQLDB local. El último añade incidencias de las tres gravedades para `portal-a`, una marcada leída, y una incidencia de `portal-b` para comprobar aislamiento. El snapshot se toma del protocolo del perro en el momento de crear cada incidencia; `portal-c` conserva el caso sin notificaciones. No borra ni sobrescribe filas; no ejecutar en PostgreSQL compartido ni producción.
- Comprobación manual: entra como `portal-a / admin1234`; la campanilla debe mostrar 3 novedades si aún no se han leído los fixtures de E21/E22. Abre **Notificaciones**: debe aparecer un resumen y tres incidencias con sus gravedades; el resumen y la incidencia leve figuran leídos y las otras dos incidencias no leídas. Abre la incidencia grave y verifica descripción, gravedad y que el contador baja en uno; vuelve al listado y comprueba su lectura. `portal-b` solo debe ver sus propios elementos, incluida su incidencia; `portal-c` debe ver el estado vacío. Estos pasos son manuales y no se declaran ejecutados.
- La integración cubre valores persistidos por defecto, filtrado al cambiar una preferencia en la base aislada de test, mezcla y orden del listado, detalle, aislamiento, lectura idempotente y actualización del contador mixto. La prueba focalizada ejecutada terminó con 10 pruebas y 0 fallos/errores. El build Angular terminó correctamente con advertencias de presupuesto del bundle y SCSS. No se ejecutó el fixture ni una prueba E2E/manual de navegador.

## Entrega 23: configurar el protocolo de incidencias por perro

- **Plan aplicado (aprobado por el usuario):** se configura el protocolo en la ficha individual del perro. V22 migra a `perro` las preferencias históricas de `tutor`, añade el snapshot `incidencia.preferencia_notificacion` y elimina las columnas de preferencias de `tutor`. El tutor autenticado obtiene el perro de su vínculo; no se aceptan IDs de tutor ni campos de auditoría desde el cliente.
- Las preferencias obligatorias por gravedad son `mildIncidentPreference`, `moderateIncidentPreference` y `severeIncidentPreference`. Solo admiten `NOTIFICACION`, `NADA` y `LLAMADA`; los controles de creación proponen `NOTIFICACION` para las tres. La ficha de lectura devuelve los tres valores sin controles de edición. Editar conserva control de concurrencia con `ETag`/`If-Match` y actualiza la auditoría existente del perro (`actualizado_por_usuario_id` y `actualizado_en`).
- Cada incidencia nueva captura la opción del perro que corresponde a su gravedad. El listado, el detalle, la lectura y la campanilla de E22 respetan ese snapshot: `NOTIFICACION` se muestra y cuenta; `NADA` y `LLAMADA` no generan aviso al tutor. Cambiar la ficha afecta a nuevas incidencias, no a las ya registradas.
- `LLAMADA` solo almacena la preferencia. No inicia una llamada ni genera un aviso interno a recepción: el flujo interno no está preparado y queda pendiente. No se envían emails, SMS ni push. La configuración no cambia incidencias, resúmenes, reservas, entradas, salidas ni aforo.
- Solo cuentas con rol Tutor y vínculo válido pueden listar, consultar, crear o editar sus perros. Los perros ajenos se responden como no encontrados. Sin sesión se responde `401`, otros roles reciben `403` y una cuenta sin vínculo conserva el error de configuración. Opciones nulas o fuera del enum se rechazan antes de persistir la ficha.
- Para los pasos manuales, usa HSQLDB local: ejecuta en orden los fixtures indicados en E22. Para probar creación desde cero, entra como `portal-c / admin1234`, crea una ficha y confirma que las tres preferencias aparecen inicialmente como `NOTIFICACION`; personaliza una opción y guarda. Para probar consulta, abre la ficha guardada y verifica que las preferencias se muestran en lectura. Como `portal-a / admin1234`, edita un perro con preferencias distintas por gravedad y guarda; vuelve a consultar y confirma los tres valores. Como `portal-b`, comprueba que los perros de `portal-a` no son visibles. No precargues el perro que `portal-c` debe crear manualmente.
- Para verificar el filtrado de incidencias, configura el perro asociado a la reserva demo de `portal-a` antes de ejecutar por primera vez `seed-tutor-incidents-demo.sql`; al insertarse cada fixture se captura su opción actual. Después consulta **Notificaciones** y la campanilla: solo aparecen y cuentan snapshots `NOTIFICACION`. Una incidencia ya creada conserva su snapshot si se cambia después el protocolo. El fixture es repetible, local, no borra filas y no sobrescribe protocolos ni snapshots existentes. No ejecutar scripts `scripts/dev` en PostgreSQL compartido o producción.
- Casos reproducibles de validación: opción no aprobada o gravedad omitida (rechazo sin alta parcial), intento de modificar un perro ajeno (no encontrado), cambios concurrentes (conflicto de `If-Match`), y cambio de protocolo seguido de una nueva incidencia (solo la nueva usa la opción actualizada). Estos son pasos manuales propuestos; no implican que se hayan ejecutado en navegador ni contra el fixture local.
- Las pruebas automatizadas de integración verifican valores personalizados y por defecto, alta/consulta/edición, rechazo de opción inválida, aislamiento, snapshot y filtrado/contador de avisos. No hay automatización E2E del navegador ni flujo interno de recepción para `LLAMADA`.
- Verificado: `mvn test-compile -q`; `mvn -pl cd2026mnd1g1-boot -am '-Dtest=TutorPortalControllerITTest,CaregiverPortalControllerITTest' '-Dsurefire.failIfNoSpecifiedTests=false' test` (13 pruebas, 0 fallos/errores); `npm run build` en `cd2026mnd1g1-frontend`; parseo de `openapi-copilot.yaml` con `js-yaml`; `git diff --check`. El build Angular terminó con advertencias de presupuesto existentes/de estilos, incluida la hoja SCSS de la ficha. No se ejecutó el fixture local ni se hizo una prueba manual de navegador.

## Incidencias internas del cuidador

- Se reutiliza `incidencia`, vinculada a la reserva y al usuario cuidador. Permite varias incidencias por estancia y conserva gravedad `LEVE`, `MODERADA` o `GRAVE`, descripción y hora.
- Los endpoints son `POST` y `GET /api/cuidador/mis-perros-hoy/{reservationId}/incidencias`. Solo admiten reservas asignadas al cuidador hoy, en estado `EN_CURSO`, con entrada y sin salida.
- No existen tipos adicionales, estados de revisión, comunicación al tutor, fotos ni edición/borrado. Registrar una incidencia no modifica el resumen diario ni envía notificaciones.

## Alimentación y comportamiento en recepción

- **Plan aplicado (alcance aprobado por el usuario):** recepción, administración y gerencia pueden introducir y editar las pautas de alimentación y el comportamiento en la misma ficha de `perro`. Se reutilizan las columnas existentes; no se añade una migración ni se crea un registro paralelo.
- El detalle interno permite consultar y editar ambos campos, con un máximo de 1000 caracteres. En una actualización versionada (`If-Match`/`ETag`), los campos omitidos o nulos se conservan; se vacían con el valor vacío o las marcas `clearFeedingInstructions` y `clearTemperament`. El ETag incluye ambos valores para detectar cambios concurrentes.
- El comportamiento sigue siendo interno y no se devuelve en las respuestas del portal tutor. El tutor puede consultar la alimentación, pero no modificarla; los permisos de las rutas internas no cambian.
- Comprobación manual: como usuario de recepción, crea un perro e introduce ambos campos; abre la ficha, edita y guarda los valores; vuelve a editar y vacía uno de ellos. Comprueba en una cuenta tutor que la alimentación aparece solo como lectura y el comportamiento no se muestra.

## Consulta de solicitudes de peluquería en recepción

- **Plan aplicado (aprobado por el usuario):** consulta paginada de solo lectura, filtros de origen/estado/fecha y detalle. La solicitud se asocia a un perro y a uno o varios servicios; la hora solicitada es opcional para conservar solicitudes heredadas. V15 añade esos campos sin editar migraciones existentes ni inferir valores para registros previos.
- El origen se deriva del centro asociado al perro: `PROPIA` se presenta como **Interna** y `CLIENTE` como **B2B**. Para ser visible, la solicitud debe tener perro, al menos un servicio del centro autenticado y una relación coherente entre el centro de la solicitud y el centro del perro. Las solicitudes antiguas incompletas o inconsistentes no se muestran; el detalle responde como no encontrado.
- Los estados reales son `SOLICITADA` (solicitada), `CONFIRMADA` (confirmada), `COMPLETADA` (completada) y `CANCELADA` (cancelada). No existe `RECHAZADA`; no se agrega ni se interpreta un estado nuevo. La consulta no asigna peluquero ni muestra modalidad, y no modifica citas ni solicitudes.
- `GET /api/recepcion/solicitudes-peluqueria` lista resultados; admite `origin`, `status`, `from`, `to`, `page` y `size`. Ordena por fecha solicitada descendente e identificador descendente. `GET /api/recepcion/solicitudes-peluqueria/{id}` devuelve el detalle. Ambos endpoints autorizan Recepcionista, Admin y Gerente y derivan el centro del usuario de la sesión.
- En desarrollo local ejecuta primero `scripts/dev/seed-reception-demo.sql` y después `scripts/dev/seed-grooming-requests-demo.sql`. El segundo es manual e idempotente por claves de fixture y por registros existentes, no borra ni sobrescribe registros, y no debe usarse en producción ni en una base compartida. Crea a Luna (interna, solicitada y confirmada), a Rizo (B2B, completada y cancelada), todos con el servicio demo repetido, y a Lola para un centro de peluquería ajeno. Las solicitudes internas usan fechas relativas a `CURRENT_DATE` (+1 y +2 días); B2B usa +3 y +4. La cuenta disponible es `recepcionista` (contraseña local preexistente `admin1234`); el fixture no cambia contraseñas.
- Comprobación manual: inicia sesión como `recepcionista`, entra desde el tablero en **Solicitudes de peluquería**, aplica filtros por origen, estado y rango de fechas, abre un detalle y vuelve al listado. Comprueba tutor/guardería, servicios y observaciones. Consulta un rango de fechas sin registros para el mensaje vacío. El listado de Lola no debe aparecer y su detalle no debe ser accesible cambiando el ID. Solo se puede consultar; no hay controles para confirmar, rechazar, asignar, reprogramar o cancelar.
- Pruebas automatizadas: `ReceptionGroomingRequestControllerITTest` cubre acceso sin sesión, denegación a tutor, listado ordenado, filtros, detalle, solicitudes incompletas, fecha inválida y aislamiento de otro centro. Esta entrega no añade automatización E2E de navegador.
- Validación ejecutada: `mvn -pl cd2026mnd1g1-boot -am '-Dtest=ReceptionGroomingRequestControllerITTest,ReceptionReservationControllerITTest' '-Dsurefire.failIfNoSpecifiedTests=false' test` terminó correctamente (24 pruebas, 0 fallos); `npm run build` terminó correctamente con advertencias de presupuesto de bundle/SCSS; OpenAPI se validó con `js-yaml` y `git diff --check` no detectó errores.

## Consulta de citas de peluquería en recepción

- La pantalla **Citas de peluquería** consulta `cita_peluqueria` y `cita_servicio`, no `solicitud_peluqueria`. Las solicitudes se mantienen como un recurso de consulta independiente; una solicitud todavía no constituye una cita programada.
- `GET /api/recepcion/citas-peluqueria` y `GET /api/recepcion/citas-peluqueria/{id}` exponen citas persistidas dentro del centro del usuario de recepción autenticado. La fecha/hora proviene de `cita_peluqueria.inicio`; perro y servicios se leen de sus relaciones; estado, duración y lugar usan los campos reales del esquema. El origen se determina por el tipo de centro del perro (`PROPIA` = Interna, `CLIENTE` = B2B).
- La búsqueda admite origen, estado y rango inclusivo de fechas, ordenando por inicio ascendente e identificador ascendente. El peluquero y los servicios deben pertenecer al centro del servicio. Una solicitud asociada es opcional: si su perro o centro no coincide, la cita sigue visible por sus relaciones propias, pero no se exponen las observaciones de esa solicitud. Las consultas son de solo lectura y no aceptan centro desde el navegador.
- `scripts/dev/seed-grooming-requests-demo.sql` añade de forma idempotente tres citas para el 25/11/2026: dos internas (Luna y Bruno) y una B2B (Rizo), con horas, estados y modalidades diferentes. Ejecuta primero `scripts/dev/seed-reception-demo.sql` y después este fixture, solo sobre HSQLDB local/desarrollo; no borra ni modifica datos existentes. Si el fixture ya se había cargado, vuelve a ejecutarlo para añadir las citas nuevas.
- Prueba manual: accede como `recepcionista` a **Citas de peluquería**, filtra por 25/11/2026, origen y estado, abre detalles y verifica que aparecen las tres citas demo. Comprueba también el registro anterior vinculado a una solicitud incoherente: la cita debe aparecer, pero sus observaciones no. No se incluyen acciones de confirmación, rechazo, asignación, reprogramación o cancelación.

## Decisión de solicitudes de peluquería en recepción

- **Plan aplicado (aprobado por el usuario):** se mantiene la consulta de solicitudes y se añaden únicamente las transiciones `SOLICITADA → CONFIRMADA` y `SOLICITADA → RECHAZADA`. Se conservan permisos de `RECEPCIONISTA`, `ADMIN` y `GERENTE` del flujo de consulta. No hay motivo de rechazo en el modelo; las observaciones existentes no se reutilizan como motivo. No se crean citas ni se asignan peluqueros.
- La migración `V16__allow_rejected_grooming_requests.sql` amplía el `CHECK` de estado de `solicitud_peluqueria`; no modifica migraciones aplicadas ni añade columnas. Se separan los enums de estados de solicitud y cita para que `RECHAZADA` no pase a ser válido para una cita.
- `POST /api/recepcion/solicitudes-peluqueria/{id}/confirmar` y `/rechazar` derivan el centro de la identidad autenticada, no aceptan cuerpo con campos de dominio y devuelven el detalle actualizado. Solo se permite actuar sobre solicitudes visibles y pendientes; la fila se bloquea durante la transición y una repetición devuelve `409 GROOMING_REQUEST_NOT_PENDING`. Las solicitudes de otro centro responden como no encontradas.
- La interfaz dispone de **Solicitudes de peluquería**, filtros por origen/estado/fecha, detalle, confirmación en pantalla, estado de envío y errores. Las acciones solo aparecen para `SOLICITADA`; después de persistirse, se muestra el nuevo estado. Las rutas de citas permanecen separadas.
- Para pruebas manuales locales, ejecutar `scripts/dev/seed-reception-demo.sql` y después `scripts/dev/seed-grooming-requests-demo.sql`. El fixture deja una solicitud interna y una B2B pendientes para decidir, además de solicitudes gestionadas para probar que no admiten una segunda acción. No ejecutar en producción ni en una base compartida; la carga es repetible y no borra registros.
- Comprobación manual: acceder como `recepcionista`, abrir las solicitudes internas y B2B pendientes, confirmar una y rechazar la otra; volver a abrir cada detalle y verificar el estado. Reintentar una decisión debe mostrar conflicto y no cambiar ni duplicar datos. Confirmadas, rechazadas, canceladas o completadas no deben ofrecer acciones. También se deben verificar una sesión caducada y el acceso denegado desde un tutor.

## Entrega 17: crear cita interna de peluquería desde recepción

- **Plan aplicado (aprobado por el usuario el 28/11/2026):** se reutilizan `cita_peluqueria`, `cita_servicio`, `perro` y `servicio_peluqueria`. La migración V17 permite una cita sin peluquero ni lugar, añade observaciones y registra la cuenta creadora en `USUARIOS`; el centro se deriva del perro. No se editan migraciones aplicadas.
- La creación es directa y solo está permitida a Recepcionista. El perro debe pertenecer al centro `PROPIA` autenticado; el servicio debe estar activo y pertenecer al mismo centro. El centro, la persona creadora y el estado no se reciben del navegador. La cita queda `PENDIENTE_ASIGNACION`; no se asigna peluquero ni modalidad/lugar.
- Perro, servicio, fecha y hora son obligatorios. Las observaciones son opcionales, con un máximo de 2000 caracteres. La duración se toma de `servicio_peluqueria.duracion_min`. La fecha y hora se validan por formato, pero no se aplica una regla de fecha futura ni se comprueba disponibilidad, ya que el modelo actual no define esa política para las citas.
- El selector de perros consulta datos reales del centro y está paginado/buscable; no incluye perros B2B. El selector de servicios muestra solo servicios activos. La cita creada se guarda junto con su relación a servicio dentro de una transacción y se abre su detalle después de recibir confirmación del servidor. El listado y detalle incluyen el nuevo estado y el lugar sin asignar.
- `POST /api/recepcion/citas-peluqueria` crea la cita; `GET /perros` y `GET /servicios` proveen opciones del formulario. Se mantienen `GET /api/recepcion/citas-peluqueria` y `GET /{id}`. El contrato se documenta en `cd2026mnd1g1-openapi/src/main/resources/openapi-copilot.yaml`.
- Para preparar datos de desarrollo, ejecuta manualmente `scripts/dev/seed-reception-demo.sql`, `scripts/dev/seed-grooming-requests-demo.sql` y `scripts/dev/seed-grooming-appointment-demo.sql`, en ese orden y solo sobre HSQLDB local. El último añade un servicio inactivo y una cuenta `recepcionista-sin-opciones` en un centro propio vacío; usa la contraseña demo preexistente `admin1234`. Reutiliza el perro B2B y servicios/perros internos de los fixtures previos. No precarga citas, no borra datos y no debe ejecutarse en una base compartida ni en producción.
- Comprobación manual reproducible: entra como `recepcionista / admin1234`, abre **Crear cita de peluquería**, selecciona Luna (perro interno), `Baño y secado Demo`, una fecha y una hora, y añade observaciones si quieres. Guarda: el detalle debe mostrar `Pendiente de asignación`, la duración configurada para el servicio y el lugar sin asignar. Vuelve al listado y comprueba la cita; recargar el detalle no vuelve a crearla. Prueba que Rizo B2B y `Servicio inactivo de cita Demo` no aparecen. Entra como `recepcionista-sin-opciones / admin1234` para comprobar los dos estados vacíos. Cancelar el formulario no guarda.
- Las pruebas de integración cubren permisos, campos obligatorios, creación, consulta, relaciones/auditoría, estado inicial, perro B2B, servicio inactivo y que no cambian reservas ni solicitudes. No se afirma que la interfaz se haya probado manualmente. Al cierre se indicarán por separado las compilaciones ejecutadas y las comprobaciones no ejecutadas.

## Entrega 18: consulta de agenda de peluqueros desde recepción

- **Plan aplicado (aprobado por el usuario el 28/11/2026):** se identifican peluqueros como cuentas activas de `USUARIOS` con rol `PELUQUERO`, pertenecientes al centro propio de la recepción autenticada. V18 garantiza la existencia del rol sin modificar el esquema ni migraciones anteriores.
- La agenda consulta un día concreto y muestra únicamente citas ya asignadas al peluquero, ordenadas por fecha/hora. Incluye citas internas y B2B con servicios del centro. Se muestran los estados existentes asignados (`SOLICITADA`, `CONFIRMADA`, `COMPLETADA`, `CANCELADA`); `PENDIENTE_ASIGNACION` no se asocia a ningún peluquero y no aparece.
- No se calculan huecos libres, disponibilidad ni solapamientos. `disponibilidad_peluquero` representa franjas semanales, pero no se interpreta como agenda de citas. La pantalla es de solo lectura y no asigna, reprograma, cancela ni finaliza citas.
- `GET /api/recepcion/peluqueros`, `GET /api/recepcion/peluqueros/{groomerId}/agenda?date=YYYY-MM-DD` y `GET /api/recepcion/peluqueros/{groomerId}/agenda/{appointmentId}` son exclusivos de Recepcionista. El centro procede de la sesión; peluqueros o citas ajenos responden como no encontrados. Tutor y otros roles no tienen acceso.
- Se puede abrir la agenda desde el formulario de creación y desde el detalle de una cita pendiente de asignación. Al volver, el formulario recupera los campos que ya se habían introducido; desde el detalle se vuelve a la cita de origen. Abrir una cita de la agenda conserva peluquero, día y origen para volver a la agenda. El selector, el horario y los detalles usan datos reales.
- No se requieren cambios estructurales. V18 añade únicamente el rol `PELUQUERO` si aún no existe. El contrato manual se documenta en `cd2026mnd1g1-openapi/src/main/resources/openapi-copilot.yaml`.
- Para preparar datos locales, carga primero `scripts/dev/seed-reception-demo.sql`, después `scripts/dev/seed-grooming-requests-demo.sql` y finalmente `scripts/dev/seed-groomer-agenda-demo.sql`, solo en HSQLDB local. El último crea cuentas `agenda-peluquera-a`, `agenda-peluquera-vacia` y `agenda-peluquera-ajena`; comparten la contraseña local ya existente `admin1234`. Añade citas asignadas internas y B2B para mañana (`CURRENT_DATE + 1`) en estados existentes, incluida una cancelada; marca sus observaciones como fixtures para no apropiarse de citas manuales coincidentes. No crea citas pendientes de asignación ni borra o reinicia datos. Para comprobar también una recepción sin peluqueros, carga antes `scripts/dev/seed-grooming-appointment-demo.sql` y utiliza la cuenta `recepcionista-sin-opciones / admin1234`. Ningún fixture debe ejecutarse en una base compartida ni en producción.
- Comprobación manual reproducible: entra como `recepcionista / admin1234`, inicia **Crear cita de peluquería**, completa varios campos y abre **Consultar agenda de peluqueros**. Consulta `Ada Peluquera Demo` para mañana; deben aparecer citas internas y B2B ordenadas, con servicio, duración, modalidad/lugar y estado. Abre un detalle y vuelve a la agenda; vuelve después al formulario y comprueba que los campos siguen. Desde el detalle de una cita pendiente, abre la agenda y vuelve a ese detalle. Consulta `Eva Sin Citas Demo` para comprobar el estado vacío; `Noa Otro Centro Demo` no debe aparecer. Con `recepcionista-sin-opciones`, verifica el selector vacío. La agenda no ofrece acciones de modificación. Estos pasos son manuales y no se declaran ejecutados por la compilación o las pruebas HTTP.
- Las pruebas de integración verifican lista de peluqueros del centro, citas y detalle internos/B2B, orden, estados, agenda vacía, rechazo de peluquero/cita ajenos, roles y ausencia de escrituras. No hay automatización E2E del navegador para la conservación visual del formulario.

## Entrega 19: asignación de peluquero y modalidad desde recepción

- **Plan aplicado (aprobado por el usuario el 28/11/2026):** solo una Recepcionista puede asignar citas pendientes de su centro. Se reutilizan `cita_peluqueria.peluquero_id`, `lugar`, `inicio` y `estado`. `CONFIRMADA` representa la cita asignada; la única transición de esta operación es `PENDIENTE_ASIGNACION → CONFIRMADA`. No se añade el estado `ASIGNADA` ni se permiten reasignaciones.
- Las modalidades existentes son `EN_INSTALACIONES` y `DESPLAZADO`, guardadas en `lugar`. La fecha y hora propuestas aparecen precargadas y pueden confirmarse o ajustarse; la duración no cambia. No se aplican reglas de fecha futura, disponibilidad ni solapamientos.
- La lista existente permite filtrar con `GET /api/recepcion/citas-peluqueria?status=PENDIENTE_ASIGNACION`; se conserva el detalle `GET /api/recepcion/citas-peluqueria/{id}`. `POST /api/recepcion/citas-peluqueria/{id}/asignacion` acepta solo `groomerId`, `location`, `date` y `time`. Centro, estado y responsable se resuelven en el servidor. La operación es transaccional y bloquea la cita; un reintento o estado incompatible responde `409 GROOMING_APPOINTMENT_NOT_PENDING`. Cita o peluquero de otro centro responden como no encontrados.
- Los peluqueros se cargan desde `USUARIOS` activos con rol `PELUQUERO` del centro propio. Las citas internas se validan por perro y servicios del centro. Una cita B2B pendiente solo se muestra/asigna si tiene solicitud asociada al mismo perro y centro cliente y los servicios de la solicitud y cita pertenecen al centro proveedor; no se convierte ni modifica una solicitud. El resumen actualizado incluye peluquero, lugar, fecha, hora y estado.
- Desde el detalle pendiente se puede consultar la agenda de la persona seleccionada; el formulario temporal conserva peluquero, modalidad, fecha y hora al volver. El detalle de la agenda vuelve a la agenda y de ahí al formulario de asignación. La confirmación no modifica solicitudes, perros, reservas, entradas/salidas, aforo, bonos, resúmenes ni incidencias. No existe auditoría independiente del usuario/hora de asignación en el esquema.
- No se requieren cambios de esquema: V17 ya permite el estado pendiente y los campos de asignación vacíos. El contrato manual está en `cd2026mnd1g1-openapi/src/main/resources/openapi-copilot.yaml`.
- Para datos de desarrollo, carga `scripts/dev/seed-reception-demo.sql`, `scripts/dev/seed-grooming-requests-demo.sql` y `scripts/dev/seed-groomer-agenda-demo.sql` en ese orden, solo en HSQLDB local. El último ahora incluye una cita interna y otra B2B pendientes sin peluquero/lugar, además de las citas ya asignadas para comprobar agendas y el rechazo de reasignación. No borra ni resetea datos y no debe usarse en producción ni en una base compartida. Después de asignar una cita fixture, no se puede volver a estado pendiente; para repetir el flujo interno, crea otra cita desde **Crear cita de peluquería**.
- Comprobación manual: como `recepcionista / admin1234`, abre **Citas pendientes de asignación**, entra en el detalle de una cita, elige un peluquero del centro, consulta su agenda, ajusta o conserva la fecha/hora, elige una de las modalidades reales y confirma. El detalle debe mostrar `Confirmada`, peluquero, modalidad y hueco actualizado; la cita debe aparecer en la agenda. Repite con la cita B2B válida. Intenta asignar la cita ya confirmada y un peluquero ajeno; deben rechazarse sin cambios. Cancelar/volver no asigna. Estos pasos son manuales y no se declaran ejecutados por las pruebas automatizadas.
- Las pruebas de integración cubren permisos, filtrado interno/B2B, asignación y cambio de fecha/hora, visibilidad en agenda, rechazo de citas o peluqueros ajenos, reintento y cita ya asignada, campos arbitrarios del cliente y conservación de la solicitud B2B. No hay automatización E2E de navegador para conservar el formulario al consultar la agenda.

## Entrega 20: reprogramación y cancelación de citas de peluquería

- **Plan aplicado (aprobado por el usuario el 28/11/2026):** Recepción puede reprogramar o cancelar citas de su centro en estado `PENDIENTE_ASIGNACION`, `SOLICITADA` o `CONFIRMADA`. Las citas `COMPLETADA` y `CANCELADA` no admiten nuevas operaciones. `SOLICITADA` se conserva como estado existente del modelo; esta entrega no crea transiciones de solicitud ni notificaciones.
- Reprogramar modifica únicamente `inicio`; mantiene el peluquero, lugar/modalidad, estado, duración, servicios y solicitud. Una cita pendiente permanece pendiente y sin asignar. No se valida disponibilidad, fecha futura ni solapamientos. Si está asignada, el detalle permite consultar su agenda y volver conservando el borrador.
- Cancelar cambia el estado a `CANCELADA`, no elimina el registro y requiere un motivo de texto libre no vacío, hasta 2000 caracteres. V19 añade `cita_peluqueria.motivo_cancelacion`; las citas canceladas históricas pueden conservar ese campo vacío. No hay catálogo de motivos ni historial independiente de cambios.
- `POST /api/recepcion/citas-peluqueria/{id}/reprogramacion` acepta exclusivamente `date` y `time`. `POST /api/recepcion/citas-peluqueria/{id}/cancelacion` acepta exclusivamente `reason`. Ambas rutas son solo de Recepcionista, derivan el centro de la sesión, bloquean la cita en transacción y responden `404` para citas ajenas y `409 GROOMING_APPOINTMENT_NOT_MODIFIABLE` para estados no permitidos. No se reciben estado, centro, peluquero ni auditoría del cliente.
- Se devuelve `groomerId` en los DTOs de cita para abrir la agenda asignada; el detalle incluye `cancellationReason`. El listado continúa mostrando las citas canceladas y las que estaban asignadas permanecen en la agenda identificadas con su estado histórico. Esto no representa disponibilidad u ocupación automática: no existe cálculo de huecos.
- No se modifican solicitudes B2B, perros, tutores, fichas, reservas, entradas/salidas, aforo, bonos, resúmenes ni incidencias. Las citas de guardería cliente siguen visibles solo cuando las relaciones de perro, solicitud (si es necesaria para el caso sin peluquero) y servicios pertenecen al ámbito proveedor autenticado.
- Para preparar datos de desarrollo, aplica primero las migraciones arrancando el backend local en HSQLDB; después carga `scripts/dev/seed-reception-demo.sql`, `scripts/dev/seed-grooming-requests-demo.sql` y `scripts/dev/seed-groomer-agenda-demo.sql` en ese orden. El fixture de agenda incluye una cita interna asignada, una B2B asignada, pendientes internas/B2B y citas completada/cancelada. No precarga las operaciones manuales, no borra ni resetea datos, y solo debe usarse en HSQLDB local, nunca en PostgreSQL compartido o producción.
- Comprobación manual: entra como `recepcionista / admin1234`, abre **Citas de peluquería** y un detalle `CONFIRMADA`; revisa el horario, consulta la agenda de su peluquero, vuelve y confirma un nuevo hueco. Comprueba que se conserva peluquero, modalidad y estado y que aparece en el día nuevo. Reprograma también la cita interna pendiente y confirma que sigue sin asignar. Cancela otra cita activa con motivo y comprueba su detalle, motivo y estado `CANCELADA`; la cita no se elimina y permanece identificable en la agenda con ese estado. Prueba los casos B2B, cita completada/cancelada, sesión caducada y cuenta de otro centro. No borres datos para repetir: usa otra cita pendiente creada desde la interfaz o un fixture aún no gestionado.
- Las pruebas de integración cubren reprogramación interna/B2B, conservación de estado/asignación/modalidad/solicitud, actualización de agenda, validación de fecha/hora, cancelación con motivo, persistencia sin borrado, cita pendiente, estados no permitidos, rol, sesión y aislamiento de centro. Los pasos de navegador son manuales y no se consideran ejecutados por compilación o pruebas HTTP.

## Entrega 24: consultar servicios asignados por el peluquero

- **Plan aplicado (aprobado por el usuario):** se reutiliza `cita_peluqueria` y la relación `peluquero_id` con `USUARIOS`. La cuenta autenticada determina el peluquero y su centro; el cliente no envía `groomerId` ni `centerId`. No se añade migración ni se alteran citas, solicitudes, perros, reservas, entradas/salidas, aforo, bonos, resúmenes o incidencias.
- El autoservicio consulta un día cada vez, hoy por defecto, con selector de fecha y orden por inicio/ID. Muestra citas `CONFIRMADA` y `COMPLETADA` asignadas a esa cuenta; las finalizadas quedan como histórico. Excluye `PENDIENTE_ASIGNACION`, `SOLICITADA` y `CANCELADA`; no existe estado `EN_CURSO`. La cita `CONFIRMADA` corresponde al flujo de asignación de Entrega 19.
- El listado presenta perro, servicios, fecha/hora, duración, modalidad/lugar, estado y origen (`Guardería interna` o `B2B · Guardería cliente`). El detalle añade tutor en citas internas, guardería cliente en B2B y observaciones coherentes con la cita/solicitud. No incorpora ficha de pelaje/conducta, botones de escritura ni notificaciones.
- `GET /api/peluquero/servicios?date=YYYY-MM-DD` lista el día; `date` es opcional y usa la fecha actual de `Europe/Madrid` cuando se omite. `GET /api/peluquero/servicios/{id}` muestra los estados permitidos de una cita propia. Sin sesión responde 401, otros roles 403, cita inexistente/ajena/no visible 404, fecha o ID inválidos 400 y cuenta sin vínculo a un centro interno activo 409 `GROOMER_ACCOUNT_NOT_CONFIGURED`. La lista vacía responde 200 con `[]`.
- Las cuentas se representan mediante `USUARIOS` con rol `PELUQUERO`, asociadas a un centro interno activo. Las citas internas requieren perro del centro del peluquero; las B2B requieren centro cliente, solicitud coherente y servicios del centro proveedor. La consulta limita servicios a los asociados a esa cita y centro. La agenda de recepción sigue en su flujo y contrato independiente.
- No hacen falta nuevos datos de fixture: `scripts/dev/seed-groomer-agenda-demo.sql` ya carga la cuenta `agenda-peluquera-a` (`admin1234`) con citas internas y B2B confirmadas, una cita interna `SOLICITADA`, citas completada/cancelada, otra cuenta vacía (`agenda-peluquera-vacia`) y una cuenta de otro centro (`agenda-peluquera-ajena`). Cargar únicamente en HSQLDB local y en el orden establecido: `scripts/dev/seed-reception-demo.sql`, `scripts/dev/seed-grooming-requests-demo.sql`, `scripts/dev/seed-groomer-agenda-demo.sql`. El fixture es repetible, no borra registros y no debe ejecutarse en una base compartida o producción.
- **Pasos manuales reproducibles (no declarados como ejecutados):** inicia sesión como `agenda-peluquera-a / admin1234`, consulta mañana y verifica el orden, la cita interna y la B2B; abre cada detalle y comprueba tutor/guardería cliente, servicios, modalidad y observaciones. Consulta una fecha sin citas para el estado vacío. Inicia sesión como `agenda-peluquera-vacia / admin1234` para confirmar la lista vacía. Comprueba que no hay acciones de reprogramar o cancelar; la prueba de integración verifica que una cita de otra cuenta/centro no es accesible y que la consulta no escribe datos.
- La integración de peluquería cubre lista y detalle propios, origen interno/B2B, orden, filtro diario, vacío, estados excluidos, ID de otra cuenta/centro, usuario sin vínculo operativo válido, rol, sesión, formato de fecha y ausencia de escrituras. No hay automatización E2E de navegador. Para las pruebas de integración: `mvn -pl cd2026mnd1g1-boot -am -Dtest=ReceptionGroomingRequestControllerITTest -Dsurefire.failIfNoSpecifiedTests=false test`. Para validar frontend: `npm run build` en `cd2026mnd1g1-frontend`.

## Entrega 25: consultar ficha de pelaje y conducta

- **Plan aplicado (aprobado por el usuario):** se reutilizan `ficha_peluqueria.tipo_pelo`, `ficha_peluqueria.notas` y `perro.temperamento`. No se añade migración. El DTO no expone entidades completas ni recibe identificadores de perro, peluquero o centro.
- Solo una cuenta `PELUQUERO` autenticada puede consultar la ficha mediante el ID de una cita `CONFIRMADA` o `COMPLETADA` asignada a su cuenta. Las citas internas requieren que el perro pertenezca a su centro. Se aprobó expresamente una excepción B2B: puede consultar el perro del centro cliente cuando la cita está asignada a su cuenta y la solicitud y los servicios son coherentes con el centro proveedor. No se consultan perros sin cita propia ni citas `SOLICITADA` o `CANCELADA`.
- `GET /api/peluquero/servicios/{id}/ficha` devuelve solo el nombre del perro, tipo de pelo, notas de la ficha y temperamento. Los tres campos de ficha incompletos pueden ser `null`; la interfaz muestra estado vacío por sección. Se excluyen alergias no clasificadas, raza, tamaño, alimentación, medicación, incompatibilidades y datos privados del tutor. Las notas son texto libre de la ficha de peluquería; no existe filtrado semántico de su contenido.
- Las observaciones de citas y solicitudes no se reutilizan como historial de servicios realizados. En la Entrega 25 aún no existía un modelo de trabajos efectuados; la Entrega 26 incorpora un registro separado.
- Para preparar datos ficticios, carga solo en HSQLDB local, en este orden: `scripts/dev/seed-reception-demo.sql`, `scripts/dev/seed-grooming-requests-demo.sql` y `scripts/dev/seed-groomer-agenda-demo.sql`. En una base local nueva, la cuenta `agenda-peluquera-a / admin1234` tiene una cita confirmada interna para Luna con ficha cumplimentada y una cita B2B confirmada para Rizo con ficha y temperamento vacíos. El fixture completa la pauta de alimentación de Luna solo si está vacía, para comprobar que no se expone. La cuenta `agenda-peluquera-b / admin1234` tiene una cita confirmada para Bruno, útil para comprobar el aislamiento; la consulta del ID de esa cita como `agenda-peluquera-a` debe responder no accesible. El script inserta fichas ausentes y solo completa valores nulos del dato ficticio, sin sobrescribir cambios manuales ni borrar información.
- No existe automatización E2E de navegador. Las pruebas de integración cubren campos permitidos, valores nulos, acceso interno y B2B propio, aislamiento por peluquero/centro, rol, sesión, cuenta sin vínculo, estados no permitidos y ausencia de escrituras. Ejecutar con `mvn -pl cd2026mnd1g1-boot -am -Dtest=ReceptionGroomingRequestControllerITTest -Dsurefire.failIfNoSpecifiedTests=false test`; validar Angular con `npm run build` desde `cd2026mnd1g1-frontend`.

## Entrega 26: registrar y finalizar servicio realizado

- **Plan aplicado (aprobado por el usuario):** se añade un registro independiente por cita, sin reutilizar las observaciones de preparación/solicitud. La migración `V23__record_grooming_service_completion.sql` crea `servicio_peluqueria_realizado` con cita única, peluquero autenticado, instante del servidor y observaciones opcionales. No se precargan registros para las citas de la prueba manual; el fixture existente añade únicamente una observación histórica de referencia si todavía no existe.
- Se permite finalizar solo desde `CONFIRMADA`, con transición atómica `CONFIRMADA → COMPLETADA`. Una única petición registra y finaliza; el bloqueo pesimista impide dobles operaciones concurrentes y se devuelve 409 con el estado actual si la cita ya cambió. Las observaciones son opcionales, se recortan espacios externos y admiten hasta 2.000 caracteres.
- La cita es la unidad del registro aunque contenga varios servicios. El trabajo finalizado y sus observaciones quedan vinculados a la cita/perro para consulta por peluqueros autorizados en citas posteriores del mismo centro. No se crean ni modifican incidencias, fichas, solicitudes, reservas, entradas/salidas, aforo, bonos o resúmenes.
- `POST /api/peluquero/servicios/{id}/finalizacion` solo admite peluquero autenticado, asignado a la cita y cuyo centro/servicios y relaciones B2B sean coherentes. El cliente no envía peluquero, perro, centro ni estado. Citas ajenas o de otro centro responden 404; estados distintos de `CONFIRMADA` responden 409 `GROOMING_APPOINTMENT_NOT_FINALIZABLE` e incluyen `currentStatus`. Sin sesión 401, otros roles 403, observaciones mayores de 2.000 caracteres o entradas inválidas 400, cuenta sin vínculo 409 y errores inesperados 500.
- El listado incluye `CONFIRMADA` y `COMPLETADA`; el detalle muestra el registro finalizado y observaciones anteriores del mismo perro, solo dentro del ámbito autorizado. Citas canceladas no se listan ni permiten finalizar; se conserva un detalle informativo cuando la cita sigue asignada al peluquero. La ficha de pelaje/conducta sigue disponible para citas confirmadas o completadas.
- **Fixture local:** usa la carga repetible ya descrita en E24/E25, exclusivamente en HSQLDB local y en el orden `seed-reception-demo.sql`, `seed-grooming-requests-demo.sql`, `seed-groomer-agenda-demo.sql`. Cuenta: `agenda-peluquera-a / admin1234`. Citas `grooming.agenda.appointment.internal.confirmed` y `grooming.agenda.appointment.b2b.confirmed` son candidatas a finalizar; `grooming.agenda.appointment.b2b.completed` ya está finalizada y aporta una observación histórica; la cita `grooming.agenda.appointment.internal.cancelled` no se puede finalizar; `grooming.assignment.appointment.internal.pending` no aparece como servicio propio; `grooming.agenda.appointment.other.confirmed` pertenece a otra peluquera. Consultar IDs en `dev_fixture_registry`. El script no sobrescribe registros existentes ni elimina datos; no ejecutarlo en PostgreSQL compartido o producción.
- **Pasos manuales reproducibles (no declarados como ejecutados):** como `agenda-peluquera-a`, abre una cita interna confirmada, escribe una observación y revisa el resumen antes de confirmar; verifica estado `COMPLETADA` en detalle y listado. Abre la cita B2B confirmada para finalizarla sin observaciones y verifica la observación histórica del servicio anterior. Intenta finalizar de nuevo la cita completada y abrir/finalizar la cancelada; comprueba el estado no finalizable. La cita pendiente no debe aparecer. Prueba el ID de `agenda-peluquera-b` con la cuenta A y confirma que no es accesible. Usa “Volver sin guardar” para descartar observaciones. Los registros finalizados manualmente no se precargan ni se borran para repetir el flujo.
- La prueba de integración `ReceptionGroomingRequestControllerITTest` cubre finalización interna y B2B, normalización/opcionalidad de observaciones, histórico, doble finalización, estados no aprobados, aislamiento de peluquero/centro, rol, sesión y límites de validación. Comando: `mvn -pl cd2026mnd1g1-boot -am -Dtest=ReceptionGroomingRequestControllerITTest -Dsurefire.failIfNoSpecifiedTests=false test`. La interfaz no tiene automatización E2E; validar Angular con `npm run build` desde `cd2026mnd1g1-frontend`.

## Entrega 27: consultar servicios y solicitar cita como guardería cliente

- **Plan aplicado (aprobado por el usuario):** el catálogo muestra servicios activos ofrecidos por centros internos activos. No existe una relación persistente guardería cliente–proveedor, por lo que no se filtra por vinculación concreta. Los perros elegibles son activos, pertenecen al centro cliente autenticado y tienen `centro.tipo = CLIENTE`.
- El catálogo devuelve nombre y duración estimada ordenados por nombre. No se muestran descripción ni precio: el modelo real no contiene descripción y el precio no está incorporado al DTO/entidad de esta entrega. Los servicios dados de baja quedan excluidos.
- Una solicitud requiere servicio, perro y fecha propuesta; la hora es opcional y las observaciones admiten hasta 2.000 caracteres. La fecha no puede ser anterior al día actual en `Europe/Madrid`; si la fecha es hoy, tampoco se permite una hora anterior al instante actual. La modalidad se conserva como `EN_INSTALACIONES` según el modelo inicial existente.
- El estado inicial es `SOLICITADA`; recepción puede consultar, confirmar o rechazar esa solicitud sin que esta entrega cree citas, peluqueros ni asignaciones.
- Los endpoints son `/api/guarderia-cliente/servicios`, `/api/guarderia-cliente/servicios/{id}`, `/api/guarderia-cliente/perros` y `/api/guarderia-cliente/solicitudes`. El centro, el estado, el peluquero y los datos de auditoría no se reciben del cliente.
- Solo una cuenta `TUTOR` activa vinculada a un centro `CLIENTE` activo puede usar el flujo. Un tutor interno, un perro ajeno/inactivo y un servicio inactivo quedan fuera del alcance. Sin sesión 401, otros roles 403, configuración inválida 409 `CLIENT_GROOMING_ACCOUNT_NOT_CONFIGURED`, recurso ajeno o inactivo 404, entradas inválidas 400 y fechas no permitidas 422.
- **Fixture local:** reutiliza `seed-reception-demo.sql` y `seed-grooming-requests-demo.sql`, exclusivamente en HSQLDB local. La cuenta `cliente-b2b / admin1234` pertenece al centro cliente `B00000001`; `grooming.dog.b2b` identifica a Rizo y `grooming.service.bano-demo` identifica al baño activo del centro proveedor. No se precargan nuevas solicitudes creadas por esta entrega.
- **Pasos manuales reproducibles (no declarados como ejecutados):** inicia sesión como `cliente-b2b / admin1234`; consulta el catálogo y abre un servicio. Selecciona Rizo, indica una fecha futura y una hora opcional, añade observaciones y revisa el resumen. Confirma y verifica el estado `SOLICITADA`. Comprueba que no aparece una cita nueva. Intenta abrir o solicitar un servicio inactivo y un perro ajeno. El administrador o recepcionista debería ver la nueva solicitud en su flujo de recepción.
- Añade integración y pasos manuales en `ReceptionGroomingRequestControllerITTest` para catálogo, perros propios, solicitud con/sin hora, estado arbitrario ignorado y aislamiento por guardería/servicio. No se ejecutó el fixture ni se levantó el servidor. Angular se valida con `npm run build`; Java con `mvn test-compile` o test focalizado si se solicita explícitamente.

## Entrega 28: consultar solicitudes propias como guardería cliente

- **Plan aplicado (aprobado por el usuario):** se añaden consultas de solo lectura para el listado y el detalle, aisladas por el centro cliente de la identidad autenticada. No se cambia el flujo de recepción ni se permite crear, modificar, cancelar, confirmar o rechazar solicitudes desde el portal.
- `GET /api/guarderia-cliente/solicitudes` ordena por fecha de creación descendente; `GET /api/guarderia-cliente/solicitudes/{id}` devuelve los datos de solicitud permitidos y, si existen, las citas enlazadas ordenadas por fecha ascendente. La cita solo expone fecha, hora y estado; no se expone peluquero, modalidad ni motivo de rechazo.
- La interfaz muestra los estados existentes `SOLICITADA` (pendiente de revisión), `CONFIRMADA` (aceptada), `RECHAZADA`, `COMPLETADA` y `CANCELADA`. “Cita creada” se deriva de que exista una cita enlazada, no es un estado de solicitud. No se añade motivo de rechazo porque el modelo no lo registra ni se permite cancelar desde esta entrega.
- **Corrección posterior Entregas 16/17:** las solicitudes B2B nuevas permanecen `SOLICITADA` mientras recepción prepara el hueco; al guardar la cita se confirman y enlazan en una transacción. Los registros históricos confirmados sin cita no se modifican automáticamente.
- **Datos locales:** carga `scripts/dev/seed-reception-demo.sql` y después `scripts/dev/seed-grooming-requests-demo.sql`, solo en HSQLDB local. `cliente-b2b / admin1234` dispone de solicitudes pendientes, aceptada con cita enlazada, rechazada, completada y cancelada; `cliente-b2b-otro / admin1234` tiene una solicitud propia para comprobar aislamiento; `cliente-b2b-vacio / admin1234` no tiene solicitudes. Los identificadores estables se consultan en `dev_fixture_registry` (`grooming.request.b2b.confirmed`, `grooming.request.b2b.other-client`, entre otros). Los fixtures son repetibles, no borran datos ni sustituyen solicitudes manuales; no ejecutarlos en producción ni en bases compartidas.
- **Comprobación manual:** entra como `cliente-b2b / admin1234`, abre **Mis solicitudes** y consulta el detalle pendiente, aceptado y rechazado. El aceptado del fixture debe mostrar la cita enlazada y su estado; el motivo de rechazo no aparece. Prueba el ID de `grooming.request.b2b.other-client`: el endpoint de detalle debe responder 404. Como `cliente-b2b-vacio`, comprueba el estado vacío. Para probar una nueva alta, solicita un servicio desde **Servicios disponibles**; recepción abre la solicitud y usa **Aceptar y crear cita**. La solicitud pasa a aceptada cuando se guarda la cita desde el formulario.
- La integración de `ReceptionGroomingRequestControllerITTest` cubre orden, estados, detalle, varias citas ordenadas, lista vacía, cuenta no configurada, autenticación/rol, aislamiento frente a otra guardería y centro interno, campos expuestos y ausencia de escrituras. La interfaz no tiene automatización E2E; sus estados y navegación requieren comprobación manual.

## Corrección Entregas 16/17: crear cita al aceptar solicitud B2B

- **Plan aplicado (aprobado por el usuario):** “Aceptar y crear cita” abre el formulario de recepción con los datos de solicitud precargados. La solicitud sigue `SOLICITADA` durante la preparación; volver sin guardar no persiste cambios.
- `POST /api/recepcion/citas-peluqueria/desde-solicitud/{requestId}` deriva del registro la guardería, perro y servicios; recibe fecha, hora y observaciones de cita. En una transacción crea la cita enlazada como `PENDIENTE_ASIGNACION`, sin peluquero ni modalidad, y cambia la solicitud a `CONFIRMADA`. Los servicios se copian todos y la duración es la suma de sus duraciones. Ante error se revierte la operación completa. El endpoint de confirmación directa existente devuelve conflicto para solicitudes B2B; el rechazo no cambia y no crea cita.
- La cita sigue el flujo existente de Entregas 18/19: recepción puede consultar agenda y luego asignar peluquero/modalidad. No se envían notificaciones. La creación directa de citas internas no cambia.
- **Pendiente de Entrega 32:** el repositorio actual no contiene la capacidad de franjas bloqueadas; esta corrección no valida todavía solapamientos con actividades comunes. Añadir esa validación y sus ajustes queda para Entrega 32, según lo autorizado por el usuario.
- **Datos y comprobación manual:** carga los fixtures B2B locales según las instrucciones de Entrega 28; para una prueba nueva, crea una solicitud desde `cliente-b2b / admin1234` en Servicios disponibles y luego, como `recepcionista`, abre la solicitud, pulsa **Aceptar y crear cita**, revisa agenda, completa fecha/hora y guarda. Debe quedar confirmada con cita enlazada pendiente de asignación. En el formulario, **Volver sin guardar** debe dejarla pendiente y sin cita; recepción puede reabrirla. Después de guardar, la guardería debe ver los datos de la cita en Mis solicitudes. Rechazar debe dejarla rechazada sin crear cita. Estos son pasos propuestos, no pruebas manuales ejecutadas.
- **Pruebas automatizadas:** `ReceptionGroomingRequestControllerITTest` valida permisos, ámbito, creación con múltiples servicios, duración, vínculo, estados, rechazo de confirmación B2B directa y conflicto ante un segundo intento. No hay automatización E2E para abandonar el formulario o recorrer agenda desde navegador.

## Entrega 29: avisos de confirmación y rechazo B2B

- **Plan aplicado (aprobado por el usuario):** se genera un aviso in-app dentro de la transacción de confirmación o rechazo de recepción. No se envían correos, SMS ni notificaciones push. La confirmación B2B ocurre al crear y vincular la cita; el rechazo no tiene motivo porque el modelo de solicitud no lo registra.
- Los avisos exponen fecha, tipo, perro, servicio, estado resultante y, en confirmaciones, datos de las citas enlazadas. El detalle conserva el resultado del aviso aunque la solicitud cambie después y enlaza al detalle de esa solicitud. No incluye acciones para modificarla.
- Se reutiliza la campanilla visual con un modo B2B separado. El contador se calcula en backend para el centro cliente autenticado y solo considera avisos no leídos. Abrir el detalle marca el aviso como leído de forma idempotente; el listado y el contador filtran por el centro derivado de la sesión. Los endpoints no reciben centro ni guardería del cliente.
- **Esquema:** la migración nueva `V24__create_client_grooming_notifications.sql` crea `aviso_solicitud_peluqueria_cliente`, con una relación única con la solicitud, tipo, fecha de creación y fecha de lectura opcional. No se editaron migraciones existentes.
- **Datos ficticios locales:** inicia el backend local con perfil `p` para que Flyway aplique la migración; luego carga manualmente, en este orden, `scripts/dev/seed-reception-demo.sql` y `scripts/dev/seed-grooming-requests-demo.sql` en HSQLDB local. El segundo añade un aviso no leído para `grooming.request.b2b.confirmed` y uno leído para `grooming.request.b2b.rejected`; deja sin aviso la solicitud pendiente. `cliente-b2b / admin1234` pertenece al centro cliente `B00000001`; `cliente-b2b-otro / admin1234` y `cliente-b2b-vacio / admin1234` permiten comprobar aislamiento y estado vacío. Los IDs fixture están en `dev_fixture_registry`.
- Los scripts son locales, repetibles y no borran ni resetean datos; no ejecutarlos en producción ni en bases compartidas. Si se quiere comprobar la generación desde recepción, crear solicitudes nuevas desde la interfaz de `cliente-b2b` y procesarlas como `recepcionista`; no usar para ese escenario las solicitudes confirmada/rechazada ya sembradas.
- **Comprobación manual propuesta (no ejecutada):** iniciar sesión como `cliente-b2b`, abrir la campanilla y verificar el contador inicial `1`; abrir la lista y comprobar los avisos leído/no leído, el servicio y perro, los datos de cita de confirmación y la ausencia de motivo en rechazo. Abrir el aviso pendiente de lectura debe bajar el contador a cero. Desde cada aviso se puede abrir la solicitud relacionada. Como comprobaciones de aislamiento, usar `cliente-b2b-vacio` para el estado vacío y `cliente-b2b-otro` para verificar que un ID de otra guardería no es accesible ni afecta su contador. Para probar generación nueva, crear dos solicitudes independientes y confirmarlas/rechazarlas desde recepción; cada transición debe producir un aviso.
- `ReceptionGroomingRequestControllerITTest` incluye pruebas de generación transaccional, contenido, consulta ordenada, lectura idempotente, contador, aislamiento, estado vacío, autenticación y rechazo de IDs inválidos. No hay automatización E2E de la interfaz; las comprobaciones anteriores son pasos propuestos.

## Entrega 30: consultar servicios confirmados y finalizados B2B

- **Plan aplicado (aprobado por el usuario):** se añaden consultas de solo lectura para citas B2B futuras `CONFIRMADA` y citas `COMPLETADA` con su registro de realización. Los estados `PENDIENTE_ASIGNACION`, `SOLICITADA` y `CANCELADA` quedan excluidos; el modelo no tiene estado `EN_CURSO`. Las confirmadas se ordenan por fecha ascendente y las finalizadas por fecha real de realización descendente, sin límite temporal para el histórico.
- Cada cita es una prestación y puede agrupar varios servicios del catálogo; el portal la muestra una sola vez con todos sus nombres. El detalle incluye perro, servicios, fecha/hora programada o realizada, modalidad y estado. No se exponen observaciones del peluquero porque el modelo solo guarda texto libre sin clasificación entre notas internas y contenido compartible. No se requiere migración.
- `GET /api/guarderia-cliente/servicios-seguimiento` lista las prestaciones propias y `GET /api/guarderia-cliente/servicios-seguimiento/{id}` consulta el detalle. El centro cliente se deriva de la identidad autenticada; se comprueban perro, solicitud y servicios del proveedor. Los servicios ajenos, internos y en estados no aprobados responden como no encontrados.
- **Datos locales:** carga `scripts/dev/seed-reception-demo.sql`, `scripts/dev/seed-grooming-requests-demo.sql` y `scripts/dev/seed-groomer-agenda-demo.sql` en ese orden, solo en HSQLDB local. `cliente-b2b / admin1234` sirve para consulta; el último fixture ya aporta una cita B2B confirmada futura y otra finalizada con registro, además de casos internos/cancelados para contraste. Los identificadores se consultan en `dev_fixture_registry`. Los scripts son repetibles y no borran ni resetean datos; no ejecutarlos en producción ni en bases compartidas.
- **Comprobación manual propuesta (no ejecutada):** iniciar sesión como `cliente-b2b`, abrir **Servicios confirmados y finalizados**, verificar que la confirmada aparece por fecha y modalidad, abrirla y volver. Comprobar la prestación finalizada y su fecha real; no se muestran observaciones aunque existan en el registro. Probar un ID de cita de otra guardería, una cita interna y una cancelada: ninguna debe ser accesible. `cliente-b2b-vacio` permite comprobar los estados vacíos. Para repetir casos nuevos, crear solicitudes y finalizar citas mediante los flujos existentes; no se deben modificar filas fixture manualmente.
- `ReceptionGroomingRequestControllerITTest` cubre listado y orden, detalles, estados vacíos, roles/sesión, aislamiento de guardería, exclusión de citas internas/canceladas/no aprobadas, ausencia de observaciones internas y que la consulta no modifica citas, solicitudes ni registros de realización. La interfaz no dispone de automatización E2E.

## Entrega 31: consultar ocupación y configurar el aforo

- **Plan aplicado (aprobado por el usuario):** se conserva el modelo actual de capacidad por grupo, no se introduce un límite global del centro ni excepciones por fecha. La ocupación se consulta por grupo y franja (mañana/tarde) para hoy o una fecha futura de lunes a sábado. Se cuentan `PENDIENTE`, `CONFIRMADA`, `EN_CURSO` y `COMPLETADA`, y se excluye `CANCELADA`, igual que en el validador de capacidad existente. La modalidad histórica `MEDIA_JORNADA`, sin franja definida, ocupa ambas franjas; reservas sin grupo no se atribuyen a un grupo. Los grupos sin reservas aparecen con ocupación cero.
- La cuenta `GERENTE` y el centro se derivan de la sesión. La configuración actualiza `grupo.capacidad_max` para un grupo del centro propio; no se aceptan IDs de centro ni datos de auditoría desde el cliente. El nuevo límite se aplica a las siguientes validaciones de reserva, sin alterar reservas existentes. Un límite inferior a la ocupación ya registrada puede dejar el grupo por encima del 100%; no se rechazan ni modifican reservas existentes.
- `GET /api/gerente/ocupacion?date=YYYY-MM-DD` consulta ocupación y porcentaje por franja; `GET /api/gerente/aforo` lista límites por grupo; `GET /api/gerente/aforo/modificaciones` consulta el historial; `PUT /api/gerente/aforo/{groupId}` recibe únicamente `capacityMax`, entero positivo. Los grupos ajenos responden como no encontrados.
- **Esquema:** la migración `V25__audit_group_capacity_changes.sql` crea `cambio_aforo_grupo` para registrar grupo, aforo anterior/nuevo, usuario y fecha del servidor. Los cambios se guardan en la misma transacción que la actualización. Los envíos sin cambio efectivo no generan auditoría. No se editaron migraciones aplicadas.
- **Datos locales:** cuenta `gerente / admin1234`, centro Guardería Demo y grupo `Recepcion Demo` están contemplados por `scripts/dev/seed-reception-demo.sql`. Para una ocupación futura con reservas se puede reutilizar `scripts/dev/seed-reservation-capacity-demo.sql`; la clave del grupo está en `dev_fixture_registry` como `booking.group.capacity`, y las fechas en `dev_booking_fixture_dates`. Solo cargar scripts manualmente en HSQLDB local y nunca en producción o bases compartidas. El script de recepción incluye una actualización limitada a una reserva fixture de Bruno; si ya se hicieron cambios manuales sobre esos fixtures, no volver a ejecutarlo. La interfaz no precarga ni resetea cambios de aforo.
- **Pasos manuales propuestos (no ejecutados):** iniciar sesión como `gerente`, abrir **Ocupación y aforo**, elegir una fecha futura reservable y comparar ocupación, límite, porcentaje y plazas restantes por franja. Seleccionar un grupo, indicar un límite entero distinto, revisar el límite anterior/nuevo y confirmar; verificar el mensaje de éxito y el nuevo registro con autor/hora en el historial. Consultar la disponibilidad de recepción para el mismo grupo/fecha para comprobar que usa el límite actualizado. Para repetir, volver a cambiar el valor o restaurar manualmente el límite inicial; cada cambio distinto queda en el historial y no hay que borrar datos. Un grupo de otro centro debe responder 404; límites cero/negativos se rechazan. Sin grupos configurados, las consultas devuelven listas vacías; la UI informa que no hay grupos y este flujo no permite crearlos.
- `ManagerCapacityControllerITTest` crea datos aislados y cubre estados de reserva, ocupación por franja/porcentaje, aislamiento entre centros, límites inválidos, auditoría/no-op, cuenta mal vinculada y efecto del nuevo límite en la validación existente. No hay automatización E2E; las comprobaciones manuales descritas no se han ejecutado.

## Entrega 32: organizar turnos, grupos y franjas bloqueadas

- **Plan aplicado (aprobado por el usuario):** se reutilizan `grupo`, su capacidad y cuidador asignado; no se crea un segundo modelo de grupos. Cada grupo configura un turno semanal `MANANA` o `TARDE` y días de lunes a sábado. Los cuidadores tienen asignación exclusiva a un grupo, que permanece hasta que Gerencia la cambie; peluqueros no son opciones. Los grupos y franjas se dan de baja lógicamente y conservan sus relaciones e historial.
- La migración `V26__manager_group_schedules_and_common_activity_blocks.sql` añade el turno, estado activo, días semanales, franjas recurrentes y auditorías. La asignación existente `grupo.cuidador_id` y el aforo existente `grupo.capacidad_max` se reutilizan. No se añade aforo global ni se comparan las sumas de aforos de grupo, porque Entrega 31 no define un límite global del centro.
- `GET/POST /api/gerente/grupos`, `PUT/DELETE /api/gerente/grupos/{groupId}`, `PUT /api/gerente/grupos/{groupId}/cuidador`, `GET /api/gerente/cuidadores` y `GET/POST /api/gerente/franjas-bloqueadas`, `PUT/DELETE /api/gerente/franjas-bloqueadas/{slotId}` gestionan el centro del gerente autenticado. No se aceptan centro, gerente ni datos de auditoría desde el cliente. Los IDs ajenos no se revelan; una asignación de cuidador lo mueve de su grupo anterior y registra ambas operaciones.
- Los días son únicos y se numeran 1=lunes a 6=sábado; no se admite domingo. Los aforos son enteros positivos, los nombres tienen hasta 120 caracteres, las salas hasta 120 y los motivos de bloqueo hasta 300. Las franjas exigen una hora final posterior a la inicial. Al asignar o reprogramar citas, se rechaza el solapamiento de cualquier parte del intervalo con una franja activa del centro (`409 GROOMING_SLOT_BLOCKED`); la cita no cambia si se rechaza, las citas ya asignadas no se alteran al crear un bloqueo y no se validan solapamientos entre citas.
- **Datos locales:** en HSQLDB local, ejecuta manualmente y en orden `scripts/dev/seed-reception-demo.sql`, `scripts/dev/seed-grooming-requests-demo.sql` y `scripts/dev/seed-manager-groups-demo.sql`. El último es aditivo e idempotente: crea un grupo con cuidador, un cuidador libre, uno de otro centro, un bloqueo recurrente existente y una cuenta gerente para un centro vacío. `gerente / admin1234` pertenece a Guardería Demo; `gerente-grupos-vacio / admin1234` sirve para comprobar el estado sin grupos; los cuidadores nuevos también usan la contraseña local existente `admin1234`. No se cargan automáticamente grupos, bloqueos ni datos de prueba. No ejecutar en producción ni en bases compartidas; el script no borra filas ni sobrescribe asignaciones o modificaciones manuales al volver a ejecutarse.
- **Comprobación manual propuesta (no ejecutada):** iniciar sesión como `gerente`, abrir **Turnos y grupos**, consultar el grupo existente, crear otro con turno/días/aforo, actualizarlo y asignar un cuidador disponible. Asignar ese mismo cuidador a otro grupo y verificar que se libera el anterior. Crear un bloqueo de comida de 14:00 a 15:00, revisar su resumen, editarlo y eliminarlo; la eliminación debe conservar el historial. Como `recepcionista`, intentar asignar y reprogramar citas cuyo intervalo cruce el bloqueo y comprobar el mensaje con el motivo; probar también una cita que termine exactamente al inicio o empiece al final del bloqueo. Volver de un formulario sin guardar no debe crear cambios. Las operaciones de IDs de otro centro y los intentos con peluquero deben rechazarse.
- Para repetir la comprobación manual, crea un grupo y un bloqueo nuevos desde la interfaz (el grupo y bloqueo demo existentes son para consulta y pruebas de aislamiento). Las pruebas automatizadas usan su propia base y crean centros, grupos, cuidadores y citas aislados; no dependen de los fixtures locales ni alteran cuidados existentes.

## Entrega 33: agendas y servicios del día para gerencia

- **Plan aplicado (aprobado por el usuario):** se reutilizan las relaciones existentes de profesionales, grupos, turnos, reservas, cuidados, entradas/salidas, citas y finalizaciones. La consulta es de solo lectura y limita todos los datos al centro propio de la cuenta gerente autenticada; no se añade migración ni se aceptan `centro_id` o `gerente_id` del cliente.
- **Alcance aprobado:** se muestran todos los profesionales activos del centro, filtrables por `CUIDADOR` o `PELUQUERO`. El cuidador muestra el grupo actualmente asignado, turno, días semanales y reservas/perros de la fecha; el peluquero muestra sus citas asignadas por fecha y hora. No se asignan turnos a peluqueros, porque el modelo activo no define sus turnos. Las franjas comunes se muestran por día y hora, sin asociarlas artificialmente a mañana/tarde.
- **Observaciones aprobadas:** se muestran todas y solo las observaciones de `servicio_peluqueria_realizado` cuando la cita está `COMPLETADA` y el registro corresponde al peluquero asignado del centro. No se muestran notas iniciales de la cita/solicitud, observaciones de servicios anteriores ni motivos de cancelación.
- `GET /api/gerente/profesionales?role=...`, `GET /api/gerente/profesionales/{professionalId}/agenda?date=...` y `GET /api/gerente/servicios-del-dia?date=...` alimentan la vista `/gerente/agendas-servicios`. Los detalles usan rutas tipadas separadas para reservas de guardería y citas de peluquería, evitando confundir sus identificadores. Las listas vacías representan días sin agenda o servicios; las fechas se envían en formato ISO `YYYY-MM-DD`.
- La guardería muestra estado, modalidad, grupo, cuidador, entradas, salidas y tipos/horas de cuidados, sin incluir las notas de cuidado ni datos de fichas de perros. La peluquería muestra servicio, profesional, modalidad/lugar, estado, origen interno o B2B y, solo en una finalización válida, sus observaciones. No hay controles de escritura en la interfaz ni endpoints de modificación en esta entrega.
- **Datos locales:** usar `gerente / admin1234` del fixture de recepción. Para la actividad de guardería, cargar en HSQLDB local los fixtures de recepción, cuidador y grupos; después ejecutar `scripts/dev/seed-manager-daily-operations-demo.sql`, que añade un cuidado `COMIDA` a una reserva fixture de hoy solo si aún no existe uno del mismo tipo para ese día. Para peluquería, reutilizar `scripts/dev/seed-grooming-requests-demo.sql` y `scripts/dev/seed-groomer-agenda-demo.sql`; las citas de demostración se programan para mañana e incluyen orígenes, estados y una finalización con observaciones. Estos scripts son solo para desarrollo local, no se cargan automáticamente y no deben ejecutarse en producción ni en bases compartidas. No repetir fixtures previos si se han editado manualmente sus registros.
- **Pasos manuales propuestos (no ejecutados):** iniciar sesión como `gerente`, abrir **Agendas y servicios del día**, consultar hoy para la guardería y mañana para las citas de peluquería. Filtrar cuidadores y peluqueros, comprobar grupo/turno/días, entradas/salidas y franjas, y abrir los detalles. En los servicios del día, confirmar que se separan guardería y peluquería, que la cita completada muestra la observación aprobada y que una fecha sin actividad muestra listas vacías. Seleccionar o solicitar un profesional de otro centro debe fallar sin revelar datos. Para repetir, utilizar otra fecha o agregar registros nuevos en desarrollo; no borrar datos existentes.
- `ManagerDailyOperationsControllerITTest` cubre autenticación y rol, filtro de profesionales, agendas de cuidador y peluquero, reservas y servicios del día, franjas, registros de cuidado y presencia, observaciones aprobadas, estados de peluquería, días vacíos e aislamiento de centro; también comprueba que las consultas no alteran reservas, citas ni cuidados. Ejecutado: `mvn -pl cd2026mnd1g1-boot -am '-Dtest=ManagerDailyOperationsControllerITTest' '-Dsurefire.failIfNoSpecifiedTests=false' test` (1 prueba, 0 fallos, 0 errores). También pasaron `mvn test-compile`, `mvn compile`, `npm run build`, validación de sintaxis YAML con SnakeYAML local y `git diff --check`. La compilación Angular conserva avisos de presupuesto preexistentes. No se inició el servidor ni se hizo prueba manual de navegador. Los datos no tienen historial de asignaciones de cuidadores, por lo que las consultas históricas muestran el grupo/cuidador actualmente asignado, no una asignación histórica reconstruida.

## Entrega 34: aclarar ocupación y mostrar incidencias de hoy

- **Plan aplicado (aprobado por el usuario):** mantener el cálculo existente de ocupación por franjas y aclarar su unidad, porcentaje y ayuda; reemplazar las cifras demo de incidencias por un resumen real del día, agregado por `LEVE`, `MODERADA` y `GRAVE`. No se modifica el esquema ni se crean migraciones.
- El resumen usa el día de `Europe/Madrid` y el centro propio de la cuenta gerente autenticada. Las incidencias de guardería se atribuyen por `reserva.grupo.centro`; las de peluquería por los servicios del centro proveedor. La respuesta incluye total y recuentos por gravedad; una incidencia grave activa la alerta visual. La tarjeta de ocupación enlaza a **Ocupación y aforo** con la fecha de hoy.
- **Pasos manuales propuestos (no ejecutados):** iniciar sesión como `gerente`, comprobar que la ocupación conserva el mismo numerador/aforo, muestra `plazas-franja`, un porcentaje con un decimal y abre **Ocupación y aforo** en la fecha actual. Verificar que **Incidencias hoy** coincide con el total y desglose de `INCIDENCIA` de hoy para el centro, que una incidencia `GRAVE` activa la alerta y que las incidencias de otros centros no aparecen. En una fecha con cero incidencias debe mostrarse `Sin incidencias hoy` sin alerta. Las pruebas unitarias del servicio cubren cero incidencias, solo leves, graves, aislamiento del centro y el cambio de día en `Europe/Madrid`.
- `ManagerIncidentSummaryServiceImplTest` cubre el resumen sin resultados del centro, una incidencia leve, gravedad grave y los límites diarios Europe/Madrid. `ManagerIncidentSummaryControllerITTest` valida con datos de HSQLDB que una incidencia de otro centro no incrementa el resumen. Esta prueba integra hasta Flyway V27 porque la migración de datos existente V28 falla en una base de test limpia al validar los IDs canónicos de roles; no se ha modificado ninguna migración.
