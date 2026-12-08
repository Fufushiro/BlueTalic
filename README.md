# BlueTalic

BlueTalic transforma texto en letras Mathematical Sans-Serif Italic Unicode. Está pensada para quienes quieren dar formato visual a texto y copiar el resultado desde una app local, sin conexión de red.

## Funciones

- Conversión instantánea de letras latinas y de acentos descomponibles.
- Conservación de números, espacios, signos de puntuación y alfabetos no compatibles.
- Copia del resultado con contenido marcado como sensible.
- Apariencia Claro, Oscuro o según el Sistema.
- Selección del texto convertido.

Ejemplos:

- `Hello` → `𝘏𝘦𝘭𝘭𝘰`
- `á, ñ, ü` → `𝘢́, 𝘯̃, 𝘶̈`

## Requisitos

- Android 13 o posterior (minSdk 33).
- Android SDK 36 (compileSdk y targetSdk).
- JDK 17 o superior; probado en esta ronda con JDK 21.

## Compilar y ejecutar

Compilar debug:

```sh
bash ./gradlew assembleDebug
```

Instala y ejecuta la variante debug desde Android Studio en un dispositivo o emulador Android 13 o posterior.

Compilar release:

```sh
bash ./gradlew assembleRelease
```

Si no existe `keystore.properties` en la raíz, el APK release se compila sin firmar. Para firmarlo, configura el archivo siguiendo la sección Firma.

## Firma

Copia `keystore.properties.example` a `keystore.properties` en la raíz y sustituye los valores ficticios localmente. `storeFile` debe ser una ruta **absoluta** al keystore; no se expande `~`. El archivo real está ignorado por Git: no lo compartas ni lo añadas al control de versiones.

Claves requeridas: `storeFile`, `storePassword`, `keyAlias` y `keyPassword`. Gradle valida que estén presentes y que el archivo indicado exista. No pongas contraseñas en comandos, documentación ni archivos versionados.

## Verificación de firma

Verifica el APK firmado:

```sh
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

Consulta el certificado del keystore usando la misma ruta absoluta y alias configurados:

```sh
keytool -list -v -keystore /ruta/absoluta/al/keystore.jks -alias ALIAS
```

Compara la huella SHA-256 del certificado que muestra cada comando; ambas deben coincidir. Huella SHA-256 de publicación: **<huella SHA-256 pendiente de completar por el autor>**.

## Actualizar desde la 1.1

La versión 1.2 se firma con una clave nueva porque se extravió la contraseña de la clave anterior. Si Android rechaza la instalación sobre la 1.1 por conflicto de firma o muestra «App no instalada», desinstala la 1.1 e instala la 1.2; solo se pierde la preferencia de tema.

## Privacidad

La app no solicita permisos de red, no usa analytics ni realiza backups. La única información persistida por la app es la preferencia de tema. El texto se procesa en memoria; Android puede conservar el estado del campo de texto en la memoria del sistema al recrear la Activity, por ejemplo, al rotar el dispositivo o cambiar el tema. Al copiar, el clip se marca como sensible; el contenido del portapapeles queda bajo el control del sistema operativo.

## Limitaciones de los acentos

Las letras que no se descomponen en una base ASCII y marcas combinantes, como `ß`, `ø`, `æ`, `œ`, `đ`, `ł` e `ı`, se mantienen sin convertir. Las letras griegas y cirílicas acentuadas, por ejemplo `ά` y `й`, tampoco se convierten. No se recompone el resultado en NFC. El aspecto y el espaciado de las marcas dependen de la fuente y de la aplicación donde se pegue el texto.

## Estructura del proyecto

- `app/src/main/`: Activity, conversor y recursos XML.
- `app/src/test/`: pruebas unitarias JUnit 4 del conversor.
- `gradle/`: wrapper y catálogo de versiones.

## Tests

Ejecuta los tests unitarios locales:

```sh
bash ./gradlew testDebugUnitTest
```
