# WitchWave · THE COVENANT

Reproductor Android personal. La APK usa recursos empaquetados, IndexedDB y preferencias locales. El audio, las letras y el historial se conservan en el dispositivo hasta borrar los datos o desinstalar. No hay backend propio ni anuncios de WitchWave.

## Escuchar

- **Inicio** muestra la canción actual, acceso a letras LRC, favoritos, cola e historial. Tocá la portada inferior para mostrar más controles.
- **Explorar** abre búsquedas por género en el servicio preferido. Elegí Local en Fuentes para explorar tus artistas.
- **Radio** ordena tu música a partir de una pista. El ahorro de recursos desactiva el análisis de sonido.
- **Biblioteca** importa archivos desde Android y filtra favoritos. La selección de archivos crea una copia local.
- **Buscar** filtra el dispositivo mientras escribís. Los botones consultan la fuente elegida. Sin conexión de cuenta se usa el buscador oficial.

En el menú superior elegí una cuenta, ajustá la velocidad y el ecualizador o configurá el temporizador. Escuchar juntos comparte por texto la hora de inicio y el nombre de una pista que ambas personas ya tienen. Mantené la app en primer plano y los relojes sincronizados. La invitación no comparte audio y no sincroniza pausas.

## Cuentas opcionales

La integración requiere registros de desarrollador y autorización de cada usuario. La reproducción de los catálogos, los anuncios y las descargas de suscripción quedan en los reproductores oficiales. La API de YouTube proporciona resultados musicales, listas y Me gusta de YouTube. No replica el catálogo personalizado completo de YouTube Music.

- Google Cloud requiere YouTube Data API v3, configuración de consentimiento, usuario de prueba y cliente Android para com.covenantdevs.witchwave con la huella SHA-1 de la firma. Android solicita youtube.readonly a través de la cuenta del sistema. El avatar proviene del canal vinculado.
- Spotify usa Authorization Code con PKCE. Registrá com.covenantdevs.witchwave.login://callback como retorno móvil, agregá tu usuario de prueba y guardá el Client ID público en Menú → Cuenta de Spotify → Configurar Spotify. Nunca ingreses un secreto. El cliente permite consultar el perfil, las listas y buscar canciones.
- El acceso a las API vence y se mantiene en memoria. Desconectar limpia la sesión local. Revocá el permiso desde cada proveedor para retirarlo completamente.

## Compilación

Con Android SDK 35, JDK 17 y zip, definí ANDROID_HOME y ejecutá `bash android/build.sh`. Para firmar con un certificado existente usá las variables WR_KEY y WR_PASS en un entorno privado. Sin ellas se genera una firma local de depuración. Nunca subas claves al repositorio.

Las pruebas de lógica se ejecutan con `npm test`. Para probar la interfaz desde un navegador en desarrollo usá `npm start` y abrí http://127.0.0.1:8000. La APK funciona sin Node ni un servidor en el teléfono.

Las tres pistas de prueba se sintetizan en el dispositivo. Montserrat se distribuye bajo la licencia incluida en media/OFL.txt.
