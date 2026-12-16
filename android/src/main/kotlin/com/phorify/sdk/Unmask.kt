package com.phorify.sdk

private const val S0 = 0xC3
private const val S1 = 0x5A
private const val S2 = 0x91
private const val S3 = 0x2E
private const val R0 = 0xA7

internal fun reveal(cipherHex: String, a: Int, b: Int, c: Int, d: Int): String {
    val k0 = (a xor S0) and 0xFF
    val k1 = (b xor S1) and 0xFF
    val k2 = (c xor S2) and 0xFF
    val k3 = (d xor S3) and 0xFF
    val n = cipherHex.length / 2
    val out = ByteArray(n)
    var rolling = R0
    for (i in 0 until n) {
        val enc = cipherHex.substring(i * 2, i * 2 + 2).toInt(16)
        val key = when (i and 3) {
            0 -> k0
            1 -> k1
            2 -> k2
            else -> k3
        }
        val plain = enc xor key xor rolling xor ((i * 17) and 0xFF)
        out[i] = plain.toByte()
        rolling = (rolling + plain + 13) and 0xFF
    }
    return String(out, Charsets.US_ASCII)
}
