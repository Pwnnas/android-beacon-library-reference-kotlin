package com.example.eddystone.parsers

import com.example.eddystone.EddystoneBeacon
import com.example.eddystone.EddystoneFrameType
import com.example.eddystone.EddystoneUnknownFrame

object EddystoneParser {

    // Eddystone Service UUID
    const val EDDYSTONE_SERVICE_UUID = 0xFEAA

    /**
     * Parses the raw service data byte array extracted from a Bluetooth LE advertisement.
     * This byte array should be the value associated with the Eddystone Service UUID (0xFEAA).
     *
     * @param serviceData The byte array representing the Eddystone service data.
     * @param rawScanRecord The full raw advertisement bytes (optional, for debugging/advanced use)
     * @return An EddystoneBeacon object if successfully parsed, or null if the data is invalid/empty,
     *         or EddystoneUnknownFrame if the frame type is not recognized.
     */
    fun parse(serviceData: ByteArray?, rawScanRecord: ByteArray? = null): EddystoneBeacon? { // Added rawScanRecord
        if (serviceData == null || serviceData.isEmpty()) {
            return null
        }

        val frameTypeByte = serviceData[0]
        val frameType = EddystoneFrameType.fromByte(frameTypeByte)
        val frameData = serviceData.copyOfRange(1, serviceData.size) // Data after the frame type byte

        return when (frameType) {
            EddystoneFrameType.UID -> UidParser.parse(frameData)
            EddystoneFrameType.URL -> UrlParser.parse(frameData)
            EddystoneFrameType.TLM -> TlmParser.parse(frameData)
            EddystoneFrameType.EID -> EidParser.parse(frameData)
            else -> EddystoneUnknownFrame(frameTypeByte, serviceData) // Pass rawData for unknown frames
        }
    }
}