package com.openscaleapp.data.ble

import com.openscaleapp.domain.model.DeviceType
import com.openscaleapp.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChipseaScaleParserTest {

    @Test
    fun parsePayload_validStabilizedWeightAndImpedance() {
        val payload = byteArrayOf(
            0xC0.toByte(), 0x01.toByte(),
            0x1E.toByte(), 0x1E.toByte(),
            0x17.toByte(), 0x70.toByte(),
            0x0A.toByte(), 0x11.toByte(),
            0x25.toByte(),
            0x80.toByte(), 0xF4.toByte(), 0x16.toByte(), 0x01.toByte(), 0x47.toByte(), 0x50.toByte()
        )

        val measurement = ChipseaScaleParser.parsePayload(payload)
        assertNotNull(measurement)
        assertEquals(77.10f, measurement!!.weightKg, 0.001f)
        assertEquals(77.10f, measurement.displayWeight, 0.001f)
        assertEquals(600.0f, measurement.impedanceOhm, 0.001f)
        assertTrue(measurement.isStabilized)
        assertEquals(WeightUnit.KG, measurement.unit)
        assertEquals(DeviceType.BODY_FAT_SCALE, measurement.deviceType)
        assertEquals(1, measurement.sequenceIndex)
        assertEquals(0x0A11, measurement.productId)
        assertEquals("80:F4:16:01:47:50", measurement.macAddress)
        assertTrue(measurement.hasImpedance)
    }

    @Test
    fun parsePayload_realScaleProperty0x25_bodyFatScaleInKgStabilized() {
        val payload = byteArrayOf(
            0xC0.toByte(), 0x1D.toByte(),
            0x1B.toByte(), 0x3F.toByte(),
            0x17.toByte(), 0x70.toByte(),
            0x0A.toByte(), 0x11.toByte(),
            0x25.toByte(),
            0x80.toByte(), 0xF4.toByte(), 0x16.toByte(), 0x01.toByte(), 0x47.toByte(), 0x50.toByte()
        )

        val measurement = ChipseaScaleParser.parsePayload(payload)
        assertNotNull(measurement)
        assertTrue(measurement!!.isStabilized)
        assertEquals(WeightUnit.KG, measurement.unit)
        assertEquals(DeviceType.BODY_FAT_SCALE, measurement.deviceType)
        assertEquals(69.75f, measurement.displayWeight, 0.01f)
        assertEquals(69.75f, measurement.weightKg, 0.01f)
        assertEquals(600.0f, measurement.impedanceOhm, 0.01f)
    }

    @Test
    fun parsePayload_realScaleProperty0x35_bodyFatScaleInPoundsStabilized() {
        val payload = byteArrayOf(
            0xC0.toByte(), 0x08.toByte(),
            0x3A.toByte(), 0x98.toByte(),
            0x17.toByte(), 0x70.toByte(),
            0x0A.toByte(), 0x11.toByte(),
            0x35.toByte(),
            0x80.toByte(), 0xF4.toByte(), 0x16.toByte(), 0x01.toByte(), 0x47.toByte(), 0x50.toByte()
        )

        val measurement = ChipseaScaleParser.parsePayload(payload)
        assertNotNull(measurement)
        assertTrue(measurement!!.isStabilized)
        assertEquals(WeightUnit.LB, measurement.unit)
        assertEquals(DeviceType.BODY_FAT_SCALE, measurement.deviceType)
        assertEquals(150.00f, measurement.displayWeight, 0.01f)
        assertEquals(600.0f, measurement.impedanceOhm, 0.001f)
    }

    @Test
    fun parsePayload_realScaleProperty0x24_bodyFatScaleInKgMeasuring() {
        val payloadLive = byteArrayOf(
            0xC0.toByte(), 0x03.toByte(),
            0x1E.toByte(), 0x1E.toByte(),
            0x00.toByte(), 0x00.toByte(),
            0x0A.toByte(), 0x11.toByte(),
            0x24.toByte(),
            0x80.toByte(), 0xF4.toByte(), 0x16.toByte(), 0x01.toByte(), 0x47.toByte(), 0x50.toByte()
        )

        val mLive = ChipseaScaleParser.parsePayload(payloadLive)
        assertNotNull(mLive)
        assertFalse(mLive!!.isStabilized)
        assertEquals(DeviceType.BODY_FAT_SCALE, mLive.deviceType)
        assertEquals(WeightUnit.KG, mLive.unit)
        assertEquals(77.10f, mLive.weightKg, 0.01f)
    }

    @Test
    fun parsePayload_macAddressFallbackWhenZero() {
        val payload = byteArrayOf(
            0xC0.toByte(), 0x01.toByte(),
            0x1E.toByte(), 0x1E.toByte(),
            0x17.toByte(), 0x70.toByte(),
            0x0A.toByte(), 0x11.toByte(),
            0x25.toByte(),
            0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x00.toByte()
        )

        val measurement = ChipseaScaleParser.parsePayload(payload, fallbackMac = "80:F4:16:01:47:50")
        assertNotNull(measurement)
        assertEquals("80:F4:16:01:47:50", measurement!!.macAddress)
    }

    @Test
    fun parsePayload_liveMeasuringNotStabilized() {
        val payload = byteArrayOf(
            0xC0.toByte(), 0x02.toByte(),
            0x19.toByte(), 0x64.toByte(),
            0x00.toByte(), 0x00.toByte(),
            0x0A.toByte(), 0x11.toByte(),
            0x24.toByte(),
            0x80.toByte(), 0xF4.toByte(), 0x16.toByte(), 0x01.toByte(), 0x47.toByte(), 0x50.toByte()
        )

        val measurement = ChipseaScaleParser.parsePayload(payload)
        assertNotNull(measurement)
        assertEquals(65.00f, measurement!!.weightKg, 0.001f)
        assertEquals(0.0f, measurement.impedanceOhm, 0.001f)
        assertFalse(measurement.isStabilized)
        assertFalse(measurement.hasImpedance)
    }

    @Test
    fun parsePayload_invalidPackets() {
        assertNull(ChipseaScaleParser.parsePayload(byteArrayOf()))
        assertNull(ChipseaScaleParser.parsePayload(byteArrayOf(0xC0.toByte(), 0x01.toByte(), 0x02.toByte())))

        val wrongId = ByteArray(15) { 0x00 }
        wrongId[0] = 0xAA.toByte()
        assertNull(ChipseaScaleParser.parsePayload(wrongId))

        val extremeWeight = ByteArray(15) { 0x00 }
        extremeWeight[0] = 0xC0.toByte()
        extremeWeight[2] = 0xFF.toByte()
        extremeWeight[3] = 0xFF.toByte()
        assertNull(ChipseaScaleParser.parsePayload(extremeWeight))
    }

    @Test
    fun findAndParseFromRawBytes_extractsFromBleAdPacket() {
        val packet = byteArrayOf(
            0x02, 0x01, 0x06,
            0x10, 0xFF.toByte(),
            0xC0.toByte(), 0x05.toByte(),
            0x1E.toByte(), 0x1E.toByte(),
            0x17.toByte(), 0x70.toByte(),
            0x0A.toByte(), 0x11.toByte(),
            0x25.toByte(),
            0x80.toByte(), 0xF4.toByte(), 0x16.toByte(), 0x01.toByte(), 0x47.toByte(), 0x50.toByte()
        )

        val measurement = ChipseaScaleParser.findAndParseFromRawBytes(packet)
        assertNotNull(measurement)
        assertEquals(77.10f, measurement!!.weightKg, 0.001f)
        assertEquals("80:F4:16:01:47:50", measurement.macAddress)
    }
}
