package com.phorify.sdk

import org.json.JSONObject

data class DialPlan(
    
    val dialCodes: Map<String, String>,
    val lookupCodePattern: String,
    val stripPattern: String,
    val egyptPattern: String,
    val ksaPattern: String,
) {
    fun dialCodeFor(carrier: Carrier): String? = dialCodes[carrier.name]

    companion object {
        fun fromJson(obj: JSONObject): DialPlan {
            val codes = obj.getJSONObject("dial_codes")
            val map = HashMap<String, String>(codes.length())
            val keys = codes.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = codes.getString(key)
            }
            val p = obj.getJSONObject("patterns")
            return DialPlan(
                dialCodes = map,
                lookupCodePattern = p.getString("lookup_code"),
                stripPattern = p.getString("strip"),
                egyptPattern = p.getString("egypt"),
                ksaPattern = p.getString("ksa"),
            )
        }
    }
}
