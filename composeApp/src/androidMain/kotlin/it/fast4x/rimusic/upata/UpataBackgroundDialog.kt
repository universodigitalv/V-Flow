package it.fast4x.rimusic.upata

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import android.graphics.BitmapFactory
import it.fast4x.rimusic.colorPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.knighthat.utils.Toaster

/*
 * Upata Music: "Personalizar fondo".
 * Elige un color de fondo para toda la app o una foto de la galería.
 */

@Composable
private fun PillButton( text: String, filled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit ) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip( RoundedCornerShape( 50 ) )
            .background( if( filled ) UpataLook.FireBrush else Brush.linearGradient( listOf( colorPalette().background2, colorPalette().background2 ) ) )
            .clickable( onClick = onClick )
            .padding( horizontal = 16.dp, vertical = 10.dp )
    ) {
        BasicText(
            text = text,
            style = TextStyle(
                color = if( filled ) UpataLook.OnFire else colorPalette().text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpataBackgroundDialog( onDismiss: () -> Unit ) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = colorPalette()

    val picker = rememberLauncherForActivityResult( ActivityResultContracts.PickVisualMedia() ) { uri ->
        if( uri == null ) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext( Dispatchers.IO ) { UpataLook.setImage( context, uri ) }
            if( !ok ) Toaster.n( "No se pudo usar esa imagen" )
        }
    }

    Dialog( onDismissRequest = onDismiss ) {
        Column(
            verticalArrangement = Arrangement.spacedBy( 14.dp ),
            modifier = Modifier
                .fillMaxWidth()
                .clip( RoundedCornerShape( 24.dp ) )
                .background( palette.background1 )
                .padding( 20.dp )
        ) {
            BasicText(
                text = "Personalizar fondo",
                style = TextStyle( color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.Bold )
            )

            // ---------- Colores ----------
            BasicText(
                text = "Color de fondo",
                style = TextStyle( color = palette.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold )
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy( 10.dp ),
                verticalArrangement = Arrangement.spacedBy( 10.dp )
            ) {
                UpataLook.presetColors.forEach { argb ->
                    val selected = UpataLook.backgroundColor == argb
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size( 42.dp )
                            .clip( CircleShape )
                            .background(
                                if( argb == 0 ) UpataLook.FireBrush
                                else Brush.linearGradient( listOf( Color( argb ), Color( argb ) ) )
                            )
                            .border( if( selected ) 3.dp else 1.dp, if( selected ) palette.accent else palette.textDisabled, CircleShape )
                            .clickable { UpataLook.setColor( context, argb ) }
                    ) {
                        if( argb == 0 )
                            BasicText( "Auto", style = TextStyle( color = UpataLook.OnFire, fontSize = 10.sp, fontWeight = FontWeight.Bold ) )
                    }
                }
            }

            // ---------- Foto ----------
            BasicText(
                text = "Foto de fondo",
                style = TextStyle( color = palette.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold )
            )

            val path = UpataLook.backgroundImage
            val version = UpataLook.imageVersion
            val preview = remember( path, version ) { UpataLook.backgroundBitmap() }
            if( preview != null )
                Image(
                    bitmap = preview,
                    contentDescription = "Foto de fondo actual",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height( 120.dp )
                        .clip( RoundedCornerShape( 16.dp ) )
                )

            Row( horizontalArrangement = Arrangement.spacedBy( 10.dp ) ) {
                PillButton( if( preview == null ) "Subir foto" else "Cambiar foto", filled = true ) {
                    try {
                        picker.launch( PickVisualMediaRequest( ActivityResultContracts.PickVisualMedia.ImageOnly ) )
                    } catch( e: Exception ) {
                        Toaster.n( "No se pudo abrir la galería" )
                    }
                }
                if( preview != null )
                    PillButton( "Quitar foto", filled = false ) { UpataLook.removeImage( context ) }
            }

            BasicText(
                text = "La foto se ve detrás de las pantallas principales, oscurecida para que el texto se lea bien.",
                style = TextStyle( color = palette.textDisabled, fontSize = 12.sp )
            )

            Row( modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End ) {
                PillButton( "Listo", filled = false, onClick = onDismiss )
            }
        }
    }
}
