package com.phorify.sdk

internal object PhoneNumberParser {
    
    fun extractMobile(rawResponse: String, plan: DialPlan): String? {
        if (rawResponse.isBlank()) return null
        val normalized = normalizeDigits(rawResponse).replace(Regex(plan.stripPattern), "")
        Regex(plan.egyptPattern).find(normalized)?.let { return "0${it.groupValues[1]}" }
        Regex(plan.ksaPattern).find(normalized)?.let { return "0${it.groupValues[1]}" }
        return null
    }

    private fun normalizeDigits(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                in '٠'..'٩' -> append('0' + (ch - '٠')) 
                in '۰'..'۹' -> append('0' + (ch - '۰')) 
                else -> append(ch)
            }
        }
    }
}
