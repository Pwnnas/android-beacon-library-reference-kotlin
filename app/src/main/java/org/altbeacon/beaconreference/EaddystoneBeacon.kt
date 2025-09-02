package org.altbeacon.beaconreference



sealed class EddystoneBeacon {
    // Common properties if needed, e.g., rssi, txPower if available from scan record
}

data class EddystoneUid(
    val txPower: Int,
    val namespaceId: String, // 10 bytes, hex string
    val instanceId: String,  // 6 bytes, hex string
    val reserved: ByteArray? = null // Optional reserved bytes
) : EddystoneBeacon() {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as EddystoneUid

        if (txPower != other.txPower) return false
        if (namespaceId != other.namespaceId) return false
        if (instanceId != other.instanceId) return false
        if (reserved != null) {
            if (other.reserved == null) return false
            if (!reserved.contentEquals(other.reserved)) return false
        } else if (other.reserved != null) return false

        return true
    }

    override fun hashCode(): Int {
        var result = txPower
        result = 31 * result + namespaceId.hashCode()
        result = 31 * result + instanceId.hashCode()
        result = 31 * result + (reserved?.contentHashCode() ?: 0)
        return result
    }
}

data class EddystoneUrl(
    val txPower: Int,
    val url: String
) : EddystoneBeacon()

data class EddystoneTlm(
    val version: Int,
    val voltageMv: Int,
    val temperatureCelsius: Float,
    val advertisingCount: Long,
    val uptimeSeconds: Long
) : EddystoneBeacon()

data class EddystoneEid(
    val txPower: Int,
    val ephemeralId: ByteArray // 8 bytes
) : EddystoneBeacon() {
    val ephemeralIdHex: String
        get() = ephemeralId.toHexString() // Using extension function

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as EddystoneEid

        if (txPower != other.txPower) return false
        if (!ephemeralId.contentEquals(other.ephemeralId)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = txPower
        result = 31 * result + ephemeralId.contentHashCode()
        return result
    }
}

// Represent an unrecognized or unhandled Eddystone frame type
data class EddystoneUnknownFrame(
    val frameTypeByte: Byte,
    val rawData: ByteArray
) : EddystoneBeacon() {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as EddystoneUnknownFrame

        if (frameTypeByte != other.frameTypeByte) return false
        if (!rawData.contentEquals(other.rawData)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = frameTypeByte
        result = 31 * result + rawData.contentHashCode()
        return result
    }
}