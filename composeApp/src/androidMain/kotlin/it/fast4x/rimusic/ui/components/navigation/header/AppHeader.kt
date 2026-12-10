package it.fast4x.rimusic.ui.components.navigation.header

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import it.fast4x.rimusic.upata.UpataLook
import it.fast4x.rimusic.upata.UpataQuickAccess
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import app.kreate.android.R
import it.fast4x.rimusic.colorPalette
import it.fast4x.rimusic.extensions.games.pacman.Pacman
import it.fast4x.rimusic.ui.components.themed.Button
import it.fast4x.rimusic.ui.styling.favoritesIcon

class AppHeader(
    val navController: NavController
) {

    companion object {

        @OptIn(ExperimentalMaterial3Api::class)
        @Composable
        fun colors(): TopAppBarColors = TopAppBarColors(
            // Upata Music: la barra es transparente porque el degradado fuego va detrás
            containerColor = Color.Transparent,
            titleContentColor = UpataLook.OnFire,
            scrolledContainerColor = Color.Transparent,
            navigationIconContentColor = UpataLook.OnFire,
            actionIconContentColor = UpataLook.OnFire
        )
    }

    @Composable
    private fun BackButton() {
        if( navController.previousBackStackEntry == null ) return

        androidx.compose.material3.IconButton(
            onClick = navController::navigateUp
        ) {
            Button(
                R.drawable.chevron_back,
                UpataLook.OnFire,
                0.dp,
                24.dp
            ).Draw()
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun Draw() {
        val showGames by remember { mutableStateOf(false) }
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        val context = LocalContext.current

        if (showGames) Pacman()

        // Upata Music: barra de arriba color fuego con accesos rápidos
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background( UpataLook.FireBrush )
        ) {
            TopAppBar(
                title = { AppTitle( navController, context ) },
                actions = { ActionBar( navController ) },
                navigationIcon = { BackButton() },
                scrollBehavior = scrollBehavior,
                colors = colors()
            )
            UpataQuickAccess( navController )
        }
    }
}