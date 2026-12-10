package it.fast4x.rimusic.ui.components.navigation.header

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import app.kreate.android.R
import it.fast4x.rimusic.colorPalette
import it.fast4x.rimusic.enums.NavRoutes
import it.fast4x.rimusic.typography
import it.fast4x.rimusic.utils.center
import it.fast4x.rimusic.utils.color
import it.fast4x.rimusic.utils.semiBold
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.DataOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/*
 * Upata Music: "¿Qué suena?"
 *
 * Graba unos segundos con el micrófono y los envía a la función "que-suena"
 * del servidor de Upata Music (Supabase). El servidor guarda el token de AudD,
 * aplica el límite diario por móvil y permite apagar la función. Si reconoce
 * la canción, abre la búsqueda con "artista título".
 *
 * La clave anon de Supabase es pública por diseño: solo permite llamar a la
 * función; las tablas están protegidas con RLS.
 */

private const val RECORD_SECONDS = 10
private const val RECOGNITION_ENDPOINT = "https://ksmmrxjhdogmzjidplid.supabase.co/functions/v1/que-suena"
private const val SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImtzbW1yeGpoZG9nbXpqaWRwbGlkIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTY4NDU5OTQsImV4cCI6MjExMjQyMTk5NH0.Eo3jRk0KpktJ7chCqqKqRbJCKeBSgsDZJpIL0bIfDYw"

/** Identificador anónimo del móvil, solo para el límite diario. */
private fun deviceId( context: Context ): String {
    val prefs = context.getSharedPreferences( "upata_que_suena", Context.MODE_PRIVATE )
    return prefs.getString( "device_id", null ) ?: java.util.UUID.randomUUID().toString().also {
        prefs.edit().putString( "device_id", it ).apply()
    }
}

private sealed interface RecognitionState {
    data object Idle : RecognitionState
    data class Listening( val secondsLeft: Int ) : RecognitionState
    data object Searching : RecognitionState
    data class Found( val artist: String, val title: String ) : RecognitionState
    data object NotFound : RecognitionState
    data class Failed( val message: String ) : RecognitionState
}

private sealed interface AuddResult {
    data class Song( val artist: String, val title: String ) : AuddResult
    data object NoMatch : AuddResult
    data class Error( val message: String ) : AuddResult
}

@Suppress("DEPRECATION")
private fun newRecorder( context: Context ): MediaRecorder =
    if( Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ) MediaRecorder( context ) else MediaRecorder()

private suspend fun recordSample( context: Context, onTick: (Int) -> Unit ): File {
    val file = File( context.cacheDir, "upata_que_suena.m4a" )
    if( file.exists() ) file.delete()

    val recorder = newRecorder( context )
    try {
        recorder.setAudioSource( MediaRecorder.AudioSource.MIC )
        recorder.setOutputFormat( MediaRecorder.OutputFormat.MPEG_4 )
        recorder.setAudioEncoder( MediaRecorder.AudioEncoder.AAC )
        recorder.setAudioSamplingRate( 44_100 )
        recorder.setAudioEncodingBitRate( 128_000 )
        recorder.setOutputFile( file.absolutePath )
        recorder.prepare()
        recorder.start()

        for( left in RECORD_SECONDS downTo 1 ) {
            onTick( left )
            delay( 1_000 )
        }
        recorder.stop()
    } finally {
        recorder.release()
    }
    return file
}

private fun askServer( device: String, sample: File ): AuddResult {
    val boundary = "UpataMusic${System.currentTimeMillis()}"
    val connection = ( URL( RECOGNITION_ENDPOINT ).openConnection() as HttpURLConnection ).apply {
        requestMethod = "POST"
        doOutput = true
        connectTimeout = 15_000
        readTimeout = 40_000
        setRequestProperty( "Content-Type", "multipart/form-data; boundary=$boundary" )
        setRequestProperty( "Authorization", "Bearer $SUPABASE_ANON_KEY" )
        setRequestProperty( "apikey", SUPABASE_ANON_KEY )
    }

    try {
        DataOutputStream( connection.outputStream ).use { out ->
            out.writeBytes( "--$boundary\r\n" )
            out.writeBytes( "Content-Disposition: form-data; name=\"device_id\"\r\n\r\n" )
            out.writeBytes( device )
            out.writeBytes( "\r\n" )

            out.writeBytes( "--$boundary\r\n" )
            out.writeBytes( "Content-Disposition: form-data; name=\"file\"; filename=\"sample.m4a\"\r\n" )
            out.writeBytes( "Content-Type: audio/mp4\r\n\r\n" )
            sample.inputStream().use { it.copyTo( out ) }
            out.writeBytes( "\r\n--$boundary--\r\n" )
        }

        val stream = if( connection.responseCode in 200..299 ) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        val json = runCatching { JSONObject( body ) }.getOrNull()
            ?: return AuddResult.Error( "El servidor de Upata Music no respondió." )

        return when( json.optString( "status" ) ) {
            "found" -> AuddResult.Song( json.optString( "artist" ), json.optString( "title" ) )
            "not_found" -> AuddResult.NoMatch
            else -> AuddResult.Error(
                json.optString( "message" ).takeIf { it.isNotBlank() } ?: "No se pudo reconocer la canción."
            )
        }
    } finally {
        connection.disconnect()
    }
}

@Composable
private fun DialogButton( text: String, filled: Boolean, onClick: () -> Unit ) {
    val palette = colorPalette()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip( RoundedCornerShape( 50 ) )
            .background( if( filled ) palette.accent else palette.background2 )
            .clickable( onClick = onClick )
            .padding( horizontal = 20.dp, vertical = 10.dp )
    ) {
        BasicText(
            text = text,
            style = typography().s.semiBold.color( if( filled ) palette.onAccent else palette.text )
        )
    }
}

@Composable
fun SongRecognitionDialog( navController: NavController, onDismiss: () -> Unit ) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = colorPalette()
    val device = remember { deviceId( context ) }

    var state by remember { mutableStateOf<RecognitionState>( RecognitionState.Idle ) }
    var attempt by remember { mutableIntStateOf( 0 ) }

    fun start() {
        scope.launch {
            var sample: File? = null
            try {
                state = RecognitionState.Listening( RECORD_SECONDS )
                sample = try {
                    withContext( Dispatchers.IO ) {
                        recordSample( context ) { left -> state = RecognitionState.Listening( left ) }
                    }
                } catch( e: CancellationException ) {
                    throw e
                } catch( e: Exception ) {
                    state = RecognitionState.Failed( "No se pudo usar el micrófono de este dispositivo." )
                    return@launch
                }
                state = RecognitionState.Searching
                state = when( val result = withContext( Dispatchers.IO ) { askServer( device, sample ) } ) {
                    is AuddResult.Song -> RecognitionState.Found( result.artist, result.title )
                    AuddResult.NoMatch -> RecognitionState.NotFound
                    is AuddResult.Error -> RecognitionState.Failed( result.message )
                }
            } catch( e: CancellationException ) {
                throw e
            } catch( e: Exception ) {
                state = RecognitionState.Failed( "No se pudo enviar el audio. Revisa la conexión." )
            } finally {
                sample?.delete()
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if( granted ) start()
        else state = RecognitionState.Failed( "Upata Music necesita el micrófono para reconocer la canción." )
    }

    // Empieza a escuchar en cuanto se abre la ventana (y en cada "Intentar de nuevo")
    LaunchedEffect( attempt ) {
        // Muchas teles y cajas Android no tienen micrófono
        if( !context.packageManager.hasSystemFeature( PackageManager.FEATURE_MICROPHONE ) ) {
            state = RecognitionState.Failed( "Este dispositivo no tiene micrófono." )
            return@LaunchedEffect
        }
        val hasMic = ContextCompat.checkSelfPermission( context, Manifest.permission.RECORD_AUDIO ) ==
                PackageManager.PERMISSION_GRANTED
        if( hasMic ) start() else permissionLauncher.launch( Manifest.permission.RECORD_AUDIO )
    }

    Dialog( onDismissRequest = onDismiss ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy( 16.dp ),
            modifier = Modifier
                .fillMaxWidth()
                .clip( RoundedCornerShape( 24.dp ) )
                .background( palette.background1 )
                .padding( 24.dp )
        ) {
            BasicText(
                text = "¿Qué suena?",
                style = typography().l.semiBold.color( palette.text )
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size( 96.dp )
                    .clip( CircleShape )
                    .background( palette.accent )
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource( R.drawable.mic_recognize ),
                    contentDescription = null,
                    tint = palette.onAccent,
                    modifier = Modifier.size( 48.dp )
                )
            }

            val message = when( val s = state ) {
                RecognitionState.Idle -> "Preparando el micrófono…"
                is RecognitionState.Listening -> "Escuchando… ${s.secondsLeft} s\nAcerca el móvil a la música"
                RecognitionState.Searching -> "Buscando la canción…"
                is RecognitionState.Found -> "${s.title}\n${s.artist}"
                RecognitionState.NotFound -> "No he reconocido la canción.\nPrueba más cerca de la música."
                is RecognitionState.Failed -> s.message
            }
            BasicText(
                text = message,
                style = typography().m.center.color(
                    if( state is RecognitionState.Found ) palette.text else palette.textSecondary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer( Modifier.height( 4.dp ) )

            Row( horizontalArrangement = Arrangement.spacedBy( 12.dp ) ) {
                when( val s = state ) {
                    is RecognitionState.Found -> {
                        DialogButton( "Cerrar", filled = false, onClick = onDismiss )
                        DialogButton( "Buscar y escuchar", filled = true ) {
                            onDismiss()
                            NavRoutes.searchResults.navigateHere( navController, "${s.artist} ${s.title}" )
                        }
                    }
                    RecognitionState.NotFound, is RecognitionState.Failed -> {
                        DialogButton( "Cerrar", filled = false, onClick = onDismiss )
                        DialogButton( "Intentar de nuevo", filled = true ) {
                            state = RecognitionState.Idle
                            attempt++
                        }
                    }
                    else -> DialogButton( "Cancelar", filled = false, onClick = onDismiss )
                }
            }
        }
    }
}
