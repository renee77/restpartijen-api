package nl.restpartijen.app.product.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.core.ProductStatus
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import shared.generated.resources.Res
import shared.generated.resources.supplier_offer_status_listed
import shared.generated.resources.supplier_offer_status_reserved

/**
 * The coloured label with the status of a product of the supplier. My offer and its detail screen share it, so a
 * status has the same text and colour on both (US-03, FTD §5.2). Draws nothing for an end state.
 */
@Composable
internal fun StatusLabel(status: ProductStatus) {
    val text = status.statusLabel() ?: return

    // A reserved product stands out in the strong colour, as in the design; an available one stays light.
    // Each colour comes with the text colour that belongs to it, so the contrast stays right (NFR-A7).
    // secondaryContainer is the theme colour closest to the soft green of the design (#E3EEDD), which the
    // theme does not have yet; whether it should is up to Lonneke (decision Eva, 15 Dec).
    val colors = MaterialTheme.colorScheme
    val (container, content) = if (status == ProductStatus.RESERVED) {
        colors.primary to colors.onPrimary
    } else {
        colors.secondaryContainer to colors.onSecondaryContainer
    }
    Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.small) {
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = Spacing.small, vertical = Spacing.small / 2),
        )
    }
}

/**
 * The text of [StatusLabel], or null for no label.
 *
 * The end states get no label: the server leaves them out of My offer (FTD §5.2), and the detail screen has a sentence
 * for them instead. Internal, so a test can check it without drawing the screen.
 */
internal fun ProductStatus.statusLabel(): StringResource? = when (this) {
    ProductStatus.LISTED -> Res.string.supplier_offer_status_listed
    ProductStatus.RESERVED -> Res.string.supplier_offer_status_reserved
    ProductStatus.COLLECTED, ProductStatus.EXPIRED, ProductStatus.REMOVED -> null
}
