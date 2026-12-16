package com.phorify.sdk

enum class Carrier(
    val displayName: String,
    val mccMnc: String,
    val country: String, 
    private val nameHints: List<String>,
) {
    VODAFONE(
        reveal("d7b91870612f8408", 229, 151, 73, 251),
        reveal("a425d47be0", 246, 180, 114, 48),
        reveal("06e4", 7, 209, 155, 101),
        listOf(reveal("0ae0b5f17c762949", 24, 238, 196, 154), reveal("3b0cee6080", 41, 11, 237, 207)),
    ),
    ORANGE(
        reveal("11124687b19d", 58, 40, 22, 4),
        reveal("19d499725e", 75, 69, 63, 57),
        reveal("06e4", 7, 209, 155, 101),
        listOf(reveal("5778180d37f7", 92, 98, 104, 110), reveal("647adddb06e479", 109, 127, 145, 163)),
    ),
    
    ETISALAT(
        reveal("5f5a1a46e8217b30", 126, 156, 186, 216),
        reveal("dd28454698", 143, 185, 227, 13),
        reveal("06e4", 7, 209, 155, 101),
        listOf(reveal("a1a2", 160, 214, 12, 66), reveal("b0d57509c76ed4bfbcc66ce2317c", 177, 243, 53, 119)),
    ),
    WE(
        reveal("f115", 194, 16, 94, 172),
        reveal("81bc21aac3", 211, 45, 135, 225),
        reveal("06e4", 7, 209, 155, 101),
        listOf(
            reveal("f74f", 228, 74, 176, 22),
            reveal("e5619c2094f232d9c349652a8f", 245, 103, 217, 75),
            reveal("1682062ca0", 6, 132, 2, 128),
        ),
    ),

    
    STC(
        reveal("20b9b3", 23, 161, 43, 181),
        reveal("782ff0a33f", 40, 190, 84, 234),
        reveal("2ed6", 57, 219, 125, 31),
        listOf(
            reveal("5de0de", 74, 248, 166, 84),
            reveal("4c189eec", 91, 21, 207, 137),
            reveal("6900e572b8ea4a19", 108, 50, 248, 190),
            reveal("6a42729d1b9e8963447e7070ea", 125, 79, 33, 243),
            reveal("80580252e4", 142, 108, 74, 40),
        ),
    ),
    MOBILY(
        reveal("b6acdfc51624", 159, 137, 115, 93),
        reveal("e03738dba5", 176, 166, 156, 146),
        reveal("2ed6", 57, 219, 125, 31),
        listOf(
            reveal("c8c689bfa84e", 193, 195, 197, 199),
            reveal("d3c6ae99b1785d51eece5c7259672a", 210, 224, 238, 252),
        ),
    ),
    ZAIN_KSA(
        reveal("ddd9b1b0", 227, 253, 23, 49),
        reveal("a48be42fe6", 244, 26, 64, 102),
        reveal("2ed6", 57, 219, 125, 31),
        listOf(reveal("1b332ffa", 5, 55, 105, 155)),
    ),
    VIRGIN_MOBILE(
        reveal("247cd3558bdc2155d9921665b9", 22, 84, 146, 208),
        reveal("77e01f4c34", 39, 113, 187, 5),
        reveal("2ed6", 57, 219, 125, 31),
        listOf(reveal("2a86855f45e6", 56, 142, 228, 58)),
    ),
    LEBARA(
        reveal("6185aef2f30b", 73, 171, 13, 111),
        reveal("0a5992ed4a", 90, 200, 54, 164),
        reveal("2ed6", 57, 219, 125, 31),
        listOf(reveal("63eb1ca4f165", 107, 229, 95, 217)),
    ),
    SALAM(
        reveal("4b2f229cca", 124, 2, 136, 14),
        reveal("dd8e150a92", 141, 31, 177, 67),
        reveal("2ed6", 57, 219, 125, 31),
        listOf(reveal("8931900a08", 158, 60, 218, 120)),
    ),
    RED_BULL(
        reveal("9971ac797c467ff81dd13786827323", 175, 89, 3, 173),
        reveal("90e788aad5", 192, 118, 44, 226),
        reveal("2ed6", 57, 219, 125, 31),
        listOf(reveal("c79b1a23024ce982", 209, 147, 85, 23), reveal("f4b8313a682996", 226, 176, 126, 76)),
    ),
    
    FRIENDI(
        reveal("d10e04167b7a74", 243, 205, 167, 129),
        "",
        reveal("2ed6", 57, 219, 125, 31),
        listOf(reveal("06c993c16c7d23", 4, 234, 208, 182)),
    ),
    ;

    companion object {
        fun fromSim(operatorCode: String?, operatorName: String?): Carrier? {
            val code = operatorCode?.trim().orEmpty()
            if (code.isNotEmpty()) {
                entries.firstOrNull { it.mccMnc == code }?.let { return it }
            }
            val name = operatorName?.trim()?.lowercase().orEmpty()
            if (name.isEmpty()) return null
            val we = reveal("0602", 21, 7, 249, 235)
            val wePre = reveal("35212c", 38, 36, 34, 32)
            val weSuf = reveal("73a9c5", 55, 65, 75, 85)
            return entries.firstOrNull { carrier ->
                carrier.nameHints.any { hint ->
                    if (hint == we) name == we || name.startsWith(wePre) || name.endsWith(weSuf)
                    else name.contains(hint)
                }
            }
        }

        
        fun forCountry(simCountry: String?): List<Carrier> {
            val iso = simCountry?.trim()?.lowercase()
            return entries.filter { it.country == iso }.ifEmpty { entries.toList() }
        }
    }
}
