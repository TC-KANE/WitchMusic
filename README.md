# WitchWave

Escuchá tus archivos sin conexión, armá una radio con tu biblioteca y buscá canciones en YouTube Music desde Inicio.

**[Descargar para Android](https://github.com/TC-KANE/witchwave/releases/latest/download/WitchWave.apk)** · [Todas las versiones](https://github.com/TC-KANE/witchwave/releases)

<p align="center">
  <img src="docs/inicio.png" width="31%" alt="Inicio con búsqueda en YouTube Music y minirreproductor">
  <img src="docs/reproductor.png" width="31%" alt="Controles a pantalla completa">
  <img src="docs/menu.png" width="31%" alt="Menú de fuentes y ajustes de escucha">
</p>

## Primeros pasos

Instalá la APK firmada por **THE COVENANT** en Android 8 o superior, con Android System WebView actualizado. En **Biblioteca → Agregar música** elegí tus canciones. También podés probar las tres pistas instrumentales incluidas.

Para abrir una canción o playlist de YouTube Music, pegá su enlace en Inicio o elegí **Compartir → WitchWave** en Android. La versión 0.5.0 está en pruebas. El acceso con cuentas de Google y Spotify todavía requiere configuración y verificación. Podés usar la biblioteca local sin iniciar sesión.

## Privacidad

La APK usa recursos empaquetados, IndexedDB y preferencias locales. El audio importado, las letras y el historial se conservan en el dispositivo hasta borrar los datos o desinstalar. WitchWave funciona sin servidor propio ni publicidad propia. Al elegir un servicio en línea, ese proveedor recibe la consulta y aplica sus condiciones de reproducción y publicidad.

## Escuchar

- **Inicio** muestra la canción actual, acceso a letras LRC, favoritos, cola e historial. Tocá la barra flotante para ampliar el reproductor local. Usá el corazón para guardar favoritos, la barra para moverte por la pista y **Letra** abajo a la derecha para ver o agregar un archivo LRC como texto. El botón de repetición alterna entre lista, canción y desactivado. Deslizá la portada hacia abajo para volver.
- **Explorar** abre búsquedas por género en el servicio preferido. Elegí Local en Fuentes para explorar tus artistas.
- **Radio** ordena tu música a partir de una pista. El ahorro de recursos desactiva el análisis de sonido.
- **Biblioteca** importa archivos desde Android y filtra favoritos. La selección de archivos crea una copia local.
- **Buscar** filtra el dispositivo mientras escribís. Los botones consultan la fuente elegida. Sin conexión de cuenta se usa el buscador oficial.

En el menú superior elegí una cuenta, ajustá la velocidad y el ecualizador o configurá el temporizador. Escuchar juntos comparte por texto la hora de inicio y el nombre de una pista que ambas personas ya tienen. Mantené la app en primer plano y los relojes sincronizados. La invitación no comparte audio y no sincroniza pausas.

## Tu cuenta de YouTube Music

En **Menú → Cuenta de YouTube → Entrar a YouTube Music** elegí tu cuenta en la app oficial o el navegador. Con **Abrir búsquedas y canciones con esa cuenta** activado, WitchWave abre allí las búsquedas y enlaces. Podés desactivarlo para volver al visor integrado. La sesión externa no da acceso a tus listas ni a tu avatar dentro de WitchWave.

## Cuentas opcionales

La integración requiere registros de desarrollador y autorización de cada usuario. La reproducción y los anuncios dependen de los reproductores oficiales. Las descargas de suscripción quedan en cada servicio. La API de YouTube proporciona resultados musicales, listas y Me gusta de YouTube. No replica el catálogo personalizado completo de YouTube Music.

- Google Cloud requiere YouTube Data API v3, configuración de consentimiento, usuario de prueba y cliente Android para com.covenantdevs.witchwave con la huella SHA-1 de la firma. Android solicita youtube.readonly a través de la cuenta del sistema. El avatar proviene del canal vinculado.
- Spotify usa Authorization Code con PKCE. Registrá com.covenantdevs.witchwave.login://callback como retorno móvil, agregá tu usuario de prueba y guardá el Client ID público en Menú → Cuenta de Spotify → Configurar Spotify. Nunca ingreses un secreto. El cliente permite consultar el perfil, las listas y buscar canciones.
- El acceso a las API vence y se mantiene en memoria. Desconectar limpia la sesión local. Revocá el permiso desde cada proveedor para retirarlo completamente.

## Compilación

Con Android SDK 35, JDK 17 y zip, definí ANDROID_HOME y ejecutá `bash android/build.sh`. Para firmar con un certificado existente usá las variables WR_KEY y WR_PASS en un entorno privado. Sin ellas se genera una firma local de depuración. Nunca subas claves al repositorio.

Las pruebas de lógica se ejecutan con `npm test`. Para probar la interfaz desde un navegador en desarrollo usá `npm start` y abrí http://127.0.0.1:8000. La APK funciona sin Node ni un servidor en el teléfono.

Las tres pistas de prueba se sintetizan en el dispositivo. Montserrat se distribuye bajo la licencia incluida en media/OFL.txt.

## YouTube Music en Android

Inicio permite buscar o pegar un enlace de pista o playlist. También podés compartir un enlace con WitchWave desde Android. Sin autorización de Google se abre el buscador web de YouTube Music en una vista separada, sin acceso al reproductor local. Con autorización se consultan los resultados musicales de YouTube Data API. Los enlaces compatibles usan el reproductor oficial de YouTube con el identificador de la app. La disponibilidad depende del sitio, la región, la cuenta y las restricciones de inserción de cada video. Usá el acceso superior a YouTube Music si el sitio requiere abrir su app o iniciar sesión. El minirreproductor controla la música local.
