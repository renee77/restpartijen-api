package nl.restpartijen.app.product.ui

import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.StringResource
import shared.generated.resources.Res
import shared.generated.resources.day_friday
import shared.generated.resources.day_monday
import shared.generated.resources.day_saturday
import shared.generated.resources.day_sunday
import shared.generated.resources.day_thursday
import shared.generated.resources.day_tuesday
import shared.generated.resources.day_wednesday

/** The name of a day on the screen, in the language of the device. There is no `else`, so no day can be forgotten. */
internal fun DayOfWeek.label(): StringResource = when (this) {
    DayOfWeek.MONDAY -> Res.string.day_monday
    DayOfWeek.TUESDAY -> Res.string.day_tuesday
    DayOfWeek.WEDNESDAY -> Res.string.day_wednesday
    DayOfWeek.THURSDAY -> Res.string.day_thursday
    DayOfWeek.FRIDAY -> Res.string.day_friday
    DayOfWeek.SATURDAY -> Res.string.day_saturday
    DayOfWeek.SUNDAY -> Res.string.day_sunday
}
