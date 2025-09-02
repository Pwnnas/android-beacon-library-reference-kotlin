package org.altbeacon.beaconreference



import org.altbeacon.beaconreference.UrlParser
import org.altbeacon.beaconreference.URL_SCHEME_PREFIXES
import org.altbeacon.beaconreference.URL_SUFFIXES


object UrlParser {
    /**
     * Parses Eddystone URL frame data.
     * Expected format:
     * - byte 0: TX Power (signed 8-bit integer)
     * - byte 1: URL Scheme Prefix
     * - bytes 2-N: Encoded URL (using Eddystone URL encoding)
     */
    fun parse(data: ByteArray): EddystoneUrl? {
        if (data.size < 2) { // Minimum size: TX Power + Scheme Prefix
            return null
        }

        val txPower = data[0].toInt()
        val schemePrefixByte = data[1].toInt() and 0xFF // Ensure unsigned
        val encodedUrlBytes = data.copyOfRange(2, data.size)

        val schemePrefix = URL_SCHEME_PREFIXES.getOrNull(schemePrefixByte)
            ?: return null // Invalid scheme prefix

        val urlBuilder = StringBuilder(schemePrefix)

        var i = 0
        while (i < encodedUrlBytes.size) {
            val byte = encodedUrlBytes[i].toInt() and 0xFF // Ensure unsigned

            if (byte < URL_SUFFIXES.size) {
                // It's a suffix encoding
                urlBuilder.append(URL_SUFFIXES[byte])
            } else {
                // It's a raw character
                urlBuilder.append(byte.toChar())
            }
            i++
        }

        return EddystoneUrl(txPower, urlBuilder.toString())
    }
}