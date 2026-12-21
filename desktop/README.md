# WitchMusic para Windows 0.1.0

Primera edición de escritorio para Windows 10/11 (64 bits). Usa una ventana nativa WebView2 y la interfaz WitchUI adaptada al tamaño de escritorio. Incluye biblioteca y reproducción local, favoritos, historial local, cola, controles de audio, letras manuales, accesos a YouTube Music y Spotify mediante las integraciones web existentes. Los datos locales permanecen en el perfil independiente de PC.

No comparte cuentas, caché, descargas ni sesiones con la versión Android. La reproducción en línea depende de servicios y reproductores oficiales externos. No se presenta como paridad completa con la edición nativa de Android. El ejecutable requiere Microsoft Edge WebView2 Runtime.

Compilar: `bash desktop/build.sh` (Go 1.24.4, Python 3 y dependencias del repositorio). La acción de Windows compila y comprueba que la ventana se abre y la interfaz sirve desde el equipo local.
