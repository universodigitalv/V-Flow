# Upata Music

Upata Music está basada en Kreate 2.2.5 (https://github.com/knighthat/Kreate), de knighthat, que a su vez es un fork de RiMusic, con licencia GPL-3.0. Si distribuyes la app, la licencia te obliga a publicar también su código fuente.

## Qué ha cambiado

| Área | Antes (Kreate) | Ahora (Upata Music) |
|---|---|---|
| Nombre bajo el icono | Kreate | Upata Music |
| ID del paquete | me.knighthat.kreate | com.upata.music (puede convivir con Kreate) |
| Versión | 2.2.5 | 2.2.5 (la de Kreate) |
| Nombre del APK | Kreate-release.apk | upatamusic-release.apk |
| Icono | Logo de Kreate | "U" blanca con corchea sobre degradado violeta #7B2CF5 → #A238FF → rosa #FF4F8B |
| Logo de la cabecera | Texto "Kreate" | Texto "Upata Music" (fuente Poppins) |
| Tema por defecto | Dinámico (colores de la portada) | "Noche violeta": fondo #121212 tipo Spotify y acento violeta #A238FF tipo Deezer |
| Fuente | Rubik | Poppins |
| Fondo del reproductor | Portada difuminada | Degradado con el color de la portada |
| Vídeos | Desactivados | Activados: los vídeos se ven y el reproductor tiene botón de vídeo |
| Calidad de audio | Automática / Alta / Baja | Automática · Alta ~128–160 kbps · Básica ~48–64 kbps |
| Descargas | Manuales | Manuales: botón de descarga en el reproductor y en el menú de cada canción; "me gusta" no descarga |
| Android TV y Android Auto | Compatibles, con banner de Kreate | Compatibles, con banner de Upata Music en la TV |
| Barra de arriba | Logo y menú | Color fuego suave (amarillo → naranja → rojo) con accesos rápidos: Buscar · Vídeo · Favoritas · ¿Qué suena? |
| Barra de abajo | Gris | Color fuego suave con iconos oscuros |
| Vídeo | Había que buscar el vídeo a mano | Un toque en "Vídeo" (arriba o en el reproductor) busca el videoclip de lo que suena y lo pone |
| Fondo de la app | Solo el del tema | Menú → Personalizar fondo: color a elegir o una foto de la galería |
| ¿Qué suena? | No existía | Botón en los accesos rápidos: escucha 10 s, reconoce la canción con AudD a través del servidor de Supabase (proyecto upata-music) y abre la búsqueda |
| Letras | Botón de letra en el reproductor | Igual: se muestran y se quitan con ese botón |
| Aviso de Kreate al instalar | "This version has stopped receiving new features" con enlace a Patreon | Quitado |
| Selecciones rápidas | Error "al obtener las listas" | La sección de listas de éxitos se oculta si YouTube no la sirve |
| Barra de pestañas | Inicio · Canciones · Artistas · Álbumes · Playlists | Inicio · Playlists · Canciones · Artistas · Álbumes |
| Actualizador automático | Descargaba Kreate desde GitHub | Quitado |
| Textos visibles | "Kreate" / "RiMusic" | "Upata Music" (todos los idiomas) |

## Archivos tocados

- `composeApp/build.gradle.kts`: nombre (APP_NAME), ID del paquete, nombre del APK y firma con tu clave
- `composeApp/src/androidMain/res/drawable/ic_launcher_*.xml` y `mipmap-*/`: icono
- `drawable/app_icon_monochrome.xml` y `app_logo_text.xml`: logo pequeño y logo de la cabecera
- `ui/styling/ColorPalette.kt` y `Preferences.kt`: paleta naranja como tema por defecto
- `ui/screens/home/HomeScreen.kt`: orden de las pestañas
- `settings/About.kt`: crédito a Kreate
- `me/knighthat/utils/Repository.kt`: los enlaces de "informar de un error" siguen apuntando a Kreate
- `strings.xml`: "Kreate" y "RiMusic" pasan a "Upata Music" en todos los idiomas
- `.github/workflows/android.yml`: compila la variante sin actualizador automático (fdroid), así la app no te ofrece instalar Kreate

## Cómo compilar

El workflow se lanza solo con cada cambio en GitHub, o desde Actions → Compilar Upata Music → Run workflow. Usa los secretos KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS y KEY_PASSWORD para firmar con tu clave. No necesita ENV_PROPERTIES.

## Servidor de "¿Qué suena?" (Supabase)

- Proyecto: upata-music (https://ksmmrxjhdogmzjidplid.supabase.co), función `que-suena`.
- El token de AudD se guarda en Supabase → Edge Functions → Secrets como `AUDD_API_TOKEN`. No va dentro del APK.
- Tabla `app_config`: `recognition_enabled` (true/false) enciende o apaga la función para todos; `daily_limit_per_device` fija los reconocimientos por móvil y día.
- Tabla `recognition_usage`: cuántos reconocimientos ha hecho cada móvil cada día.
