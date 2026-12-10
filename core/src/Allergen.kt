package nl.restpartijen.core

/**
 * The fourteen allergen groups from Annex II of Regulation (EU) No 1169/2011 (§9.8).
 *
 * Modelled at group level: CEREALS_CONTAINING_GLUTEN and NUTS each cover several species.
 *
 * The server and the app share this enum (#154): both read an allergen from the JSON by its name. A value outside this
 * list cannot be deserialised. On the server the request then fails with 400 (§10.2). In the app the call throws a
 * JsonConvertException, on purpose: an app built with an older version of this list than the server runs is a
 * programming error, and leaving an allergen out silently would be worse (app FTD §11.2, the note under A-22).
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
