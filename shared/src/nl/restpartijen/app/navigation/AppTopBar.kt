package nl.restpartijen.app.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import shared.generated.resources.Res
import shared.generated.resources.app_name
import shared.generated.resources.arrow_back
import shared.generated.resources.common_back
import shared.generated.resources.logo_name

private val LogoHeight = 40.dp
private val TitleRowHeight = 56.dp

// The left edge of the logo in the TopAppBar. Without an arrow the title starts there too.
private val BarInset = 16.dp

// The arrow has 12 dp of empty space around its icon, so with this the icon itself lines up with the logo.
private val ArrowInset = 4.dp

/**
 * The bar above every screen: the logo and the [actions] on the first line, the [title] of the screen on the second
 * (#206). It has no state of its own. Only [AppNavigation] calls it, in the one `Scaffold` that all screens share
 * (A-23), so screens do not add their own. RouteTitle.kt explains how a screen moves its title and back button here.
 *
 * @param title the title of the screen. Null for a screen that still shows its own: then there is no second line.
 * @param onBack what the arrow left of the title does. Null when there is no screen to go back to: then no arrow. Not
 * used without a [title], because the arrow is on the second line.
 * @param actions the buttons on the right, meant for the theme choice (US-15, #205) and logging out (#208). Each button
 * added here must be an `IconButton`, so it is at least 48 dp, with a `contentDescription` on its icon for the screen
 * reader (NFR-A7).
 */
@Composable
fun AppTopBar(title: String?, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}) {
    // The TopAppBar has this colour too, so both lines look like one bar.
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column {
            TopAppBar(
                title = {
                    Image(
                        painter = painterResource(Res.drawable.logo_name),
                        contentDescription = stringResource(Res.string.app_name),
                        modifier = Modifier.height(LogoHeight),
                    )
                },
                actions = actions,
            )
            if (title != null) TitleRow(title = title, onBack = onBack)
            HorizontalDivider()
        }
    }
}

@Composable
private fun TitleRow(title: String, onBack: (() -> Unit)?) {
    Row(
        // The TopAppBar above takes the inset of the status bar; the sides are for a camera cutout in landscape.
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(TopAppBarDefaults.windowInsets.only(WindowInsetsSides.Horizontal))
            .heightIn(min = TitleRowHeight)
            .padding(start = if (onBack == null) BarInset else ArrowInset, end = BarInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(Res.drawable.arrow_back),
                    contentDescription = stringResource(Res.string.common_back),
                )
            }
        }
        // A heading, so a screen reader user can jump to it.
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
    }
}
