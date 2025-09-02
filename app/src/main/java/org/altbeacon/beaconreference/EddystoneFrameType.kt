package org.altbeacon.beaconreference



enum class EddystoneFrameType(val byteValue: Byte) {
    UID(0x00),
    URL(0x10),
    TLM(0x20),
    EID(0x30),
    RESERVED(0x40), // Reserved for future use
    UNKNOWN(-1),    // For unhandled types
    ;

    companion object {
        fun fromByte(byte: Byte): EddystoneFrameType {
            return values().firstOrNull { it.byteValue == byte } ?: UNKNOWN
        }
    }
}