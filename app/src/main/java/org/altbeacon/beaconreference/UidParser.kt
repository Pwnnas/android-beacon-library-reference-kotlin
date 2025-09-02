package org.altbeacon.beaconreference




object UidParser {
    /**
     * Parses Eddystone UID frame data.
     * Expected format:
     * - byte 0: TX Power (signed 8-bit integer)
     * - bytes 1-10: Namespace ID (10 bytes)
     * - bytes 11-16: Instance ID (6 bytes)
     * - bytes 17-17: Reserved (optional, typically 0 or missing on shorter frames)
     */
    fun parse(data: ByteArray): EddystoneUid? {
        if (data.size < 17) { // Minimum size: TX + Namespace (10) + Instance (6)
            return null
        }

        val txPower = data[0].toInt()
        val namespaceId = data.copyOfRange(1, 11).toHexString()
        val instanceId = data.copyOfRange(11, 17).toHexString()

        val reserved = if (data.size >= 18) { // Check if reserved byte exists
            data.copyOfRange(17, data.size)
        } else {
            null
        }

        return EddystoneUid(txPower, namespaceId, instanceId, reserved)
    }
}