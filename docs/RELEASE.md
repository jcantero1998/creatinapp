# Release de Android (Play Store) — CreatinApp

Procedimiento manual para generar un AAB firmado, validarlo en un device real y
subirlo a Google Play Console. Pensado para builds locales con JDK 17 sin EAS cloud.

## 0. Pre-requisitos (una sola vez)

- **Cuenta Google Play Console** activa (`https://play.google.com/console/`, 25
  USD de pago único).
- `JAVA_HOME` apuntando al JDK 17.
- `ANDROID_HOME` configurado con `platform-tools`, `build-tools;34.x` y
  `platforms;android-34` instalados.
- Repo clonado y `pnpm install` ejecutado.

## 1. Bumpear versión

Antes de cada release, sube los campos en `app.json`:

```jsonc
{
  "expo": {
    "version": "1.0.0",          // versionName visible al usuario (semver).
    "android": {
      "versionCode": 1,          // entero monotónico. Incrementa SIEMPRE.
      ...
    }
  }
}
```

> **Importante**: Play Console rechaza un AAB con `versionCode` ya publicado.
> Cada release nuevo debe tener un `versionCode` estrictamente mayor.

Si tocas dependencias nativas, regenera la carpeta `android/` con:

```powershell
npx expo prebuild --platform android --no-clean
```

> **No** uses `--clean`: borrarías el patch del `build.gradle` para el signing
> de release (ver paso 2). Si en algún momento haces `--clean`, vuelve a aplicar
> el patch leyendo el repo en `commit bb04be5` o posterior, sección
> `signingConfigs.release`.

## 2. Generar el upload keystore (una sola vez)

Crea el archivo `.jks` que firmará todas las versiones que subas como
**upload key** (Google se encarga del **app signing key** real).

```powershell
# Desde la raíz del repo
& "$env:JAVA_HOME\bin\keytool.exe" -genkeypair -v `
    -keystore android\creatinapp-upload.keystore `
    -alias creatinapp `
    -keyalg RSA -keysize 2048 -validity 10000 `
    -storetype JKS
```

Te pedirá:

1. Contraseña del keystore — apúntala en un gestor de contraseñas.
2. Mismos datos del propietario (nombre, organización, ciudad, país).
3. Contraseña de la clave (puede ser la misma que la del keystore).

> **CRÍTICO**: si pierdes este `.jks` o su contraseña, **no podrás volver a
> publicar updates** de la app en Play Store con el mismo `applicationId`.
> Haz copias seguras (gestor de contraseñas + backup cifrado en disco
> separado).

El archivo `creatinapp-upload.keystore` queda dentro de `android/`, que está
gitignored, así que no se subirá al repositorio.

## 3. Configurar `keystore.properties`

Crea `android/keystore.properties` con el contenido siguiente (usa los datos
del paso 2):

```properties
storeFile=creatinapp-upload.keystore
storePassword=TU_PASSWORD_KEYSTORE
keyAlias=creatinapp
keyPassword=TU_PASSWORD_CLAVE
```

Igual que el `.jks`, este archivo está gitignored por estar dentro de
`android/`. **Nunca lo subas al repo.**

El `android/app/build.gradle` ya está configurado para leer estas propiedades
y firmar el `release` con ellas. Si el archivo falta o `storeFile` está vacío,
el build cae al keystore de debug (útil para pruebas, **inválido para Play
Store**).

## 4. Build del AAB

Desde la raíz del repo:

```powershell
cd android
.\gradlew :app:bundleRelease
```

El AAB resultante quedará en:

```
android\app\build\outputs\bundle\release\app-release.aab
```

Confirma que está firmado con tu upload key:

```powershell
& "$env:JAVA_HOME\bin\keytool.exe" -printcert -jarfile `
    .\app\build\outputs\bundle\release\app-release.aab
```

El SHA-1 debe coincidir con el del `keytool -list -v -keystore
creatinapp-upload.keystore` (no con el del debug).

## 5. Smoke test en device físico

**Antes de subir nada a Play Console**, instala el AAB en un Android real:

```powershell
# Si tienes bundletool instalado
bundletool build-apks --bundle=app-release.aab --output=app-release.apks `
    --ks=android\creatinapp-upload.keystore --ks-key-alias=creatinapp
bundletool install-apks --apks=app-release.apks
```

Alternativa más simple: build un APK universal con
`.\gradlew :app:assembleRelease` (también está firmado) e instálalo con `adb
install android\app\build\outputs\apk\release\app-release.apk`.

Checklist mínimo en device:

- [ ] Onboarding completo sin crashes.
- [ ] Confirmar dosis y ver la racha subir a 1.
- [ ] El recordatorio salta a la hora configurada (poner una hora cercana).
- [ ] Permiso `SCHEDULE_EXACT_ALARM` aceptado.
- [ ] Police follow-up llega si no confirmas.
- [ ] Widget muestra la racha tras anclarlo a la home.
- [ ] Botón "Ya me la tomé" del widget registra la dosis y actualiza.
- [ ] Cambiar tema en Ajustes → Apariencia funciona.
- [ ] Cambiar objetivo en Ajustes → Objetivo persiste tras reiniciar.

## 6. Subida a Play Console

1. Entra en `https://play.google.com/console/`.
2. **Create app**: nombre `CreatinApp`, idioma `Español (España)`, app, gratuita.
3. **Set up your app** (checklist lateral):
   - **App access**: All functionality available without restrictions.
   - **Ads**: No, no contiene anuncios.
   - **Content rating**: completa el cuestionario IARC. Selecciona
     categoría "Utilidad/productividad", responde "No" a todas las preguntas
     sobre contenido. Saldrá como "Everyone" / "PEGI 3".
   - **Target audience**: 18+.
   - **News app**: No.
   - **COVID-19 contact tracing**: No.
   - **Data safety**: ver paso 7.
   - **Government app**: No.
   - **Financial features**: No.
   - **Privacy policy URL**: aloja `docs/PRIVACY.md` como GitHub Pages
     (`https://jcantero1998.github.io/creatinapp/PRIVACY` u otra URL pública)
     y pégala aquí.

4. **Store listing** (paso 8 abajo).
5. **App releases → Internal testing → Create new release**.
6. Sube el `app-release.aab`.
7. Añade al menos 1 tester (tu propio email) en la lista de testers.
8. **Review release** → **Start rollout to Internal testing**.

Una vez aprobado (suele ser inmediato en internal), instala desde el
**link de invitación** que Google te envía y valida en device real.

## 7. Data safety form

Como CreatinApp no recoge **ningún** dato del usuario, la respuesta al
formulario es directa:

- _Does your app collect or share any of the required user data types?_ →
  **No**.

Eso elimina el resto de subpreguntas. Confirma y publica.

## 8. Store listing (textos sugeridos)

**Title** (max 50):

```
CreatinApp — Recordatorio de creatina
```

**Short description** (max 80):

```
Racha diaria, recordatorios y la Creatina Police para no saltarte la dosis.
```

**Full description** (max 4000):

```
CreatinApp es la forma más simple y divertida de no saltarte la dosis diaria
de creatina.

🔥 Racha diaria
Confirma cada día tu toma con un solo toque y ve crecer tu racha. Si fallas,
se reinicia — la presión social funciona.

🚨 Creatina Police
Si pasa la hora y no has confirmado, la Creatina Police te perseguirá con
notificaciones cada vez más dramáticas hasta que cedas. Opcional, pero
muy efectivo.

📊 Estadísticas y logros
Calendario mensual de adherencia, progreso hacia tu objetivo (365 días por
defecto, configurable), XP, niveles (Novato → Natural Plus → Monstruo del
Gym) y logros desbloqueables.

🏠 Widget de pantalla
Anclar el widget a tu pantalla de inicio te deja ver la racha y confirmar
la dosis sin abrir la app.

🌙 Modo claro/oscuro
Sigue el modo del sistema o elige el tuyo en Ajustes → Apariencia.

🔒 100 % offline
Todo se guarda en tu dispositivo. No requiere cuenta, no recoge datos, no
envía nada a ningún servidor. Tu información es tuya.
```

**Category**: Salud y bienestar (Health & Fitness).
**Tags**: creatina, recordatorio, suplemento, racha, hábitos.

**Iconos / arte**:

- Icono Play Store (512×512 PNG): reutiliza `assets/images/icon.png` (ya es
  cuadrado, basta con asegurarse del tamaño).
- Feature graphic (1024×500 PNG): pendiente de diseñar.
- Screenshots phone (≥2, ≤8): captura desde un device real las pantallas Home,
  Stats, Achievements, Settings.

## 9. Exact alarm justification

Cuando Google Play detecta los permisos `SCHEDULE_EXACT_ALARM` /
`USE_EXACT_ALARM` te pedirá justificación. Texto sugerido:

```
La aplicación es un recordatorio diario de un suplemento (creatina) cuyo
beneficio depende de la regularidad de la toma. El usuario configura la hora
exacta a la que quiere ser avisado en Ajustes → Recordatorio diario, y la app
programa una alarma exacta para esa hora. El uso de exact alarms es esencial
para la función principal de la aplicación y se ofrece como opt-out (el
recordatorio se puede desactivar en cualquier momento).
```

## 10. Closed testing → Production

Google exige desde 2024 una fase **Closed testing** con ≥12 testers durante
≥14 días antes de poder publicar en **Production**. Plan:

1. Termina Internal testing con tu propia cuenta + 1-2 más.
2. Crea track **Closed testing → Alpha** con email list de 12+ amigos /
   compañeros.
3. Mantén la app 14 días sin crashes graves.
4. Promueve a **Production** desde Play Console.

## Apéndice — comandos rápidos

```powershell
# Build AAB firmado
cd android; .\gradlew :app:bundleRelease

# Build APK universal firmado (para sideload)
cd android; .\gradlew :app:assembleRelease

# Limpiar todo el output de Gradle
cd android; .\gradlew clean

# Comprobar firma del AAB
& "$env:JAVA_HOME\bin\keytool.exe" -printcert -jarfile `
    android\app\build\outputs\bundle\release\app-release.aab
```
