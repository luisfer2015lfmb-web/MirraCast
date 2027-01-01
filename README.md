# MirraCast

![Android](https://img.shields.io/badge/Android-7.0%20–%2017-38E8FF?style=for-the-badge&logo=android&logoColor=0B0E14)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-2EE6A6?style=for-the-badge&logo=kotlin&logoColor=0B0E14)
![Video](https://img.shields.io/badge/V%C3%ADdeo-H.264%20Hardware%20%2B%20Fallback-1C2535?style=for-the-badge)
![Audio](https://img.shields.io/badge/Audio-PCM%2048%20kHz%20Est%C3%A9reo-1C2535?style=for-the-badge)
![Sin anuncios](https://img.shields.io/badge/Sin%20anuncios-100%25%20Directo-2EE6A6?style=for-the-badge)

**MirraCast** convierte cualquier móvil o tablet Android en un receptor inalámbrico para transmitir y recibir la pantalla **y el audio interno** de otro dispositivo Android en tiempo real, sin cables, sin servidores externos, sin cuentas y **sin anuncios**.

---

## Funciones principales

- **Transmisión de vídeo H.264 por hardware:** baja latencia con perfil *Baseline*, sin B-frames y renderizado directo en `SurfaceView`.
- **Respaldo automático del codificador (3 niveles):** si un dispositivo rechaza la configuración de baja latencia (`HW-LowLatency`), cambia automáticamente a un perfil compatible por hardware (`HW-Compatible`) o por software (`SW-Fallback`).
- **Audio interno fluido (Android 10+):** captura estéreo PCM 48 kHz de apps y juegos compatibles (`AudioPlaybackCaptureConfiguration`) con:
  - **Buffer de captura ampliado (~160 ms)** y prioridad de hilo de audio en el emisor.
  - **Jitter buffer dedicado (~120 ms, tope 340 ms)** en el receptor con escrituras bloqueantes alineadas y silencio por volumen sin chasquidos.
  - Interruptor rápido en **Transmitir** y **Ajustes**.
- **Compatibilidad total con Android 17 (API 37):** soporte y solicitud en tiempo de ejecución del nuevo permiso `ACCESS_LOCAL_NETWORK`, con accesos directos a los ajustes de la app si está denegado.
- **Enrutamiento inteligente Wi-Fi / LAN:** el emisor enlaza el socket TCP directamente a la interfaz Wi-Fi o zona Wi-Fi que coincide con la subred del receptor, evitando fugas hacia datos móviles (común en funciones como Wi-Fi+ o cambio automático de red).
- **Descubrimiento automático en red local:** mDNS (`NsdManager`) usando `ServiceInfoCallback` en Android 14+ con *fallback* a `resolveService` y `MulticastLock`, además de indicador de estado mDNS en el receptor.
- **Conexión manual por IP:** ideal en redes con aislamiento mDNS o zonas Wi-Fi compartidas, con historial de destinos recientes.
- **Seguridad con PIN opcional:** exige un código de 4 dígitos para evitar conexiones no deseadas.
- **Modo Receptor a pantalla completa:** mantiene la pantalla y el Wi-Fi activos (`WifiLock` de baja latencia) con controles flotantes auto-ocultables para ajustar/llenar pantalla, girar 90°, **silenciar/activar sonido**, refrescar imagen (*keyframe*) y desconectar.
- **Perfiles y estadísticas en vivo:** *Ahorro* (480p · 24 FPS), *Fluidez* (540p · 30 FPS), *Equilibrado* (720p · 60 FPS) y *Alta calidad* (1080p · 60 FPS), tasa de bits configurable (1–12 Mbps) y telemetría en tiempo real (FPS, Mbps, latencia RTT y resolución).
- **Servicio en segundo plano estable:** compatible con Android 14+ (`mediaProjection`) con botón de detención directa desde la notificación.
- **Diagnóstico integrado e historial local:** registro de eventos sin datos sensibles guardado localmente en la app (sin permisos de almacenamiento, rotación automática de los últimos 20 reportes), con visor, botón **Copiar reporte** y acceso directo para abrir un *issue* en GitHub desde el banner de error o **Ajustes**.

---

## Cómo usarla

1. Instala el APK de **MirraCast** en ambos dispositivos Android y conéctalos a la **misma red Wi-Fi** (o activa la zona Wi-Fi en uno de ellos).
2. En el dispositivo que mostrará la imagen, entra en **Recibir**, pulsa **Iniciar receptor** y concede el permiso de **red local** si usas Android 17.
3. En el otro dispositivo, abre **Transmitir**, elige el receptor en la lista (o escribe su IP y puerto), acepta los permisos y selecciona **Toda la pantalla** si Android lo solicita.

---

## Requisitos y compatibilidad

- **Android 7.0 (API 24) hasta Android 17 (API 37)** para transmisión de vídeo (compatible con todas las arquitecturas: ARM64, ARM32, x86 y x86_64).
- **Android 10 (API 29) o superior** en el emisor para transmitir audio interno *(las apps con protección DRM pueden bloquear la captura de sonido por políticas de Android)*.
- **Android 17 (API 37):** concede el permiso de acceso a la red local cuando la app lo solicite.
- *Consejo:* si un router tiene **aislamiento de clientes / AP** activo o un teléfono tiene ahorro de batería agresivo, desactívalo para mantener la conexión local estable.
- *Nota:* los receptores oficiales de **Chromecast** y **Miracast** requieren licencias o privilegios del sistema; MirraCast funciona directamente entre dispositivos Android con la app instalada e incluye un acceso directo a los ajustes de pantalla inalámbrica del sistema.

---

## Descargas e historial de versiones

- Los archivos `.apk` listos para instalar se publican en la sección **Releases** de este repositorio.
- Consulta los cambios de cada versión en [`CHANGELOG.md`](CHANGELOG.md).

## Compilación automática (GitHub Actions)

El flujo `.github/workflows/build-apk.yml` compila el APK con versionado dinámico (`versionCode` y `versionName`), genera el tag `v1.0.x`, actualiza `CHANGELOG.md` y publica el Release automáticamente en cada cambio de código. Los cambios solo de documentación (`README.md`, `CHANGELOG.md`, `**.md`, `.gitignore`) se ignoran para no generar versiones innecesarias.
