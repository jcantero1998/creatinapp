# Creatinapp — Ficha de Google Play Store (ES / EN)

## Archivos del paquete de publicación
- **Android App Bundle firmado**: `app\build\outputs\bundle\release\app-release.aab`
- **APK release firmado (verificación)**: `app\build\outputs\apk\release\app-release.apk`
- **Icono (512×512 PNG)**: `store-assets/icon_512x512.png`
- **Gráfico de funciones (1024×500 PNG)**: `store-assets/feature_graphic_1024x500.png`
- **Capturas de móvil**: `store-assets/phone_01_home.png`, `phone_02_metrics_summary.png`, `phone_03_metrics_analysis.png`, `phone_04_reminders.png`
- **Política de privacidad (ES + EN)**: `store-assets/privacy-policy.html` *(súbela a GitHub Pages / Netlify para obtener la URL pública que pide Play Console)*

> **IMPORTANTE**: Guarda una copia segura de `upload-keystore.jks` y `keystore.properties` fuera del repositorio (nunca los subas a Git). Los necesitarás para todas las futuras actualizaciones de la app.

---

## Datos básicos en Play Console
- **Nombre de la app**: `Creatinapp`
- **Application ID (paquete)**: `com.creatineapp.android`
- **Categoría**: Salud y bienestar (*Health & Fitness*)
- **Etiquetas**: Fitness, Recordatorios, Suplementación, Hábitos
- **Versión actual**: `1.1.1` (`versionCode = 3`)
- **Idiomas**: Español (`es-ES`) e Inglés (`en-US`)
- **Clasificación de contenido**: PEGI 3 / Everyone
- **Audiencia objetivo**: Adultos (18+)
- **Anuncios**: No
- **Compras dentro de la app**: No

---

## Ficha en Español (`es-ES`)

### Título (máx. 30 caracteres)
`Creatinapp`

### Descripción breve (máx. 80 caracteres)
`Recordatorios inteligentes, rachas, métricas y stock para tu creatina diaria.` *(77 caracteres)*

### Descripción completa (máx. 4000 caracteres)
`Creatinapp te ayuda a no olvidarte nunca de tu dosis diaria de creatina con una interfaz sencilla, rápida e intuitiva.

• Recordatorios que sí funcionan
Programa tu hora principal y días activos (L–D). Activa la insistencia inteligente para recibir avisos extra hasta marcar la toma, define un horario de silencio ("No molestar") y usa el modo pausa/vacaciones sin romper tu racha.

• Acciones rápidas sin abrir la app
Marca tu toma como "Tomada" o "Posponer" directamente desde la notificación, usa el widget de pantalla de inicio, el acceso rápido en el panel de Android (Quick Settings) o los atajos al mantener pulsado el icono.

• Humor personalizable
Elige entre Modo Gymbro, Sarcástico, Motivador o Aleatorio gracioso, silencia las frases que no te gusten y añade tus propias frases personalizadas.

• Métricas claras y control de stock
Consulta tu racha actual, mejor racha, adherencia (7 días, 30 días e histórico), gráfica semanal de 8 semanas, calendario mensual interactivo (con registro atrasado), hora habitual de toma con sugerencia inteligente, logros y control de stock del bote con alerta de reposición e historial de botes terminados.

• Mantenimiento o fase de carga
Configura gramos por toma y usa el paso automático de fase de carga (5, 6 o 7 días) a mantenimiento.

• Privacidad total y bilingüe
Tus datos se guardan 100% en tu dispositivo, sin cuentas, sin anuncios y sin servidores externos. Exporta o importa tu copia de seguridad en JSON o CSV cuando quieras. Disponible en Español e Inglés.`

### Notas de la versión (`1.1.1`)
`Renombramos la aplicación a Creatinapp en toda la interfaz, widget de inicio y notificaciones.`

### Notas de la versión (`1.0.0`)
`Primera versión de Creatinapp: recordatorios con insistencia inteligente y horario de silencio, tonos de humor ES/EN, métricas y calendario mensual, control de stock con historial de botes, widget de inicio, ajuste rápido de Android y copias de seguridad JSON/CSV.`

---

## Listing in English (`en-US`)

### Title (max 30 chars)
`Creatinapp`

### Short description (max 80 chars)
`Smart creatine reminders, streaks, metrics, and tub stock tracking.` *(67 chars)*

### Full description (max 4000 chars)
`Creatinapp helps you stay consistent with your daily creatine dose using a clean, fast, and intuitive interface.

• Smart reminders that actually work
Set your main reminder time and active days. Enable smart persistence for follow-up alerts until you log your dose, set quiet hours, and pause for vacations without breaking your streak.

• One-tap logging anywhere
Mark your dose as "Taken" or "Snooze" straight from the notification, use the home screen widget, Android Quick Settings tile, or app icon shortcuts.

• Fun, customizable tone
Pick between Gymbro mode, Sarcastic, Motivational, or Random funny phrases. Mute lines you don't like and add your own custom reminders.

• Clear metrics & tub stock tracking
Track your current and best streak, adherence (7d, 30d, all-time), 8-week consistency chart, interactive monthly calendar, usual intake time with smart reminder suggestions, achievements, and automatic tub stock tracking with refill history.

• Maintenance or loading phase
Adjust grams per dose and automatically switch from loading phase (5, 6, or 7 days) to maintenance.

• Private, offline, bilingual
All data stays 100% on your device — no account, no ads, no tracking. Export and import JSON backups or CSV history anytime. Available in English and Spanish.`

### Release notes (`1.1.1`)
`Renamed the app to Creatinapp across the entire interface, home screen widget, and notifications.`

### Release notes (`1.0.0`)
`Initial release of Creatinapp: smart reminders with quiet hours and vacation pause, funny ES/EN messages, streaks & metrics dashboard, tub stock tracking with history, home screen widget, Quick Settings tile, and JSON/CSV backup.`

---

## Seguridad de datos (*Data Safety*)
- **¿Recopila o comparte datos de usuario?** **No.**
- Todos los registros, ajustes y frases se almacenan únicamente en el dispositivo mediante Android DataStore.
- No hay analíticas, ni SDK de publicidad, ni cuentas de usuario, ni envío de datos a servidores.
- La exportación JSON/CSV es completamente manual mediante el selector de archivos de Android (SAF).

## Permisos y declaración en Play Console
- `POST_NOTIFICATIONS`: enviar recordatorios diarios y alertas de stock bajo.
- `RECEIVE_BOOT_COMPLETED`: reprogramar el recordatorio tras reiniciar el móvil.
- `VIBRATE`: vibración opcional en notificaciones prioritarias.
- `SCHEDULE_EXACT_ALARM`: permite avisos puntuales al minuto. En Play Console puede solicitarse justificación en *Exact alarm permissions* (app de recordatorios personales de salud/hábitos). Si Google Play prefiere omitirlo, basta eliminar esa línea de `AndroidManifest.xml`: la app ya hace fallback automático a `setAndAllowWhileIdle()`.

## Pasos rápidos en Google Play Console
1. Pulsa **Crear aplicación** → Nombre: `Creatinapp`, Idioma predeterminado: `Español (España)` o `Inglés (EE. UU.)`, Tipo: `App`, Gratis.
2. En **Política de privacidad**, pega la URL pública donde alojes `store-assets/privacy-policy.html`.
3. Completa **Seguridad de datos**, **Clasificación de contenido**, **Público objetivo** y **Anuncios** usando la guía de arriba.
4. En **Ficha principal de Play Store**, sube `icon_512x512.png`, `feature_graphic_1024x500.png` y las capturas `phone_01_home.png` – `phone_04_reminders.png`, y pega los textos en ES (y añade traducción en `en-US`).
5. En **Pruebas internas** (o **Producción**), crea una versión y sube `app\build\outputs\bundle\release\app-release.aab`.
6. Revisa y envía a revisión. *(Nota: las cuentas personales nuevas en Google Play requieren una prueba cerrada con testers durante 14 días antes de abrir Producción.)*
