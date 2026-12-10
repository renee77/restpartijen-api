package com.restpartijen.api.shared

import nl.restpartijen.core.eurosToCents

/**
 * An amount in whole euro cents (decision ADR-07, B-13).
 * Create it only through fromCents or fromEuros.
 *
 * @property cents the amount in whole euro cents; never negative
 */
@JvmInline
value class Money private constructor(val cents: Long) {
    init {
        require(cents >= 0) { "An amount cannot be negative" }
    }

    /** The amount in euros, for a response that shows prices in euros (B-25). */
    fun toEuros(): Double = cents / 100.0

    /**
     * Factories for [Money]. The constructor is private on purpose, so these
     * two functions are the only ways to create an amount. The euro-to-cents
     * conversion itself is eurosToCents in core, which the app uses too (B-25).
     */
    companion object {
        /** Use when the value is already in cents, for example from the database. */
        fun fromCents(cents: Long): Money = Money(cents)

        /** Use for euros from outside (request, query parameter). Rounds to the nearest cent. */
        fun fromEuros(euros: Double): Money = Money(eurosToCents(euros))
    }
}
