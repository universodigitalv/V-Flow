package it.fast4x.rimusic.upata

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.os.Build
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import it.fast4x.rimusic.ui.styling.ColorPalette
import java.io.File
import kotlin.math.max

/**
 * Upata Music: aspecto propio.
 *
 * - Colores "fuego suave" para la barra de arriba y la de abajo.
 * - Fondo personalizado de la app: un color o una foto de la galería.
 *
 * Se guarda en SharedPreferences y se expone como estado de Compose para que
 * los cambios se vean al momento, sin reiniciar la app.
 */
object UpataLook {

    // ---------- Fuego suave: de amarillo a rojo ----------
    val FireYellow = Color( 0xFFFFC94A )
    val FireOrange = Color( 0xFFFF8A3D )
    val FireRed = Color( 0xFFE8453C )

    /** Degradado horizontal para las barras. */
    val FireBrush: Brush = Brush.horizontalGradient( listOf( FireYellow, FireOrange, FireRed ) )

    /** Color de iconos y textos sobre el fuego: marrón muy oscuro, se lee bien sobre amarillo y rojo. */
    val OnFire = Color( 0xFF2B1100 )
    val OnFireDim = Color( 0x992B1100 )

    // ---------- Fondo personalizado ----------
    private const val PREFS = "upata_look"
    private const val KEY_COLOR = "background_color"
    private const val KEY_IMAGE = "background_image"
    private const val IMAGE_FILE = "upata_fondo.jpg"
    private const val MAX_SIDE = 1280

    /** Colores que se ofrecen en el selector. 0 = tema normal. */
    val presetColors: List<Int> = listOf(
        0,
        0xFF121212.toInt(), // negro Spotify
        0xFF1B1035.toInt(), // violeta noche
        0xFF2A0F2E.toInt(), // ciruela
        0xFF0E2235.toInt(), // azul profundo
        0xFF0F2A22.toInt(), // verde bosque
        0xFF3A1C0C.toInt(), // café
        0xFF3B0D12.toInt(), // granate
        0xFFFFF6E8.toInt(), // crema (claro)
        0xFFF2ECFF.toInt(), // lavanda (claro)
    )

    private var loaded = false
    var backgroundColor by mutableIntStateOf( 0 )
        private set
    var backgroundImage by mutableStateOf<String?>( null )
        private set
    /** Cambia cada vez que se elige otra foto, para recargarla aunque la ruta sea la misma. */
    var imageVersion by mutableIntStateOf( 0 )
        private set

    // Foto ya decodificada, compartida por todas las pantallas (antes se decodificaba en cada una)
    private var cachedBitmap: ImageBitmap? = null
    private var cachedKey: String? = null

    /** Devuelve la foto de fondo decodificada una sola vez por foto elegida. */
    fun backgroundBitmap(): ImageBitmap? {
        val path = backgroundImage ?: return null
        val key = "$path#$imageVersion"
        if( key != cachedKey ) {
            cachedKey = key
            cachedBitmap = runCatching { BitmapFactory.decodeFile( path )?.asImageBitmap() }.getOrNull()
        }
        return cachedBitmap
    }

    private fun exifRotation( context: Context, uri: Uri ): Float {
        if( Build.VERSION.SDK_INT < Build.VERSION_CODES.N ) return 0f
        return runCatching {
            context.contentResolver.openInputStream( uri )?.use {
                when( ExifInterface( it ).getAttributeInt( ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL ) ) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }
        }.getOrNull() ?: 0f
    }

    fun ensureLoaded( context: Context ) {
        if( loaded ) return
        loaded = true
        val prefs = context.getSharedPreferences( PREFS, Context.MODE_PRIVATE )
        backgroundColor = prefs.getInt( KEY_COLOR, 0 )
        backgroundImage = prefs.getString( KEY_IMAGE, null )?.takeIf { File( it ).exists() }
    }

    fun setColor( context: Context, argb: Int ) {
        backgroundColor = argb
        context.getSharedPreferences( PREFS, Context.MODE_PRIVATE ).edit().putInt( KEY_COLOR, argb ).apply()
    }

    /** Copia la foto elegida a la carpeta privada de la app, reducida para no gastar memoria. */
    fun setImage( context: Context, uri: Uri ): Boolean = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream( uri )?.use { BitmapFactory.decodeStream( it, null, bounds ) }
        var sample = 1
        while( max( bounds.outWidth, bounds.outHeight ) / sample > MAX_SIDE * 2 ) sample *= 2

        val bitmap = context.contentResolver.openInputStream( uri )?.use {
            BitmapFactory.decodeStream( it, null, BitmapFactory.Options().apply { inSampleSize = sample } )
        } ?: return false

        // Reduce y gira según la orientación de la cámara (EXIF) en un solo paso
        val scale = minOf( 1f, MAX_SIDE.toFloat() / max( bitmap.width, bitmap.height ) )
        val rotation = exifRotation( context, uri )
        val finalBitmap = if( scale < 1f || rotation != 0f ) {
            val matrix = Matrix().apply { postScale( scale, scale ); postRotate( rotation ) }
            Bitmap.createBitmap( bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true )
                .also { if( it !== bitmap ) bitmap.recycle() }
        } else bitmap

        // Se escribe en un temporal y luego se renombra, para no dejar la foto a medias
        val file = File( context.filesDir, IMAGE_FILE )
        val tmp = File( context.filesDir, "$IMAGE_FILE.tmp" )
        tmp.outputStream().use { finalBitmap.compress( Bitmap.CompressFormat.JPEG, 88, it ) }
        finalBitmap.recycle()
        if( !tmp.renameTo( file ) ) {
            tmp.copyTo( file, overwrite = true )
            tmp.delete()
        }

        backgroundImage = file.absolutePath
        imageVersion++
        context.getSharedPreferences( PREFS, Context.MODE_PRIVATE ).edit().putString( KEY_IMAGE, file.absolutePath ).apply()
        true
    }.getOrDefault( false )

    fun removeImage( context: Context ) {
        backgroundImage?.let { File( it ).delete() }
        backgroundImage = null
        imageVersion++
        context.getSharedPreferences( PREFS, Context.MODE_PRIVATE ).edit().remove( KEY_IMAGE ).apply()
    }

    /** Aplica el color de fondo elegido a la paleta de toda la app. */
    fun applyTo( palette: ColorPalette ): ColorPalette {
        val chosen = backgroundColor
        if( chosen == 0 ) return palette

        val base = Color( chosen )
        val dark = base.luminance() < 0.5f
        val towards = if( dark ) Color.White else Color.Black
        return palette.copy(
            background0 = base,
            background1 = lerp( base, towards, 0.05f ),
            background2 = lerp( base, towards, 0.10f ),
            background3 = lerp( base, towards, 0.20f ),
            background4 = lerp( base, towards, 0.08f ),
            text = if( dark ) Color.White else Color( 0xFF191414 ),
            textSecondary = if( dark ) Color( 0xFFC9C2D6 ) else Color( 0xFF5E5668 ),
            textDisabled = if( dark ) Color( 0xFF7A7386 ) else Color( 0xFFA39CAE ),
            iconButtonPlayer = if( dark ) Color.White else Color( 0xFF191414 ),
            isDark = dark
        )
    }

    /** Paleta para dibujar encima de la foto de fondo: fondos transparentes y texto claro. */
    fun overImage( palette: ColorPalette ): ColorPalette = palette.copy(
        background0 = Color.Transparent,
        background1 = Color( 0x66000000 ),
        background2 = Color( 0x80000000 ),
        background4 = Color( 0x66000000 ),
        text = Color.White,
        textSecondary = Color( 0xFFE4DDEE ),
        textDisabled = Color( 0xFFA9A2B5 ),
        isDark = true
    )

    fun colorName( argb: Int ): String = when( argb ) {
        0 -> "Tema"
        else -> "#%06X".format( argb and 0xFFFFFF )
    }
}
