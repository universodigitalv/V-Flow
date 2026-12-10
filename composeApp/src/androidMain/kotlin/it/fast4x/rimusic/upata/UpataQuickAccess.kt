package it.fast4x.rimusic.upata

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import app.kreate.android.Preferences
import app.kreate.android.R
import app.kreate.android.service.player.StatefulPlayer
import it.fast4x.innertube.Innertube
import it.fast4x.innertube.models.bodies.SearchBody
import it.fast4x.innertube.requests.searchPage
import it.fast4x.innertube.utils.from
import it.fast4x.rimusic.enums.BuiltInPlaylist
import it.fast4x.rimusic.enums.NavRoutes
import it.fast4x.rimusic.ui.components.navigation.header.SongRecognitionDialog
import it.fast4x.rimusic.utils.asMediaItem
import it.fast4x.rimusic.utils.isVideo
import it.fast4x.rimusic.utils.playVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.knighthat.utils.Toaster
import org.koin.compose.koinInject

/*
 * Upata Music: fila de accesos rápidos bajo la barra de arriba.
 * Buscar · Vídeo · Favoritas · ¿Qué suena?
 */

/** Busca el videoclip de la canción y devuelve el primer resultado de vídeo de YouTube. */
private suspend fun findMusicVideo( mediaItem: MediaItem ): MediaItem? {
    val meta = mediaItem.mediaMetadata
    val query = listOfNotNull( meta.artist?.toString(), meta.title?.toString() )
        .joinToString( " " )
        .trim()
    if( query.isBlank() ) return null

    return Innertube.searchPage(
        body = SearchBody( query = query, params = Innertube.SearchFilter.Video.value ),
        fromMusicShelfRendererContent = Innertube.VideoItem::from
    )?.getOrNull()?.items?.firstOrNull()?.asMediaItem
}

/**
 * Pone en vídeo lo que está sonando con un solo toque.
 * Si ya es un vídeo, lo vuelve a abrir; si es una canción, busca su videoclip.
 */
@OptIn(UnstableApi::class)
suspend fun StatefulPlayer.playCurrentAsVideo(): Boolean {
    val current = withContext( Dispatchers.Main ) { currentMediaItem } ?: run {
        Toaster.n( "Pon una canción y pulsa Vídeo para ver su videoclip" )
        return false
    }
    // Los vídeos necesitan el WebView del sistema; algunas teles no lo tienen
    val hasWebView = runCatching {
        androidx.webkit.WebViewCompat.getCurrentWebViewPackage( org.koin.java.KoinJavaComponent.get<android.content.Context>( android.content.Context::class.java ) ) != null
    }.getOrDefault( false )
    if( !hasWebView ) {
        Toaster.n( "Este dispositivo no puede mostrar vídeos (falta Android System WebView)" )
        return false
    }

    val video = if( current.isVideo ) current else withContext( Dispatchers.IO ) { findMusicVideo( current ) }
    if( video == null ) {
        Toaster.n( "No he encontrado el vídeo de esta canción" )
        return false
    }
    // El botón de vídeo del reproductor necesita esto activado
    Preferences.PLAYER_ACTION_TOGGLE_VIDEO.value = true
    withContext( Dispatchers.Main ) {
        stopRadio()
        playVideo( video )
    }
    return true
}

@Composable
private fun QuickButton( iconId: Int, label: String, modifier: Modifier = Modifier, onClick: () -> Unit ) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip( RoundedCornerShape( 14.dp ) )
            .clickable( onClick = onClick )
            .padding( vertical = 6.dp )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size( 40.dp )
                .clip( CircleShape )
                .background( Color.White.copy( alpha = 0.35f ) )
        ) {
            Icon(
                imageVector = ImageVector.vectorResource( iconId ),
                contentDescription = label,
                tint = UpataLook.OnFire,
                modifier = Modifier.size( 22.dp )
            )
        }
        BasicText(
            text = label,
            style = TextStyle( color = UpataLook.OnFire, fontSize = 12.sp, fontWeight = FontWeight.SemiBold ),
            modifier = Modifier.padding( top = 3.dp )
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
fun UpataQuickAccess( navController: NavController ) {
    val player: StatefulPlayer = koinInject()
    val scope = rememberCoroutineScope()
    var showRecognition by remember { mutableStateOf( false ) }

    if( showRecognition )
        SongRecognitionDialog( navController ) { showRecognition = false }

    Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding( horizontal = 8.dp )
            .padding( bottom = 6.dp )
    ) {
        QuickButton( R.drawable.search, "Buscar", Modifier.weight( 1f ) ) {
            navController.navigate( NavRoutes.search.name ) {
                if( Preferences.SINGLE_BACK_FROM_SEARCH.value )
                    popUpTo( NavRoutes.search.name )
                launchSingleTop = true
            }
        }
        QuickButton( R.drawable.video, "Vídeo", Modifier.weight( 1f ) ) {
            scope.launch { player.playCurrentAsVideo() }
        }
        QuickButton( R.drawable.heart, "Favoritas", Modifier.weight( 1f ) ) {
            Preferences.HOME_SONGS_TYPE.value = BuiltInPlaylist.Favorites
            Preferences.HOME_TAB_INDEX.value = 1
            navController.navigate( NavRoutes.home.name ) {
                popUpTo( NavRoutes.home.name ) { inclusive = false }
                launchSingleTop = true
            }
        }
        QuickButton( R.drawable.mic_recognize, "¿Qué suena?", Modifier.weight( 1f ) ) {
            showRecognition = true
        }
    }
}
