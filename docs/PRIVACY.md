# Política de Privacidad — CreatinApp

_Última actualización: 12 de junio de 2026_

CreatinApp ("la app") es una aplicación móvil para Android desarrollada por Jon
Cantero ("nosotros") con el propósito de ayudarte a no saltarte tu dosis diaria
de creatina mediante recordatorios locales, una racha de adherencia, logros y
un widget de pantalla de inicio.

## 1. Datos que recogemos

**Ninguno.** CreatinApp es una aplicación 100 % offline:

- No requiere registro ni cuenta de usuario.
- No envía datos personales, de uso, de telemetría, de diagnóstico ni de fallos
  a ningún servidor remoto.
- No utiliza servicios de analítica, publicidad, atribución ni SDKs de
  terceros que recojan información del usuario.
- No accede a la libreta de direcciones, ubicación, micrófono, cámara, fotos
  ni a ningún otro dato sensible del dispositivo.

## 2. Datos que se almacenan en tu dispositivo

Para que la app funcione, almacenamos localmente en la base de datos SQLite y
en el almacenamiento clave-valor de Android los siguientes datos, **siempre
dentro de tu dispositivo y nunca enviados fuera**:

- Tus preferencias (idioma, hora del recordatorio, modo claro/oscuro, objetivo
  de días, activación de la Creatina Police).
- El registro de cada dosis que confirmas (fecha, hora, origen).
- Tu racha actual y mejor racha, XP, nivel y logros desbloqueados.

Puedes **borrar todos estos datos en cualquier momento** desde
`Ajustes → Datos → Borrar historial`, o desinstalando la aplicación.

## 3. Permisos de Android

CreatinApp solicita los siguientes permisos, todos al servicio de la
funcionalidad básica de recordatorio:

| Permiso                                 | Uso                                                                |
| --------------------------------------- | ------------------------------------------------------------------ |
| `POST_NOTIFICATIONS`                    | Mostrar el recordatorio diario y las notificaciones de seguimiento.|
| `SCHEDULE_EXACT_ALARM` + `USE_EXACT_ALARM` | Programar el recordatorio a la hora exacta que tú elijas.       |
| `RECEIVE_BOOT_COMPLETED`                | Reprogramar el recordatorio tras reiniciar el dispositivo.         |
| `VIBRATE`                               | Vibración opcional al sonar el recordatorio.                       |
| `WAKE_LOCK`                             | Mantener el procesador despierto el tiempo justo para emitir la notificación. |

Ninguno de estos permisos se usa para acceder a, leer ni enviar datos
personales.

## 4. Compartición con terceros

Al no recogerse ningún dato del usuario, **no compartimos información con
terceros**. CreatinApp no contiene SDKs publicitarios ni de analítica.

## 5. Menores de edad

La app está dirigida al público general mayor de 13 años. Al no recoger datos,
no aplican obligaciones específicas de COPPA/GDPR-K.

## 6. Cambios en esta política

Si en futuras versiones añadiéramos cualquier forma de recogida de datos
(sincronización en la nube, analítica anónima, etc.), actualizaremos esta
política y solicitaremos tu consentimiento explícito en la app antes de
activarla.

## 7. Contacto

Para cualquier duda relativa a esta política o a tu privacidad, escribe a
**jcantero1998@gmail.com**.
