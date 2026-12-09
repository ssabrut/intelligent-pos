package com.intelligentpos.app.core.validation

enum class ValidationError {
    NAME_BLANK,
    NAME_TAKEN,
    QTY_FORMAT,
    PRICE_FORMAT,
    NUMBER_FORMAT,
    PRICE_NEGATIVE,
    YIELD_INVALID,
    RECIPE_QTY_INVALID,
    RECIPE_DUPLICATE,
    RAW_HAS_RECIPE,
    INGREDIENT_NOT_RAW,
    ITEM_UNAVAILABLE,
    TYPE_LOCKED,
    UNIT_LOCKED,
    SELECT_RANGE_INVALID,
    MIN_EXCEEDS_OPTIONS,
    OPTION_NAME_BLANK,
    OPTION_NAME_DUPLICATE,
    GROUP_UNAVAILABLE,
}

/** Outcome of a save. User mistakes come back here; they are never thrown. */
sealed interface ValidationResult {
    data class Valid(val id: String) : ValidationResult
    data class Invalid(val errors: List<ValidationError>) : ValidationResult
}
