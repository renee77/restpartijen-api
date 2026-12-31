package nl.restpartijen.app.core.ui

import nl.restpartijen.core.ProductCategory
import org.jetbrains.compose.resources.StringResource
import shared.generated.resources.Res
import shared.generated.resources.category_ambient
import shared.generated.resources.category_fresh
import shared.generated.resources.category_frozen

/**
 * The name of a product category on the screen. In core, because more than one feature can show it and features do not
 * import each other (FTD §8.3). There is no `else`, so a new category does not compile until it has a name here.
 */
val ProductCategory.label: StringResource
    get() = when (this) {
        ProductCategory.FRESH -> Res.string.category_fresh
        ProductCategory.FROZEN -> Res.string.category_frozen
        ProductCategory.AMBIENT -> Res.string.category_ambient
    }
