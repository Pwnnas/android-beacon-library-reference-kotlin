package org.altbeacon.beaconreference



object TlmParser {
    /**
     * Parses Eddystone TLM (Telemetry) frame data.
     * Expected format:
     * - byte 0: TLM Version (currently 0x00 for unencrypted, 0x01 for encrypted)
     * - bytes 1-2: Battery Voltage (unsigned 16-bit, mv)
     * - bytes 3-4: Beacon Temperature (signed 8.8 fixed-point, degrees Celsius)
     * - bytes 5-8: Advertising PDU Count (unsigned 32-bit, little-endian)
     * - bytes 9-12: Uptime (unsigned 32-bit, little-endian, seconds)
     */
    fun parse(data: ByteArray): EddystoneTlm? {
        if (data.size < 13) { // TLM V0 is 13 bytes total (1+2+2+4+4)
            return null
        }

        val version = data[0].toInt()

        // Only TLM V0 (unencrypted) is directly parsed here.
        // TLM V1 is encrypted and requires a separate key management system.
        if (version != 0x00) {
            // Handle encrypted or future versions differently
            return null // Or return a specific TLM type indicating encryption
        }

        val voltageMv = data.copyOfRange(1, 3).let {
            ((it[0].toInt() and 0xFF) shl 8) or (it[1].toInt() and 0xFF)
        }

        val rawTemperature = data.copyOfRange(3, 5).let {
            // Signed 8.8 fixed point: (MSB << 8) | LSB
            // Convert to short to handle signed nature, then divide by 256.0
            val tempInt = ((it[0].toInt() shl 8) or (it[1].toInt() and 0xFF)).toShort()
            tempInt / 256.0f
        }

        val advertisingCount = byteArrayToLong(data.copyOfRange(5, 9))
        val uptimeSeconds = byteArrayToLong(data.copyOfRange(9, 13))

        return EddystoneTlm(
            version = version,
            voltageMv = voltageMv,
            temperatureCelsius = rawTemperature,
            advertisingCount = advertisingCount,
            uptimeSeconds = uptimeSeconds
        )
    }
}