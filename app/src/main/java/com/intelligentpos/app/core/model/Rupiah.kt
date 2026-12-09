package com.intelligentpos.app.core.model

/** Whole rupiah. */
@JvmInline
value class Rupiah(val amount: Long) {

    fun format(): String = "Rp" + amount.toString().reversed().chunked(3).joinToString(".").reversed()

    companion object {
        private val PATTERN = Regex("""\d{1,12}|\d{1,3}(\.\d{3}){1,3}""")

        fun parse(text: String): Rupiah? {
            val cleaned = text.trim().removePrefix("Rp").trim()
            if (!PATTERN.matches(cleaned)) return null
            return Rupiah(cleaned.replace(".", "").toLong())
        }
    }
}
