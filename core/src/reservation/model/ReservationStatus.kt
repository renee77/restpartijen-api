package nl.restpartijen.core.reservation.model

/** How a reservation ended; it keeps that after the product is free again (§9.5). */
enum class ReservationStatus {
    /** Reserved and not ended yet. */
    ACTIVE,

    /** The collector picked the product up. */
    COLLECTED,

    /** The collector cancelled it. */
    CANCELLED,

    /** It ran out, or an admin removed the product. */
    LAPSED,
}
