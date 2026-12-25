package nl.restpartijen.core.error

import kotlinx.serialization.Serializable

/**
 * Machine-readable error codes (GI-4). One per status code in the table of §10.2,
 * plus [INTERNAL_ERROR] for any other exception.
 */
@Serializable
enum class ErrorCode {
    /** 400 – ValidationException, BadRequestException, RequestValidationException */
    VALIDATION_ERROR,

    /** 401 – UnauthorizedException */
    UNAUTHORIZED,

    /** 403 – ForbiddenException */
    FORBIDDEN,

    /** 404 – NotFoundException */
    NOT_FOUND,

    /** 409 – IllegalStateTransitionException, ConflictException */
    CONFLICT,

    /** 422 – DomainRuleException */
    DOMAIN_RULE_VIOLATION,

    /** 500 – any other exception */
    INTERNAL_ERROR,
}

/**
 * The one error shape for the whole API: { code, message, field? } (GI-4, decision 4.3).
 * On the server, only StatusPages creates it; features throw a DomainException instead.
 *
 * @property code what went wrong, for the client to act on.
 * @property message a readable explanation; never a stacktrace (decision 4.4).
 * @property field what the client has to change, or null when no single field is to blame. Mostly a field of the
 *   request; "openingHours" when a product is refused because the supplier is not open in time (#248).
 */
@Serializable
data class ErrorResponse(val code: ErrorCode, val message: String, val field: String? = null)
