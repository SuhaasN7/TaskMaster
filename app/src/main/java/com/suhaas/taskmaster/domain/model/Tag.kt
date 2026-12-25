package com.suhaas.taskmaster.domain.model

data class Tag(
    val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        private val INVALID_TAG_CHARS = Regex("""[^A-Za-z0-9_-]""")

        /**
         * Normalizes raw user/NLP tag input into a clean lowercase token without leading '#'.
         * Returns empty string if no valid characters remain.
         */
        fun normalizeName(raw: String): String {
            val stripped = raw.trim().removePrefix("#").trim()
            if (stripped.isEmpty()) return ""
            return stripped
                .replace(Regex("""\s+"""), "-")
                .replace(INVALID_TAG_CHARS, "")
                .trim('-', '_')
                .lowercase()
                .take(30)
        }
    }
}
