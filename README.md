# WitchMusic para Android y Windows

**[Descargar Android (.apk)](https://github.com/TC-KANE/WitchMusic/releases/latest/download/WitchMusic.apk)** · **[Descargar Windows (.exe)](https://github.com/TC-KANE/WitchMusic/releases/download/desktop-v0.3.8/WitchMusic.exe)** · [Versiones](https://github.com/TC-KANE/WitchMusic/releases)

WitchUI 4 reúne Inicio, Explorar, Radio, Biblioteca y Buscar. Abrí archivos de audio desde Biblioteca o buscá en YouTube Music. La versión 1.1.5 actualiza la 1.1.4 (misma clave de firma) y usa el reproductor nativo de [Mochy Music](https://github.com/realidkroo/Mochy-Music) de realidkroo. Podés instalarla junto a la 0.5.0. Cada instalación conserva su propia biblioteca. Los favoritos y las listas anteriores quedan en la 0.5.0.

En **Biblioteca → Playlists** conectá YouTube Music y elegí importar o seguir cambios cada 20 segundos en Playlists y cada 90 segundos en el resto de las pestañas abiertas. La descarga queda en el almacenamiento interno de la aplicación cuando el servicio permite obtener el audio.

**Escuchar juntos** funciona en la misma red Wi-Fi de confianza. Abrí una sala y compartí el enlace o el código con los demás oyentes. Mantené la aplicación abierta. El anfitrión comparte por la red local, sin cifrar, la posición y los datos de la canción. Cada participante reproduce desde su propia conexión. No se comparten credenciales ni archivos locales. Función experimental, puede haber desfase.

Para probarla, buscá una canción y tocá la barra del reproductor para ver la portada y los controles. La disponibilidad de la música, la letra y el inicio de sesión depende de los servicios externos. La conexión con Google y la reproducción en dispositivos físicos están pendientes de verificación. Esta edición prioriza YouTube Music y no incluye un cliente completo de Spotify.

Actualizá desde los lanzamientos de WitchMusic en GitHub. En el menú de WitchMusic podés ajustar cuenta, fuentes, audio, descargas y letras. Con una sesión iniciada, Crear playlist intenta guardarla también en YouTube Music. El botón junto al perfil abre las descargas pendientes.

## Windows

[WitchMusic Windows 0.3.8](https://github.com/TC-KANE/WitchMusic/releases/tag/desktop-v0.3.8) ofrece biblioteca local y controles de escritorio. Requiere WebView2 Runtime (Windows x64). No tiene paridad completa con Android ni firma Authenticode. Admite iniciar sesión con Google mediante OAuth de escritorio (cliente propio de Google Cloud; [configuración](desktop/README.md)).

## Instalación y seguridad

Las APK de producción conservan el certificado de distribución y no son compilaciones de depuración. Podés verificar la descarga con `SHA256SUMS.txt` de cada release. Si Google Play Protect solicita analizar una APK nueva descargada desde GitHub, elegí **Analizar app**. La firma válida no equivale a la aprobación del análisis de Google. Mantené Play Protect activo; no es necesario desinstalar la versión anterior si el certificado coincide. En Windows, la edición actual aún no tiene firma Authenticode de un editor de confianza; SmartScreen puede solicitar una comprobación de reputación. No desactives el antivirus para ejecutar un archivo bloqueado. [Verificación de los archivos publicados](docs/release-security.md).

## Código fuente

La edición Android nativa se distribuye bajo GPL-3.0. En la publicación de la 1.1.5, el archivo `WitchMusic-1.1.5-source.tar.gz` incluye las fuentes completas adaptadas y la licencia. [Cambios y créditos](native/NOTICE.md) · [Compilación](.github/workflows/native.yml).

Los archivos web y la carpeta android corresponden a la [edición anterior](https://github.com/TC-KANE/WitchMusic/releases/tag/v0.5.0), que también aporta el icono de la nueva versión.

### Novedades de 1.1.1 · Windows 0.3.1
- Recientes locales en Inicio tras varios segundos de reproducción real, con orden por última escucha, persistencia y respeto al modo privado; las estadísticas de escucha conservan su umbral.
- Playlists y reproductor con controles separados, estados de descarga en espacios estables e interfaz adaptable.
- Windows: acceso directo a la cuenta de Google, historial local en Inicio y controles más cómodos. El cliente OAuth de Google Cloud propio sigue siendo necesario.

### Novedades de 1.1.0

- WitchUI 4: superficies neutras, Montserrat y Lora, acento borgoña, navegación y controles adaptados, animaciones cortas y firma Powered By The Covenant.
- Android: cambios de canción con fundido corto, sin una preparación duplicada previa de la pista seleccionada; búfer inicial de 750 ms, reanudación de 2.500 ms. Se conserva el búfer estable de 15–25 segundos y las opciones de mezcla.
- Las consultas de Inicio, Radio, carátulas animadas, letras y sincronización ceden prioridad al arranque del audio. Las búsquedas recientes se conservan en memoria de sesión (máximo 16).
- Windows: el audio local se inicia antes de reconstruir la biblioteca; las carátulas fuera de pantalla se cargan de forma diferida.
- La mejora depende de la red y la disponibilidad de los proveedores. Las pruebas automatizadas no miden latencia real en servicios externos.

### Novedades de 1.0.8

Los widgets se adaptan a la superficie realmente asignada en el inicio de Android. Barra tiene tres distribuciones; Favoritos cambia de formato según el ancho y alto, con progreso en la versión compacta amplia. Los botones de reproducción mantienen una relación 1:1, el arte gana espacio y Estudio unifica el corazón, el borde y el color del progreso. Los widgets se redibujan también al cambiar su tamaño con el reproductor cerrado.

### Novedades de 1.0.7

Los cinco widgets se rediseñaron para respetar el tamaño de sus celdas: controles centrados con iconos de escala fija, márgenes interiores y arte sin superposición. Las vistas previas XML y los PNG de respaldo comparten las nuevas proporciones. Se conservan las acciones y los widgets ya colocados.

### Novedades de 1.0.6

Elegí Favoritos, Vinilo, Portada, Barra o Estudio en el selector de widgets de Android. En Mi perfil podés compartir tus tiempos de escucha con un gráfico mensual y un QR de descarga directa. La imagen no incluye tus artistas ni canciones.

### Novedades de 1.0.5

- Tocá dos veces el aleatorio desde el modo normal para entrar en WitchDJ. Elegí Familiar, Equilibrado o Explorador en Audio y reproducción. Las proporciones son orientativas según disponibilidad. Sin conexión se usan archivos y descargas.
- Explorá podcasts desde Explorar. La búsqueda usa videos de YouTube Music y puede incluir otros contenidos. Se guarda la posición en este dispositivo salvo en modo privado.
- En Letras elegí el idioma de destino. Tocá el nombre de la fuente para elegir otra por canción. Traducir busca subtítulos publicados con el video y alinea versos. Si activás la traducción automática, se envían los versos faltantes a Google Translate con tu permiso y se guarda la traducción completa en caché. El karaoke requiere tiempos por palabra.
- Usá el temporizador en el reproductor. En Audio y reproducción podés cambiar el diseño, el color, la conducción y el fundido. WitchMix usa hasta 800 registros recientes.
- Escuchar juntos admite códigos y enlaces witchmusic://join/ en una misma Wi-Fi. Si el chat no reconoce el enlace, pegalo en Unirme.
- En Biblioteca → Playlists, entrá a una lista y tocá Personalizar. La foto, el mosaico, la paleta, el símbolo, la descripción y el orden de las listas fijadas son locales. Las copias de listas no incluyen el diseño.
- Con sesión, las playlists nuevas se crean también en YouTube Music. Las anteriores se pueden vincular desde Guardar en YouTube Music. Los archivos locales permanecen en el dispositivo.
- Me gusta y las playlists se actualizan con la app activa al iniciar sesión, salvo que desactives el seguimiento. Los cambios de favoritos del reproductor se envían a YouTube Music. Si estás sin conexión, se reintentan en la siguiente sincronización.

### Novedades 1.1.2 · Windows 0.3.2

Buscador separado de la cabecera, controles secundarios adaptables y navegación desde los nombres de canción y artista. Android consulta el catálogo del proveedor mediante IDs reales y permite cargar más resultados; Windows organiza la biblioteca local por las etiquetas de archivos ID3 y FLAC. No se infieren álbumes que no figuren en los metadatos ni se promete un catálogo completo si el proveedor no lo devuelve.

### Novedades 1.1.3 · Windows 0.3.3

Cabecera inmersiva de artista, degradado conectado al fondo y secciones separadas. Android abre cada categoría del proveedor con paginación y regreso al punto anterior; Windows ofrece vistas completas de álbumes y canciones de archivos locales sin inventar la clasificación de singles.

### Novedades 1.1.4 · Windows 0.3.4

- Perfil local con identidad, biblioteca, actividad y accesos directos reales.
- Configuración en pantallas navegables, agrupadas por cuenta, reproducción, datos y biblioteca.
- Transiciones breves y componentes WitchUI 4; datos y preferencias existentes conservados.

### Novedades 1.1.5 · Windows 0.3.5

- Perfil horizontal y navegación compacta.
- Resumen anual con escucha real medida y guardada durante la reproducción, respetando el historial privado. Los datos históricos sin duración y fecha no se inventan.
- Descargas Android con progreso y acciones; seguimiento de archivos e importaciones locales en Windows.
- Cola de reproducción con portada, canción actual, orden de próximas pistas, acciones y entradas anteriores; Windows incorpora arrastre y controles.
- Mi año adopta una estética editorial angular de WitchUI 4, con métricas, actividad por mes y rankings privados.

