package nl.restpartijen.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import shared.generated.resources.Res
import shared.generated.resources.tab_reservations

// Temporary (GB-2, S1): screens to check the navigation and the two decorators by hand.
// They are replaced by the real screens of each feature.

@Composable
fun TemporaryDiscoverScreen(onProductClick: (Long) -> Unit) {
    Column(
        modifier = Modifier
            .safeDrawingPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = "Ontdekken")
        Button(onClick = { onProductClick(2) }) {
            Text("Product 2")
        }
    }
}

@Composable
fun TemporaryReservationsScreen(onProductClick: (Long) -> Unit) {
    Column(
        modifier = Modifier
            .safeDrawingPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = stringResource(Res.string.tab_reservations))
        Button(onClick = { onProductClick(7) }) {
            Text("Product 7")
        }
    }
}
