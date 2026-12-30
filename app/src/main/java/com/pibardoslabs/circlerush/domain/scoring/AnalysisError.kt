package com.pibardoslabs.circlerush.domain.scoring

enum class AnalysisError {
    INVALID_POINTS,
    TOO_FEW_POINTS,
    TOO_MANY_POINTS,
    TOO_SMALL,
    TOO_LARGE,
    NOT_A_CIRCLE,
    NOT_CLOSED,
    INCOMPLETE_CIRCLE,
    MULTIPLE_LOOPS,
    UNSTABLE_DRAWING,
    TOO_SLOW
}
