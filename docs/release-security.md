# Verificación de distribución · 1.1.7

**Powered By The Covenant · WitchUI 4**

Inspección del binario de la [release v1.1.7](https://github.com/TC-KANE/WitchMusic/releases/tag/v1.1.7). Esta revisión comprueba identidad criptográfica e integridad; no reemplaza el análisis antimalware ni equivale a la aprobación de Google o Microsoft.

## Android

- Identificador de paquete: `com.covenantdevs.witchwave.nativeplayer`.
- Firma APK v2 y v3: válida (comprobada con `apksigner verify --verbose --print-certs`).
- Aplicación no depurable: `android:debuggable=false`.
- Certificado SHA-256: `00f574dd21f78b69f5619fb6d5bd9fd9bf7b7734cb4ff8ea23999e2ccd13a8a9`.
- SHA-256 de WitchMusic.apk: `5e4632b42ba0819b4fd77b2200afe59736ee81e083e52bd64d63ade5241f0b3a`, coincide con el activo publicado en GitHub.

El reproductor utiliza permisos de audio y red, y opcionalmente funciones de letras flotantes, almacenamiento y dispositivos asociados. El permiso de instalación de APK proviene del motor base y merece una revisión de las rutas de actualización antes de retirarlo.

Play Protect puede solicitar analizar una APK descargada fuera de Google Play, incluso si su firma es válida. Elegí **Analizar app** y mantené la protección activa. Si Google detecta una amenaza, no instales el archivo y revisá el resultado. [Ayuda de Play Protect](https://support.google.com/googleplay/answer/2812853).

## Windows

- Archivo inspeccionado: WitchMusic.exe.
- SHA-256 del ejecutable: `e1afab8d0839b41e41917f23790500f815b6c56e6cd550fed17c0bed7e41a249`.
- Firma Authenticode: no presente en la versión inspeccionada.

SmartScreen evalúa la reputación del archivo y su editor. Una firma de confianza y consistencia de editor pueden reducir avisos, pero no garantizan eliminar todos los avisos de una nueva versión. Si Windows detecta una amenaza real, no ejecutes el archivo. [Documentación de Microsoft sobre SmartScreen](https://learn.microsoft.com/windows/apps/package-and-deploy/smartscreen-reputation).

## Distribución

Descargá únicamente desde el repositorio original. Usá `SHA256SUMS.txt` de cada release para comprobar la descarga. Los certificados de Android se mantienen entre actualizaciones; nunca se publican las claves privadas. Para Windows, una firma Authenticode de confianza requiere un proveedor y una identidad de editor verificados.

## Actualización Windows 0.3.8

[Release de escritorio](https://github.com/TC-KANE/WitchMusic/releases/tag/desktop-v0.3.8). SHA-256 de WitchMusic.exe: `0cdc94ec070dbeb707841cd50506316b92af93f97be7bd836f39c3c1ab04842c`, igual al ejecutable compilado. Authenticode: pendiente (sin editor de confianza). [Compilación y prueba de arranque correctas](https://github.com/TC-KANE/WitchMusic/actions/runs/53319938757). Android conserva v1.1.7.
