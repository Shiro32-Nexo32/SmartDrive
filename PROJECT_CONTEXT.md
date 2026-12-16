# PROJECT_CONTEXT.md — Smart Drive

## 1. Visión del proyecto
**Smart Drive** es una aplicación Android nativa (horizontal obligatoria) diseñada para convertir un teléfono Android en una pantalla multimedia de coche con mínimas distracciones, partiendo de la base open-source `maldos23/open-car-project` (licencia Apache 2.0).

## 2. Decisiones cerradas
- **Plataforma:** Android nativo (Kotlin + Jetpack Compose + Material 3).
- **Identidad:** `applicationId = "com.smartdrive"`, nombre visible `Smart Drive` (manteniendo temporalmente el namespace interno `org.opencarproject.launcher`).
- **Dispositivo objetivo:** Móvil principal actual (orientación horizontal forzada y `resizeableActivity="true"` para multiventana).
- **Presupuesto:** **0 €** de coste adicional de desarrollo y **0 €** mensuales de operación (sin backend propio, sin suscripciones, sin APIs de pago).
- **Navegación:** Google Maps mediante Intents / URLs (`google.navigation:q=...` y `geo:0,0?q=...`, `0 €`, sin Maps SDK de pago) con `FLAG_ACTIVITY_LAUNCH_ADJACENT` y fallback automático a pantalla completa + tarjeta de próximo giro leyendo notificaciones activas de Maps.
- **Música:** Spotify controlado mediante `MediaSessionManager` (`MediaSessionSource`: play, pausa, siguiente, anterior). Opción de Spotify App Remote SDK (0 €) reservada para fases posteriores si se requieren URIs de playlists por voz.
- **Voz:** Activación exclusivamente por botón de micrófono (`SpeechRecognizer` en `es-ES`) + parser local determinista por reglas (`VoiceCommandParser`, sin LLMs).
- **Mensajería:** Solo **WhatsApp** (`com.whatsapp` y `com.whatsapp.w4b`) mediante `LauncherNotificationListener` + `WhatsAppNotificationParser` + `WhatsAppReader` + `AudioCoordinator` (`TextToSpeech` `es-ES` con cola FIFO y foco de audio transitorio). Privacidad estricta: procesamiento solo en memoria, sin guardar historial ni enviarlo a IA; grupos silenciados por defecto.
- **Modo descanso:** Pantalla oscura de bajo deslumbramiento (`RestModeScreen`) con reloj grande, fecha en español y temperatura actual (`WeatherSource` / `api.open-meteo.com`, gratuita sin API key), activable manualmente desde el dock, por voz o automáticamente tras inactividad configurable cuando no hay navegación activa.
- **Traducciones activas:** Inglés (`res/values/strings.xml`) y Español (`res/values-es/strings.xml`).
- **Fuera del MVP:** Cámara trasera, clonación de voz, reproducción automática de audios de WhatsApp, escucha continua por palabra clave.

## 3. Estado de los módulos del MVP
- **Bloque 1 — Base, identidad y layout 75/25 (Completado):**
  - `applicationId` actualizado a `com.smartdrive` y nombre visible `Smart Drive`.
  - Módulos de radio CAN / root ADB desactivados: `QfVehicleBridge`, `ReverseOverlay` y `EmbeddedMapCard` (con fallback seguro a `NavigationCard` en layouts persistidos).
  - Plantilla inicial `LayoutDefinition.DEFAULT` configurada en **75 % Navegación** (9/12 columnas) y **25 % Música** (3/12 columnas) + lanzamiento de Maps con `FLAG_ACTIVITY_LAUNCH_ADJACENT` y fallback.
- **Bloque 2 — Control por voz (Completado):**
  - `core/pure/VoiceCommandParser.kt` (+ `VoiceCommandParserTest.kt`): comandos en `es-ES` para música (`reproduce`, `pon música`, `pausa`, `para`, `continúa`, `siguiente`, `anterior`), Google Maps (`llévame a casa`, `navega a casa`, `llévame a <destino>`, `navega a <destino>`, `busca <lugar>`) y Modo Descanso (`activa modo descanso`, `modo descanso`, `salir de modo descanso`, `volver`).
  - `voice/VoiceCommandController.kt` + `presentation/voice/VoiceComponents.kt`: botón grande de micrófono en el dock (`RECORD_AUDIO` en runtime) y banner visual de estado/confirmación/error.
- **Bloque 3 — WhatsApp + `AudioCoordinator` (Completado):**
  - `audio/AudioCoordinator.kt`: `TextToSpeech` (`es-ES`) con cola FIFO y `AudioFocusRequest` (`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK` / `AUDIOFOCUS_GAIN_TRANSIENT`) para atenuar/pausar y restaurar Spotify sin solapar locuciones.
  - `core/pure/WhatsAppNotificationParser.kt` (+ `WhatsAppNotificationParserTest.kt`) y `whatsapp/WhatsAppReader.kt`: extracción estrictamente en RAM, filtrado de llamadas/resúmenes (`"X mensajes nuevos"`) y grupos por defecto, anunciando `"Mensaje de <remitente>: <texto>"` cuando Smart Drive está activo.
- **Bloque 4 — Modo Descanso y Ajustes Smart Drive (Completado):**
  - `core/pure/RestModePolicy.kt` (+ `RestModePolicyTest.kt`) y `presentation/restmode/RestModeScreen.kt`: reloj grande, fecha en español, temperatura Open-Meteo, botón de micrófono y retorno por toque/botón, con activación manual, por voz o por inactividad sin navegación activa.
  - `presentation/settings/SettingsSheet.kt` + `SettingsDataSource.kt`: sección **Smart Drive** persistida (dirección «Casa», lectura automática de WhatsApp, incluir grupos, velocidad TTS con botón de prueba y modo descanso automático + minutos de inactividad).
