package com.intelligentpos.app.core.model

/** Amount of a stock item in thousandths of its unit (1 g = 1000), so stock math never drifts. */
@JvmInline
value class Quantity(val milli: Long) {

    /** Indonesian style: decimal comma, no thousands separator. */
    fun format(): String {
        val abs = kotlin.math.abs(milli)
        val sign = if (milli < 0) "-" else ""
        val fraction = (abs % 1000).toString().padStart(3, '0').trimEnd('0')
        val whole = sign + (abs / 1000)
        return if (fraction.isEmpty()) whole else "$whole,$fraction"
    }

    companion object {
        private val PATTERN = Regex("""(\d{1,9})(?:([.,])(\d{1,3}))?""")

        /** Non-negative amounts only. Returns null for anything unclear. */
        fun parse(text: String): Quantity? {
            val match = PATTERN.matchEntire(text.trim()) ?: return null
            val (whole, separator, fraction) = match.destructured
            // "1.000" means one thousand in Indonesian. Refuse it rather than guess.
            if (separator == "." && fraction.length == 3 && whole != "0") return null
            return Quantity(whole.toLong() * 1000 + fraction.padEnd(3, '0').toLong())
        }
    }
}
