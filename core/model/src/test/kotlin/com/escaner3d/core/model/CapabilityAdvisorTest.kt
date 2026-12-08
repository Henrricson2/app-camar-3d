package com.escaner3d.core.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CapabilityAdvisorTest {
    private val gib = 1024L * 1024 * 1024
    private fun caps(ram: Long, cores: Int, abis: List<String> = listOf("arm64-v8a")) = DeviceCapabilities(
        "X", "Y", "15", 35, null, abis, cores, ram, ram / 2, false, 10 * gib, true, emptyList(),
        ArCoreSupport.SUPPORTED_INSTALLED, true,
    )

    @Test fun gamaAltaPermiteLocal() = assertTrue(CapabilityAdvisor.recommend(caps(12 * gib, 8)).localFeasible)

    @Test fun pocaRamNoPermiteLocal() = assertFalse(CapabilityAdvisor.recommend(caps(4 * gib, 8)).localFeasible)

    @Test fun treintaYDosBitsNoPermiteLocal() =
        assertFalse(CapabilityAdvisor.recommend(caps(12 * gib, 8, listOf("armeabi-v7a"))).localFeasible)
}
