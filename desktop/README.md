# WitchMusic para Windows 0.3.8

Primera edición de escritorio para Windows 10/11 (64 bits). Usa una ventana nativa WebView2 y la interfaz WitchUI adaptada al tamaño de escritorio. Incluye biblioteca y reproducción local, favoritos, historial local, cola, controles de audio, letras manuales, accesos a YouTube Music y Spotify mediante las integraciones web existentes. Los datos locales permanecen en el perfil independiente de PC.

Las sesiones, la caché y los datos locales permanecen separados de Android. La reproducción en línea depende de servicios y reproductores oficiales externos. No se presenta como paridad completa con la edición nativa de Android. El ejecutable requiere Microsoft Edge WebView2 Runtime.

Compilar: `bash desktop/build.sh` (Go 1.24.4, Python 3 y dependencias del repositorio). La acción de Windows compila y comprueba que la ventana se abre y la interfaz sirve desde el equipo local.


## Conectar una cuenta de Google
1. En [Google Cloud](https://console.cloud.google.com/), creá o seleccioná un proyecto propio, habilitá **[YouTube Data API v3](https://console.cloud.google.com/apis/library/youtube.googleapis.com)**, configurá la pantalla de consentimiento y agregá tu cuenta como usuario de prueba si la app está en pruebas.
2. En [Google Auth Platform → Clients](https://console.cloud.google.com/auth/clients), creá un cliente OAuth de tipo **Aplicación para computadoras** y descargá el JSON. No subas el JSON al repositorio.
3. En WitchMusic → Cuenta de Google (barra superior) → Configurar Google, importá el JSON y elegí Guardar y conectar. El cliente se guarda cifrado con DPAPI por usuario de Windows.
4. Elegí tu cuenta y concedé acceso de solo lectura en el navegador del sistema. Volvé a WitchMusic: podrás consultar el perfil, las playlists y Me gusta devueltos por YouTube Data API.
5. No se almacenan los tokens de acceso en disco. Al vencer la sesión o cerrar la app, iniciá sesión nuevamente. Podés desconectar desde WitchMusic y revocar el permiso en Google.

WitchMusic comprueba la API después de autorizar Google y diferencia errores de cuota, API deshabilitada y sesión vencida. El buscador mantiene la consulta si todavía necesitás iniciar sesión.

La API oficial no garantiza exponer todas las secciones específicas de YouTube Music (por ejemplo, mixes dinámicos). El botón Entrar a YouTube Music abre el servicio oficial en el navegador, donde podés usar tu cuenta. [Documentación de Google OAuth para escritorio](https://developers.google.com/identity/protocols/oauth2/native-app).

0.3.1: Inicio muestra las escuchas locales recientes después de aproximadamente tres segundos de audio que avanza. Se separaron los botones de la cola, la biblioteca y el reproductor. El historial de reproducciones de navegadores externos no puede observarse desde WitchMusic.

0.3.2: fichas de artista y álbum de la biblioteca local, etiquetas ID3/FLAC, acceso desde el reproductor y mejor espaciado. El catálogo de servicios externos sigue disponible en sus reproductores oficiales.

0.3.3: cabecera inmersiva, vistas separadas de álbumes y canciones de la biblioteca, y regreso al catálogo anterior.

0.3.4: perfil privado local y configuración con navegación por categorías, acceso a historial y controles existentes.

0.3.5: resumen anual desde escuchas locales verificadas, perfil compacto y seguimiento de importaciones de archivos.
- Cola local con canción actual, siguientes, controles de orden, arrastre y limpieza de próximas pistas.
- Resumen anual con diseño editorial de The Covenant.

