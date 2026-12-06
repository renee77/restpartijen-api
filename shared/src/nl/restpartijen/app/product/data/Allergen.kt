package nl.restpartijen.app.product.data

/**
 * The fourteen allergen groups from Annex II of Regulation (EU) No 1169/2011, as the API sends them.
 *
 * Modelled at group level: CEREALS_CONTAINING_GLUTEN and NUTS each cover several species.
 *
 * A copy of server/src/shared/Allergen.kt: the app reads an allergen from the JSON by its name, so the names must
 * stay the same as on the server. A value the app does not know cannot be read: the call throws a
 * JsonConvertException and the app crashes. That is on purpose, because the two files no longer matching is a
 * programming error (FTD §11.2, the note under A-22), and leaving an allergen out silently would be worse. So a new
 * allergen goes into both files at once.
 */
enum class Allergen {
    /** Cereals containing gluten, such as wheat, rye, barley and oats. */
    CEREALS_CONTAINING_GLUTEN,

    /** Crustaceans, such as shrimp and crab. */
    CRUSTACEANS,

    /** Eggs and products made from them. */
    EGGS,

    /** Fish and products made from it. */
    FISH,

    /** Peanuts and products made from them. */
    PEANUTS,

    /** Soybeans and products made from them. */
    SOYBEANS,

    /** Milk and products made from it, lactose included. */
    MILK,

    /** Tree nuts, such as almonds, hazelnuts and walnuts; peanuts are a group of their own. */
    NUTS,

    /** Celery and products made from it. */
    CELERY,

    /** Mustard and products made from it. */
    MUSTARD,

    /** Sesame seeds and products made from them. */
    SESAME,

    /** Sulphur dioxide and sulphites, above 10 mg per kilogram or litre. */
    SULPHITES,

    /** Lupin and products made from it. */
    LUPIN,

    /** Molluscs, such as mussels and squid. */
    MOLLUSCS,
}
