package app.kreate.android.themed.common.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import app.kreate.android.R
import app.kreate.android.themed.common.component.settings.SettingComponents
import app.kreate.android.themed.common.component.settings.SettingEntrySearch
import app.kreate.android.themed.common.component.settings.entry
import app.kreate.android.themed.common.component.settings.header
import it.fast4x.rimusic.colorPalette
import it.fast4x.rimusic.enums.NavRoutes
import it.fast4x.rimusic.enums.NavigationBarPosition
import it.fast4x.rimusic.typography
import it.fast4x.rimusic.ui.styling.Dimensions
import it.fast4x.rimusic.utils.getVersionName
import it.fast4x.rimusic.utils.secondary
import me.knighthat.utils.Repository


@Composable
fun About(
    navController: NavController,
    paddingValues: PaddingValues
) {
    val uriHandler = LocalUriHandler.current
    val scrollState = rememberLazyListState()

    val search = remember {
        SettingEntrySearch( scrollState, R.string.about, R.drawable.person )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.background( colorPalette().background0 )
                           .padding( paddingValues )
                           .fillMaxHeight()
                           .fillMaxWidth(
                               if ( NavigationBarPosition.Right.isCurrent() )
                                   Dimensions.contentWidthRightBar
                               else
                                   1f
                           )
    ) {
        search.ToolBarButton()

        BasicText(
            text = "V-Flow v${getVersionName()} · basado en Kreate de ${Repository.OWNER} (GPL-3.0)",
            style = typography().s.secondary,
            modifier = Modifier.padding( horizontal = SettingComponents.HORIZONTAL_PADDING.dp, vertical = 10.dp )
                               .fillMaxWidth()
        )

        LazyColumn(
            state = scrollState,
            contentPadding = PaddingValues(bottom = Dimensions.bottomSpacer)
        ) {
            header( R.string.about )
            entry( search, R.string.view_the_source_code ) {
                SettingComponents.Text(
                    title = stringResource( R.string.view_the_source_code ),
                    subtitle = stringResource( R.string.you_will_be_redirected_to_github ),
                    onClick = {
                        uriHandler.openUri( Repository.REPO_URL )
                    }
                )
            }
            entry( search, R.string.word_licenses ) {
                SettingComponents.Text(
                    title = stringResource( R.string.word_licenses ),
                    onClick = { NavRoutes.LICENSES.navigateHere( navController ) },
                )
            }

        }
    }
}