/**
*Created by: ThaiND
*/

package com.looper.ads.revenue

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AdRevenueMetadataTest {

    @Test
    fun `micros retain fractional currency value`() {
        assertEquals(1.234567, revenueInCurrency(valueMicros = 1_234_567L), 0.000000001)
        assertEquals(0.0, revenueInCurrency(valueMicros = 0L), 0.0)
    }

    @Test
    fun `metadata is optional and placement is logical`() {
        val metadata = AdRevenueMetadata(
            adFormat = "native",
            placement = "Home",
        )

        assertNull(AdRevenueMetadata().adFormat)
        assertNull(AdRevenueMetadata().placement)
        assertEquals("Home", metadata.placement)
    }
}
