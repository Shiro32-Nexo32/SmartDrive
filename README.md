# Smart Drive

Launcher y dashboard de conducción para Android en orientación horizontal, pensado para usar el móvil como pantalla multimedia del coche con mínimas distracciones.

## Qué incluye

- **Dashboard horizontal (75 / 25):** panel principal orientado a navegación (75 %) y reproductor multimedia (25 %) con botones grandes.
- **Google Maps:** acceso directo a navegación e indicador de próximo giro leyendo la notificación activa de Maps. Intenta abrir en ventana adyacente (`FLAG_ACTIVITY_LAUNCH_ADJACENT`) con fallback a pantalla completa.
- **Control de Spotify / música:** metadatos en tiempo real (carátula, título, artista, progreso) y controles de reproducción mediante `MediaSessionManager`.
- **Comandos de voz (botón push-to-talk, `es-ES`):**
  - Música: *"reproduce"*, *"pausa"*, *"siguiente"*, *"anterior"*.
  - Navegación: *"llévame a casa"*, *"llévame a \<destino\>"*, *"busca \<lugar\>"*.
  - Modo descanso: *"activa modo descanso"*, *"salir de modo descanso"*.
- **Lectura automática de WhatsApp:** detecta mensajes entrantes individuales vía `NotificationListenerService` (solo en memoria, sin guardar historial) y los lee con `TextToSpeech` coordinando el foco de audio con la música.
- **Modo descanso:** pantalla oscura de bajo deslumbramiento con reloj grande, fecha y temperatura actual (Open-Meteo), activable manualmente, por voz o tras inactividad configurable.

## Requisitos y permisos

- Android 8.0 (API 26) o superior.
- **Acceso a notificaciones:** necesario para leer mensajes de WhatsApp y controlar la sesión multimedia de Spotify.
- **Micrófono (`RECORD_AUDIO`):** se solicita al pulsar el botón de voz.
- **Ubicación aproximada:** opcional, para mostrar la temperatura en el modo descanso.

## Compilación

```bash
./gradlew test lintDebug assembleDebug
```

El APK generado queda en `app/build/outputs/apk/debug/app-debug.apk`.

## Licencia y atribución

Distribuido bajo licencia **Apache 2.0** (ver [`LICENSE`](LICENSE)).  
Basado en la arquitectura y launcher open-source [open-car-project](https://github.com/maldos23/open-car-project) (Apache 2.0).
