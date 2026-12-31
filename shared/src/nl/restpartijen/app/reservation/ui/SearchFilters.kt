package nl.restpartijen.app.reservation.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import nl.restpartijen.app.core.theme.Spacing
import nl.restpartijen.app.core.ui.formatPrice
import nl.restpartijen.app.core.ui.label
import nl.restpartijen.app.reservation.data.SearchFilter
import nl.restpartijen.core.ProductCategory
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import shared.generated.resources.Res
import shared.generated.resources.arrow_drop_down
import shared.generated.resources.check
import shared.generated.resources.discover_category_all
import shared.generated.resources.discover_filter_any
import shared.generated.resources.discover_max_price
import shared.generated.resources.discover_max_price_value
import shared.generated.resources.discover_min_days
import shared.generated.resources.discover_min_shelf_life

// Fixed choices instead of a text field: no keyboard, and the API can never get a value it refuses.
private val MaxPriceChoices = listOf(250L, 500L, 1000L)

// 1, 3 and 7 days, in hours as the API wants them.
private val MinShelfLifeChoices = listOf(24, 72, 168)

/**
 * The three filters of Discover (US-04): a chip per category and a menu each for maximum price and minimum shelf life.
 * Rows that do not fit wrap to the next line, for a narrow phone or a large font. Above the map everything is in one
 * row that scrolls sideways, because each line there costs height of the map.
 *
 * @param filter the filters that are on now
 * @param languageTag the language of the device, for the notation of the prices
 * @param onFilterChange called with [filter] in which one part has changed
 * @param singleRow one row that scrolls sideways, instead of rows that wrap
 */
@Composable
internal fun SearchFilters(
    filter: SearchFilter,
    languageTag: String,
    onFilterChange: (SearchFilter) -> Unit,
    singleRow: Boolean = false,
) {
    if (singleRow) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Spacing.medium),
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            CategoryChips(filter, onFilterChange)
            FilterMenus(filter, languageTag, onFilterChange)
        }
    } else {
        Column {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                CategoryChips(filter, onFilterChange)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                FilterMenus(filter, languageTag, onFilterChange)
            }
        }
    }
}

/** Draws several chips next to each other, so the caller decides how they are laid out. */
@Composable
private fun CategoryChips(filter: SearchFilter, onFilterChange: (SearchFilter) -> Unit) {
    // null is the chip "All": no filter on category.
    (listOf(null) + ProductCategory.entries).forEach { category ->
        val isCurrent = category == filter.category
        FilterChip(
            selected = isCurrent,
            onClick = { onFilterChange(filter.copy(category = category)) },
            label = { Text(stringResource(category?.label ?: Res.string.discover_category_all)) },
            // One category at a time, so not the checkbox that a FilterChip is by default.
            modifier = Modifier.semantics { role = Role.RadioButton },
            // The colour alone differs too little. The screen reader already hears "selected".
            leadingIcon = if (isCurrent) {
                {
                    Icon(
                        painter = painterResource(Res.drawable.check),
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                }
            } else {
                null
            },
        )
    }
}

@Composable
private fun FilterMenus(filter: SearchFilter, languageTag: String, onFilterChange: (SearchFilter) -> Unit) {
    FilterMenu(
        name = stringResource(Res.string.discover_max_price),
        choices = MaxPriceChoices,
        chosen = filter.maxPriceCents,
        choiceText = { formatPrice(it, languageTag) },
        chosenText = { stringResource(Res.string.discover_max_price_value, formatPrice(it, languageTag)) },
        onChoose = { onFilterChange(filter.copy(maxPriceCents = it)) },
    )
    FilterMenu(
        name = stringResource(Res.string.discover_min_shelf_life),
        choices = MinShelfLifeChoices,
        chosen = filter.minShelfLifeHours,
        choiceText = { minShelfLifeText(it) },
        chosenText = { minShelfLifeText(it) },
        onChoose = { onFilterChange(filter.copy(minShelfLifeHours = it)) },
    )
}

@Composable
private fun minShelfLifeText(hours: Int): String {
    val days = hours / HOURS_PER_DAY
    return pluralStringResource(Res.plurals.discover_min_days, days, days)
}

/**
 * A chip that opens a menu with [choices], and "any" at the top to turn the filter off.
 *
 * @param name the text of the chip while the filter is off
 * @param chosen the current choice, or null when the filter is off
 * @param choiceText the text of a choice in the menu
 * @param chosenText the text of the chip for the current choice
 * @param onChoose called with the tapped choice, or null for "any"
 */
@Composable
private fun <T : Any> FilterMenu(
    name: String,
    choices: List<T>,
    chosen: T?,
    choiceText: @Composable (T) -> String,
    chosenText: @Composable (T) -> String,
    onChoose: (T?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    // The menu opens next to its parent, so the Box keeps it at the chip.
    Box {
        FilterChip(
            selected = chosen != null,
            onClick = { expanded = true },
            label = { Text(if (chosen == null) name else chosenText(chosen)) },
            // It opens a menu, so not the checkbox that a FilterChip is by default.
            modifier = Modifier.semantics { role = Role.DropdownList },
            // Only decoration: the text already says what the chip is for.
            trailingIcon = { Icon(painterResource(Res.drawable.arrow_drop_down), contentDescription = null) },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            (listOf(null) + choices).forEach { choice ->
                val isCurrent = choice == chosen
                DropdownMenuItem(
                    text = {
                        Text(if (choice == null) stringResource(Res.string.discover_filter_any) else choiceText(choice))
                    },
                    onClick = {
                        expanded = false
                        onChoose(choice)
                    },
                    // The screen reader hears "selected", so the check mark needs no description of its own.
                    modifier = Modifier.semantics { selected = isCurrent },
                    trailingIcon = {
                        if (isCurrent) Icon(painterResource(Res.drawable.check), contentDescription = null)
                    },
                )
            }
        }
    }
}
