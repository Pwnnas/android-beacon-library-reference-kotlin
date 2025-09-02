package org.altbeacon.beaconreference



fun ByteArray.toHexString(): String =
    joinToString("") { "%02x".format(it) }

fun ByteArray.toUnsignedInt(startIndex: Int, length: Int): Int {
    if (startIndex + length > this.size) {
        throw IndexOutOfBoundsException("Not enough bytes for unsigned int conversion.")
    }
    var result = 0
    for (i in 0 until length) {
        result = (result shl 8) or (this[startIndex + i].toInt() and 0xFF)
    }
    return result
}

fun byteArrayToLong(bytes: ByteArray): Long {
    var result: Long = 0
    for (i in bytes.indices) {
        result = (result shl 8) or (bytes[i].toLong() and 0xFF)
    }
    return result
}

// URL Scheme Prefix Map
val URL_SCHEME_PREFIXES = arrayOf(
    "http://www.",
    "https://www.",
    "http://",
    "https://"
)

// URL Suffix Map
val URL_SUFFIXES = arrayOf(
    ".com/", ".org/", ".edu/", ".net/", ".info/", ".biz/", ".gov/", ".mobi/",
    ".co.jp/", ".co.uk/", ".com.au/", ".com.net/", ".com.cn/", ".co.in/",
    ".io/", ".app/" // Common additions
)