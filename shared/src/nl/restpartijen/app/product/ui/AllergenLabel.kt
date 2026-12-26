package nl.restpartijen.app.product.ui

import nl.restpartijen.core.Allergen
import org.jetbrains.compose.resources.StringResource
import shared.generated.resources.Res
import shared.generated.resources.allergen_celery
import shared.generated.resources.allergen_cereals_containing_gluten
import shared.generated.resources.allergen_crustaceans
import shared.generated.resources.allergen_eggs
import shared.generated.resources.allergen_fish
import shared.generated.resources.allergen_lupin
import shared.generated.resources.allergen_milk
import shared.generated.resources.allergen_molluscs
import shared.generated.resources.allergen_mustard
import shared.generated.resources.allergen_nuts
import shared.generated.resources.allergen_peanuts
import shared.generated.resources.allergen_sesame
import shared.generated.resources.allergen_soybeans
import shared.generated.resources.allergen_sulphites

/**
 * The name of an allergen on the screen. There is no `else`, so an allergen that is added to the enum does not compile
 * until it has a name here.
 */
internal fun Allergen.label(): StringResource = when (this) {
    Allergen.CEREALS_CONTAINING_GLUTEN -> Res.string.allergen_cereals_containing_gluten
    Allergen.CRUSTACEANS -> Res.string.allergen_crustaceans
    Allergen.EGGS -> Res.string.allergen_eggs
    Allergen.FISH -> Res.string.allergen_fish
    Allergen.PEANUTS -> Res.string.allergen_peanuts
    Allergen.SOYBEANS -> Res.string.allergen_soybeans
    Allergen.MILK -> Res.string.allergen_milk
    Allergen.NUTS -> Res.string.allergen_nuts
    Allergen.CELERY -> Res.string.allergen_celery
    Allergen.MUSTARD -> Res.string.allergen_mustard
    Allergen.SESAME -> Res.string.allergen_sesame
    Allergen.SULPHITES -> Res.string.allergen_sulphites
    Allergen.LUPIN -> Res.string.allergen_lupin
    Allergen.MOLLUSCS -> Res.string.allergen_molluscs
}
