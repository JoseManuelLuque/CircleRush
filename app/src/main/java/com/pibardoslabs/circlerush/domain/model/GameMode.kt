package com.pibardoslabs.circlerush.domain.model

enum class GameMode(val wireName: String) {
    NORMAL("normal"),
    NO_GUIDE("no_guide"),
    SPEED("speed");

    companion object {
        fun fromWire(value: String?): GameMode =
            entries.firstOrNull { it.wireName == value } ?: NORMAL
    }
}
