package org.altbeacon.beaconreference



object EidParser {
    /**
     * Parses Eddystone EID frame data.
     * Expected format:
     * - byte 0: TX Power (signed 8-bit integer)
     * - bytes 1-8: Ephemeral ID (8 bytes)
     */
    fun parse(data: ByteArray): EddystoneEid? {
        if (data.size < 9) { // Minimum size: TX Power + EID (8 bytes)
            return null
        }

        val txPower = data[0].toInt()
        val ephemeralId = data.copyOfRange(1, 9)

        return EddystoneEid(txPower, ephemeralId)
    }
}