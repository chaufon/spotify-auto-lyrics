# Spotify Auto Lyrics

[English](README.md) · **Español**

Una app de Android que abre sola la letra de Spotify en pantalla completa cada vez que cambia la canción. Deja Spotify en la pantalla de reproducción (Now Playing) y la letra sigue a la música.

<a href="media/demo.mp4"><img src="media/demo-poster.jpg" width="240" alt="Demo: cambia la canción y la letra se abre sola"></a>

[Ver la demo (17 s)](media/demo.mp4): cambia la canción, Auto Lyrics desplaza la pantalla de reproducción hasta la tarjeta de la letra y la abre en pantalla completa.

## Cómo funciona

1. Spotify avisa a las demás apps del teléfono cada vez que empieza una canción nueva ("Estado de transmisión del dispositivo").
2. Auto Lyrics espera un momento, busca el botón de la letra en la pantalla de reproducción de Spotify y lo toca, mediante un servicio de accesibilidad de Android. Si la canción no tiene letra, vuelve a subir la pantalla de reproducción para que se vean el título y el artista.
3. Cuando la misma canción vuelve a empezar (Anterior, adelantar o retroceder al inicio, o repetir) con la letra a pantalla completa abierta, Auto Lyrics la cierra y la vuelve a abrir, para que siga la canción desde el principio.

Lee el nombre del botón de la letra desde los propios textos de Spotify, así que funciona en cualquier idioma que Spotify admita. Solo actúa con canciones; ignora los anuncios y los episodios de podcast. Una actualización de Spotify puede cambiar sus pantallas y hacer que la app deje de funcionar hasta que reciba una actualización.

Auto Lyrics no tiene permiso de internet. Nada sale del teléfono.

## Qué necesitas

- Un teléfono con Android 11 o más reciente.
- Spotify, con **Configuración → Reproducción → Estado de transmisión del dispositivo** activado.

## Instalar

Elige una forma. Obtainium es la más fácil para recibir actualizaciones. Algunos pasos parecen raros para una app; [Por qué estos pasos](#por-qué-estos-pasos) explica cada uno.

### Opción A: Obtainium (con actualizaciones)

[Obtainium](https://github.com/ImranR98/Obtainium) instala apps directamente desde su página de GitHub y te avisa cuando sale una versión nueva.

1. Instala Obtainium desde su [página de versiones](https://github.com/ImranR98/Obtainium/releases/latest) (elige el archivo que termina en `.apk`).
2. Abre Obtainium, toca **Añadir**, pega `https://github.com/chaufon/spotify-auto-lyrics` y toca **Añadir**.
3. Toca **Instalar**. La primera vez, Android pide permitir que Obtainium instale apps: activa **Permitir desde esta fuente** (o **Confiar en esta fuente**), vuelve atrás y toca **Instalar** otra vez.
4. Si Play Protect muestra "Se recomienda analizar la app", toca **Analizar app**, o toca **Más detalles → Instalar sin analizar** y confirma con tu huella o PIN. Si el análisis o la instalación fallan, vuelve atrás y toca **Instalar** otra vez.
5. Sigue con [Configurar](#configurar).

### Opción B: descargar el APK

1. En el teléfono, descarga [auto-lyrics.apk](https://github.com/chaufon/spotify-auto-lyrics/releases/latest/download/auto-lyrics.apk).
2. Ábrelo desde la app Archivos o desde la notificación de descarga y toca **Instalar**. Si Android lo pide, permite que esa app instale apps desconocidas, vuelve atrás y toca **Instalar**.
3. Sigue con [Configurar](#configurar).

Para una versión nueva, repite los dos pasos. Tu configuración se mantiene.

### Si Google Play Protect bloquea la instalación

Play Protect puede detener la instalación con "Se bloqueó la app para proteger tu dispositivo", porque la app usa un servicio de accesibilidad. Desactiva su análisis solo para la instalación:

1. Abre Play Store, toca tu foto de perfil → **Play Protect** → el ícono de engranaje.
2. Desactiva **Analizar apps con Play Protect**.
3. Instala Auto Lyrics otra vez.
4. Vuelve a activar **Analizar apps con Play Protect**.

## Configurar

1. Abre **Configuración → Accesibilidad → Auto Lyrics** y actívalo. En Android 13 o más reciente, Android muestra "Configuración restringida" la primera vez.
2. Si pasa eso: abre **Configuración → Apps → Auto Lyrics**, toca el menú de tres puntos, luego **Permitir configuración restringida**, y confirma con tu huella o PIN. Después repite el paso 1.
3. En Spotify, activa **Configuración → Reproducción → Estado de transmisión del dispositivo**.
4. Pon una canción, abre la pantalla de reproducción y pasa a la siguiente canción. La letra se abre después de unos 2 segundos.

La pantalla de Auto Lyrics muestra **Ready** cuando todo está listo. Si falta algo, muestra **Setup needed** con botones que te llevan a la página de configuración correcta. (La app está en inglés.)

## Por qué estos pasos

Auto Lyrics se comparte directamente desde GitHub, no a través de Play Store. Android tiene cuidado con las apps de fuera de la tienda, y aún más con las que usan un servicio de accesibilidad, por eso aparecen algunos avisos extra.

**Permitir que esta app instale apps desconocidas.** Android solo instala apps desde Play Store hasta que permites que otra app lo haga. El permiso es por app: Chrome o Archivos para el APK, Obtainium para la opción A. Puedes quitarlo después en **Configuración → Apps → Acceso especial de apps → Instalar apps desconocidas**.

**Play Protect: "Se recomienda analizar la app".** Play Protect nunca ha visto una app que no viene de Play Store. **Analizar app** envía el APK a Google para revisarlo; **Instalar sin analizar** lo deja en el teléfono. Las dos opciones funcionan. El aviso vuelve a salir en cada actualización; respóndelo en unos minutos, o la instalación se vence y tienes que tocar **Actualizar** otra vez. La huella o el PIN demuestran que fuiste tú, y no otra app, quien eligió.

**Play Protect: "Se bloqueó la app para proteger tu dispositivo".** Las apps de estafa usan servicios de accesibilidad para leer la pantalla y tocar por ti, así que Play Protect puede rechazar cualquier app así que venga de fuera de la tienda. Desactivar el análisis deja pasar la instalación; vuelve a activarlo justo después.

**Configuración restringida.** En Android 13 o más reciente, Android desactiva el interruptor de accesibilidad para las apps instaladas desde fuera de una tienda de apps, para que una app de estafa no pueda convencerte de activarlo con un solo toque. **Permitir configuración restringida** le dice a Android que elegiste esta app tú mismo. Solo hace falta una vez.

**El servicio de accesibilidad.** Es la única forma en que una app de Android puede tocar un botón dentro de otra app. Auto Lyrics lo usa para tocar el botón de la letra de Spotify, y solo escucha a Spotify: las pantallas de otras apps nunca le llegan.

**Estado de transmisión del dispositivo.** Spotify avisa a otras apps de los cambios de canción solo cuando esto está activado, y viene desactivado. Sin esto, Auto Lyrics no sabe cuándo cambia la canción.

**Actualizaciones.** Cada versión está firmada con la misma clave, así que una versión nueva se instala encima de la anterior y tu configuración se mantiene. Android rechaza una actualización firmada con otra clave.

## Uso

El interruptor de arriba activa o desactiva Auto Lyrics. Debajo, la pantalla muestra cuándo llegó de Spotify la información de la última canción.

Opciones, en **When to open**:

- **Wait before opening** (esperar antes de abrir): de 1 a 5 segundos, 2 por defecto. Cuánto espera la app antes de buscar el botón de la letra, y otra vez antes de tocarlo. Súbelo si en un teléfono lento la letra a veces no se abre.
- **When Now Playing opens** (al abrir la pantalla de reproducción): también abre la letra cuando abres la pantalla de reproducción, una vez por canción. Si cierras la letra tú mismo, se queda cerrada para esa canción.
- **Only with Bluetooth audio** (solo con audio Bluetooth): actúa solo mientras haya audífonos, un parlante o un auto conectado por Bluetooth.

**Recent activity** (actividad reciente) muestra las últimas 50 canciones con lo que pasó: letra abierta, esa canción no tiene letra, la pantalla de reproducción no estaba abierta, omitida porque no había audio Bluetooth conectado, o error. **Clear** vacía la lista; **Undo** la recupera. La lista se queda en el teléfono.

## Apps de bancos

Algunas apps de bancos no abren mientras esté activado un servicio de accesibilidad que no venga de Play Store. Desactiva Auto Lyrics en **Configuración → Accesibilidad** antes de abrir la app del banco, y vuelve a activarlo después. La app puede quedarse instalada.

Atajo: en **Configuración → Accesibilidad → Auto Lyrics**, activa el acceso directo. Luego, mantener presionadas las dos teclas de volumen unos segundos activa o desactiva Auto Lyrics.

## Compilar desde el código

Necesitas JDK 17 o más reciente y el Android SDK. Define `ANDROID_HOME`, o pon `sdk.dir=/ruta/a/Android/Sdk` en `android/local.properties`.

```
cd android && ./gradlew apk
```

El APK queda en `android/build/auto-lyrics.apk`. Se firma con la clave de versión indicada en las propiedades de Gradle `autolyrics.keystore`, `autolyrics.keystorePassword` y `autolyrics.keyAlias`; sin ellas, se firma con la clave de depuración. Instálalo en un teléfono conectado por adb con `adb install android/build/auto-lyrics.apk` (Play Protect no bloquea las instalaciones por adb).

Pruebas unitarias: `cd android && ./gradlew testDebugUnitTest`.

## Publicar una versión nueva

Sube una etiqueta de versión:

```
git tag v1.1.0
git push origin v1.1.0
```

El flujo Release de GitHub Actions corre las pruebas, compila el APK firmado con la clave de versión y lo publica como GitHub Release, con notas hechas a partir de los commits. Obtainium y el enlace de descarga de arriba lo toman de ahí.

La etiqueta define la versión: `v1.1.0` se convierte en el nombre de versión `1.1.0` y el código de versión `10100` (mayor × 10000 + menor × 100 + parche). Cada etiqueta nueva debe ser mayor que la anterior, o Android rechaza la actualización.

El flujo lee la clave de versión de dos secretos del repositorio: `KEYSTORE_BASE64` (el archivo de la clave en base64) y `KEYSTORE_PASSWORD`. Correr el flujo a mano desde la pestaña Actions compila un APK de prueba (versión 0.0.1) sin publicarlo; queda unos días como descarga en la página de la ejecución.

## Licencia

[MIT](LICENSE). Auto Lyrics no está afiliada ni respaldada por Spotify.
