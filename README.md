# GamerHub

Aplicación de eventos gamer. El frontend usa Spring MVC, Thymeleaf y CSS. El backend ofrece una API REST con Spring Security y consulta usuarios y eventos mediante Spring Data JPA. Ambas capas comparten un proyecto Maven con Spring Boot 4.0.10 y Java 17 o superior.

## Acceso web

- `/`, `/home` y `/recetas` muestran el inicio público.
- `/eventos` permite buscar por nombre, categoría, fecha y ubicación.
- `/registro` y `/login` permiten crear una cuenta e iniciar sesión.
- `/eventos/{id}` y `/perfil` requieren una sesión autenticada.
- `/eventos/nuevo` permite publicar un evento asociado a la cuenta autenticada.
- `/comunidad` muestra eventos compartidos por sus autores y requiere autenticación.
- `/admin` requiere una cuenta administradora activa. El enlace aparece en «Mi perfil».

## Publicaciones y comunidad

Las empresas se registran desde `/registro` marcando «Registrar como empresa».
Desde «Mi perfil» pueden abrir «Gestionar publicidad» y crear, editar o eliminar
sus publicaciones. Pueden elegir inicio, catálogo o detalle de un evento y
asociar la marca con un evento donde estará presente. Para publicar en el detalle
es obligatorio elegir un evento. La suspensión de una cuenta oculta su publicidad.

El detalle incluye galería, comentarios paginados y valoraciones de 1 a 5. Cada cuenta conserva una sola valoración por evento; una nueva puntuación actualiza la anterior. Los comentarios nuevos quedan pendientes hasta que una cuenta administradora los apruebe. Los comentarios aprobados se muestran como texto. Su autor puede eliminarlos y un administrador puede rechazar pendientes o retirar publicaciones desde `/admin`.

El autor del evento puede agregar o eliminar fotos JPEG/PNG de hasta 2 MB y 16 megapíxeles, y videos MP4 de hasta 6 MB. Cada evento admite hasta 8 archivos. Las imágenes se decodifican y vuelven a generar antes de almacenarse; los videos se validan mediante su cabecera de contenedor MP4. Los archivos quedan en la base de datos. El acceso requiere autenticación y admite solicitudes de rango para video. La reproducción de MP4 depende del códec compatible con el navegador.

Compartir en GamerHub agrega el evento al listado de comunidad una sola vez. WhatsApp, Facebook y X abren el formulario del servicio externo con el enlace preparado; el envío final ocurre en ese servicio. Compartir está limitado al autor del evento. Los destinatarios necesitan iniciar sesión para ver el detalle. Los eventos iniciales sin autor permanecen como catálogo de GamerHub y admiten comentarios y valoraciones.

Los formularios de comentarios, valoraciones, galería y compartir en el sitio se envían en segundo plano mediante JavaScript nativo. Se actualiza la sección correspondiente sin navegar ni recargar el documento, se conserva su posición visible y se muestran avisos accesibles de progreso y resultado. Los errores mantienen el contenido del formulario y el borrador de un comentario se conserva al valorar o eliminar otro comentario. La paginación de comentarios también se actualiza sin recarga. Las solicitudes mantienen la sesión y el token CSRF de los formularios; sin JavaScript permanece disponible el envío tradicional.

## API

| Método y ruta           | Acceso     | Resultado                                                                      |
| ----------------------- | ---------- | ------------------------------------------------------------------------------ |
| `POST /api/login`       | Público    | Recibe JSON con `email` y `password`. Devuelve `token` y `type`.               |
| `GET /api/eventos`      | Público    | Devuelve el catálogo resumido. Admite `name`, `category`, `date` y `location`. |
| `GET /api/eventos/{id}` | Rol `USER` | Devuelve el detalle. Recibe `Authorization: Bearer <token>`.                   |

Las siguientes rutas requieren JWT con rol `USER`:

| Método y ruta | Resultado |
| --- | --- |
| `POST /api/eventos` | Publica un evento y asigna como autor a la cuenta autenticada. |
| `GET /api/eventos/{id}/comunidad?page=0` | Galería, comentarios, promedio y valoración propia. |
| `POST /api/eventos/{id}/comentarios` | Recibe JSON con `body` y devuelve el identificador del comentario pendiente de revisión. |
| `DELETE /api/eventos/{id}/comentarios/{commentId}` | Elimina un comentario propio. |
| `PUT /api/eventos/{id}/valoracion` | Guarda o actualiza la puntuación mediante JSON con `score`. |
| `POST /api/eventos/{id}/media` | Agrega `file` y `caption` mediante multipart; solo el autor del evento. |
| `GET /api/eventos/{id}/media/{mediaId}` | Obtiene el archivo, con soporte de rangos HTTP. |
| `DELETE /api/eventos/{id}/media/{mediaId}` | Elimina un archivo; solo el autor del evento. |
| `POST /api/eventos/{id}/compartir` | Recibe `channel`: `sitio`, `whatsapp`, `facebook` o `x`; solo el autor. Devuelve el destino, sin publicar automáticamente en servicios externos. |
| `GET /api/comunidad?page=0` | Lista paginada de eventos compartidos en el sitio. |

Spring Security autentica el correo y la contraseña contra la base de datos. Las contraseñas se almacenan con BCrypt. La web inicia sesión contra la API y guarda el JWT en la sesión del servidor. El detalle se obtiene enviando ese JWT a la API. La web conserva la protección CSRF. La API valida la firma y vigencia del JWT y consulta el rol de la cuenta. Los tokens duran 15 minutos y la clave se renueva cuando se reinicia el proceso.

## Configuración

El punto de entrada es `GamerhubApplication`. La configuración predeterminada usa H2 local. El proyecto incluye MySQL Connector/J. El perfil Spring `mysql` usa un esquema MySQL existente con codificación `utf8mb4`. La conexión se configura con `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`. El archivo `gamerhub.sql` crea el esquema y carga tres eventos de muestra. Un ejemplo de URL JDBC es `jdbc:mysql://localhost:3306/gamerhub`.

La variable opcional `DEMO_PASSWORD` habilita la creación de las cuentas `player1@gamerhub.test`, `player2@gamerhub.test` y `player3@gamerhub.test`. Las cuentas existentes conservan sus contraseñas. El catálogo de muestra se genera cuando la tabla de eventos está vacía.

Para crear la cuenta inicial de administración, configura `ADMIN_PASSWORD` en el entorno del servidor al arrancar. Usa una contraseña de al menos 12 caracteres y hasta 72 bytes UTF-8. El arranque crea `admin@gamerhub.test` con BCrypt y los arranques posteriores conservan sus credenciales. En `/admin` se pueden asignar y quitar permisos de administración, suspender y reactivar cuentas, y revisar comentarios. La cuenta inicial, la cuenta de demostración pública y la cuenta de quien está haciendo el cambio están protegidas frente a modificaciones desde el panel.

La cuenta pública `demo@gamerhub.test` tiene una contraseña aleatoria que se renueva en cada arranque. El login muestra las credenciales vigentes y permite ingresar con un botón. Solo se rota la contraseña de esta cuenta compartida; sus datos permanecen y las demás cuentas conservan sus credenciales. El valor guardado en la base de datos es un hash BCrypt.

La variable `PUBLIC_BASE_URL` define el origen público de los enlaces compartidos, por ejemplo `http://[IP]` o un dominio HTTPS. Su valor predeterminado es `http://localhost:8080`. El valor admite solo esquema, host y puerto opcional, sin rutas, credenciales ni parámetros.

El script `gamerhub.sql` incluye las tablas de multimedia, comentarios, valoraciones y publicaciones compartidas. La incorporación de `owner_id` es aditiva: los eventos anteriores permanecen sin autor asignado y no se adjudican automáticamente a otra cuenta. El perfil local crea o actualiza las tablas mediante Hibernate.

Los campos de acceso son aditivos. Las cuentas anteriores conservan el acceso de usuario y los comentarios ya publicados conservan su visibilidad. En una instalación MySQL existente, el script también incorpora estos campos antes de iniciar esta versión.

El arranque local mediante `mvn spring-boot:run` utiliza la base H2 persistente de `data/`; el perfil `mysql` utiliza las variables de conexión indicadas anteriormente.

## Pruebas

La ejecución de `mvn clean verify` compila desde cero, ejecuta las pruebas y
genera el informe de líneas Java en `target/site/jacoco/index.html`.

Las suites comprueban rutas públicas y privadas, registro, BCrypt, perfil, búsqueda, CSRF, cierre de sesión y JWT con las tres cuentas de demostración. También verifican publicaciones, permisos de autor, comentarios escapados y paginados, actualización de valoraciones, persistencia de multimedia, rechazo de formatos inválidos, límites de archivos, rangos HTTP y destinos para compartir. Las pruebas usan H2 en memoria.

Las mismas suites admiten una base MySQL aislada mediante `TEST_DB_URL`, `TEST_DB_USERNAME` y `TEST_DB_PASSWORD`. Con `TEST_DB_DDL=validate`, Hibernate valida las tablas previamente creadas por `gamerhub.sql` sin recrearlas. Sin estas variables se conserva H2 en memoria con creación y eliminación automática del esquema. La ejecución contra MySQL utiliza un esquema exclusivo de pruebas, porque los casos insertan usuarios, eventos y actividad de comunidad.

## Análisis de seguridad

SonarScanner for Maven tiene una versión fija en `pom.xml`. El proyecto `gamerhub` apunta por defecto a SonarQube local en `http://localhost:9000`, analiza `src/main` y separa `src/test` como pruebas. La autenticación se recibe mediante `SONAR_TOKEN`, sin almacenar el token en archivos. Con el servidor disponible, `mvn verify sonar:sonar` ejecuta las pruebas y envía el análisis al servidor local.

El perfil `security` incorpora OWASP Dependency-Check 13.0.0. La ejecución `mvn -Psecurity verify` genera informes HTML y JSON, falla ante errores de análisis y bloquea vulnerabilidades con CVSS igual o superior a 9. La clave NVD se recibe por `NVD_API_KEY`. Este perfil es independiente de la verificación funcional normal.

Los resultados de pruebas y los informes de cobertura son diferentes. SonarQube necesita importar un informe de cobertura para calcularla; aprobar las pruebas no proporciona por sí solo ese porcentaje.
