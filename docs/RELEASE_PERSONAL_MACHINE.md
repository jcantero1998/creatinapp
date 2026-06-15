# Build release de CreatinApp en máquina local

Guía para generar el AAB firmado en una máquina personal (Windows, macOS o Linux).
Una vez tengas el AAB firmado, los pasos de subida a Play Console son los mismos
que en [`RELEASE.md`](./RELEASE.md) (secciones 5-10).

## 0. Software requerido

Todo cabe holgadamente en un equipo con **>20 GB libres** en el volumen del proyecto.

| Componente | Versión | Notas |
|------------|---------|-------|
| **Node.js** | 22.22.3 LTS | usa `nvm` o `volta` para fijar la versión |
| **pnpm** | última estable | `npm install -g pnpm` |
| **JDK** | OpenJDK 17.0.19 (Temurin) | [adoptium.net](https://adoptium.net/) o `winget install EclipseAdoptium.Temurin.17.JDK` |
| **Android Studio** | Iguana o superior | para descargar SDK + NDK |
| **Android SDK Platform** | `android-35` y `android-36` | desde SDK Manager |
| **Android Build Tools** | `35.0.0` y `36.0.0` | desde SDK Manager |
| **NDK** | `27.1.12297006` | exacta, otras versiones rompen el codegen |
| **CMake** | `3.22.1` | exacta, lo provee el NDK pack |

Variables de entorno (Windows):

```powershell
[Environment]::SetEnvironmentVariable('JAVA_HOME', 'C:\Program Files\Eclipse Adoptium\jdk-17.0.19.7-hotspot', 'User')
[Environment]::SetEnvironmentVariable('ANDROID_HOME', "$env:LOCALAPPDATA\Android\Sdk", 'User')
[Environment]::SetEnvironmentVariable('ANDROID_SDK_ROOT', "$env:LOCALAPPDATA\Android\Sdk", 'User')
$env:Path += ";$env:ANDROID_HOME\platform-tools;$env:ANDROID_HOME\emulator;$env:JAVA_HOME\bin"
```

(En macOS/Linux usa los equivalentes en `~/.zshrc` o `~/.bashrc`.)

Verifica que todo responde:

```powershell
node --version           # v22.22.3
pnpm --version
java -version            # openjdk version "17.0.19"
adb --version            # Android Debug Bridge
ls $env:ANDROID_HOME\ndk # debe listar 27.1.12297006
```

## 1. Clonar y preparar el proyecto

```powershell
git clone https://github.com/jcantero1998/creatinapp.git
cd creatinapp
git checkout main          # o la rama del release
pnpm install               # respeta pnpm-lock.yaml
```

## 2. Generar el upload keystore (una sola vez)

**Imprescindible para Play Store**. Si ya generaste uno en otra máquina y lo
guardaste, salta a la sección 3.

```powershell
cd android
& "$env:JAVA_HOME\bin\keytool.exe" -genkeypair -v `
    -keystore creatinapp-upload.keystore `
    -alias creatinapp `
    -keyalg RSA -keysize 2048 -validity 10000 `
    -storetype JKS
```

Apunta en un gestor de contraseñas:

- Password del **keystore**.
- Password de la **key**.
- Ruta del `.jks`.

> **CRÍTICO**: si pierdes este `.jks` o sus contraseñas no podrás volver a
> publicar updates de la misma app en Play Store. Haz copia cifrada en disco
> externo + en gestor de contraseñas.

## 3. Configurar `android/keystore.properties`

Crea el archivo (gitignored, NO se sube al repo):

```properties
storeFile=creatinapp-upload.keystore
storePassword=TU_PASSWORD_KEYSTORE
keyAlias=creatinapp
keyPassword=TU_PASSWORD_KEY
```

`android/app/build.gradle` lo lee automáticamente para el build `release`.

## 4. Build del AAB

Desde la raíz del repo:

```powershell
cd android
.\gradlew :app:bundleRelease --no-daemon
```

> Si quieres APK universal (para sideload de testing antes de subir a Play):
> ```powershell
> .\gradlew :app:assembleRelease --no-daemon
> ```

### Outputs

```
android\app\build\outputs\bundle\release\app-release.aab      <-- subir a Play
android\app\build\outputs\apk\release\app-release.apk         <-- sideload testing
```

### Build con 1 sola arquitectura (más rápido, para testing)

Si solo necesitas probar en un dispositivo arm64-v8a (la mayoría de móviles
modernos), puedes ajustar `android/gradle.properties` a:

```properties
reactNativeArchitectures=arm64-v8a
```

Para Play Store **production** debes usar:

```properties
reactNativeArchitectures=arm64-v8a,armeabi-v7a,x86,x86_64
```

Esto produce un AAB universal del que Play Console extrae splits por ABI
automáticamente.

## 5. Verificar la firma

```powershell
& "$env:JAVA_HOME\bin\keytool.exe" -printcert -jarfile `
    .\app\build\outputs\bundle\release\app-release.aab
```

El SHA-1 debe coincidir con:

```powershell
& "$env:JAVA_HOME\bin\keytool.exe" -list -v -keystore creatinapp-upload.keystore -alias creatinapp
```

Si en lugar de tu SHA-1 ves el del debug keystore (Android default), revisa
`android/keystore.properties` (paso 3).

## 6. Smoke test antes de subir

Instala el APK universal en tu móvil con USB debugging:

```powershell
adb install -r .\app\build\outputs\apk\release\app-release.apk
```

Recorre el checklist de `RELEASE.md` sección 5 (onboarding, racha, recordatorio,
exact alarm, widget, etc.).

## 7. Subida a Play Console

Continúa con [`RELEASE.md`](./RELEASE.md) sección 6 en adelante.

## Apéndice — excepciones Defender recomendadas (Windows)

Acelera el build de Gradle y CMake:

```powershell
# Requiere PowerShell admin
Add-MpPreference -ExclusionPath "$env:USERPROFILE\.gradle"
Add-MpPreference -ExclusionPath "$env:USERPROFILE\creatinapp\android\app\build"
Add-MpPreference -ExclusionPath "$env:USERPROFILE\creatinapp\android\app\.cxx"
Add-MpPreference -ExclusionPath "$env:USERPROFILE\AppData\Local\Android"
```

## Apéndice — troubleshooting

### `mapReleaseSourceSetPaths FAILED` / immutable workspace modified

Causa: race condition entre workers de Gradle, o antivirus escribiendo en el
workspace tras la extracción.

```powershell
# 1. Borrar el workspace afectado (la ruta exacta sale en el error)
Remove-Item -Recurse -Force "$env:USERPROFILE\.gradle\caches\9.3.1\transforms\<HASH>"
# 2. Relanzar con un solo worker
cd android; .\gradlew :app:bundleRelease --no-daemon --max-workers=1
# 3. Si persiste, configura excepción Defender (apéndice anterior)
```

### `Out of memory` durante CMake

Si tu equipo tiene poca RAM (<16 GB), edita `android/gradle.properties`:

```properties
org.gradle.jvmargs=-Xmx4g -XX:MaxMetaspaceSize=1g -Dfile.encoding=UTF-8
```
