package org.opencarproject.launcher.presentation.drawer

import org.opencarproject.launcher.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.opencarproject.launcher.core.model.CatalogItem
import org.opencarproject.launcher.core.ui.theme.Dimens

/**
 * Apps page to the right of the cards: when swiping left, the central content shifts
 * (the top and bottom bars stay put) and this page slides in with large icons and vertical
 * scrolling. The arrow (or swiping right / "back") returns.
 *
 * Adapts to short landscape screens (e.g. phones or compact head units) by placing the back
 * button inline with the search bar and tightening spacing/icon size so the app grid stays
 * clearly visible instead of being pushed off-screen by the header and search bar.
 */
@Composable
fun AppsPage(
    apps: List<CatalogItem>,
    onLaunch: (CatalogItem) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    iconScale: Float = 1f,
    onUninstall: ((CatalogItem) -> Unit)? = null,
) {
    Card(
        modifier = modifier
            .fillMaxSize()
            .padding(end = Dimens.CellGap, bottom = Dimens.CellGap),
        shape = RoundedCornerShape(Dimens.ItemCorner),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val compact = maxHeight < 420.dp
            val effectiveIconSize = when {
                maxHeight < 260.dp -> 44.dp * iconScale
                maxHeight < 420.dp -> 56.dp * iconScale
                else -> 72.dp * iconScale
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (compact) 14.dp else 20.dp,
                        vertical = if (compact) 10.dp else 16.dp,
                    ),
            ) {
                if (compact) {
                    AppDrawerContent(
                        apps = apps,
                        onLaunch = onLaunch,
                        onUninstall = onUninstall,
                        iconSize = effectiveIconSize,
                        compact = true,
                        modifier = Modifier.fillMaxSize(),
                        headerLeading = {
                            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.apps_back_home),
                                )
                            }
                        },
                    )
                } else {
                    Row(Modifier.padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.size(52.dp)) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.apps_back_home),
                            )
                        }
                        Text(
                            stringResource(R.string.apps_title),
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                    AppDrawerContent(
                        apps = apps,
                        onLaunch = onLaunch,
                        onUninstall = onUninstall,
                        iconSize = effectiveIconSize,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
