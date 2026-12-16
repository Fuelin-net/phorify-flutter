package com.phorify.sdk

enum class PhorifyMode {
    
    DEVELOPMENT,

    
    LIVE,
}

internal fun baseUrlOf(mode: PhorifyMode): String = when (mode) {
    PhorifyMode.DEVELOPMENT -> reveal("80f1422de3fca2b66e3f9fa96bd27a4b0a63c3d260037d580862f6", 140, 210, 24, 94)
    PhorifyMode.LIVE -> reveal("91cc1be0f2c1fb7b6d14d61394f339d4442bd70264c232", 157, 239, 65, 147)
}
