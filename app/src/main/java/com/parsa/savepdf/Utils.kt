package com.parsa.savepdf

fun safeName(s: String): String =
    s.replace(Regex("[\\\\/:*?\"<>|\\r\\n]"), " ").replace(Regex("\\s+"), " ").trim().take(80)
