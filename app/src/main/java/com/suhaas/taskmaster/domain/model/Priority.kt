package com.suhaas.taskmaster.domain.model

enum class Priority(val level: Int, val label: String) {
    NONE(0, "None"),
    LOW(1, "Low"),
    MEDIUM(2, "Medium"),
    HIGH(3, "High");

    companion object {
        fun fromLevel(level: Int): Priority =
            entries.find { it.level == level } ?: NONE
    }
}
