package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleData
import com.example.localization.StringsProvider
import com.example.model.AppLanguage
import com.example.model.BookingCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches BookBD`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("BookBD", appName)
    }

    @Test
    fun `all nine booking categories are represented in sample catalog or offers`() {
        val categoriesInServices = SampleData.services.map { it.category }.toSet()
        val categoriesWithOffers = categoriesInServices + BookingCategory.OFFERS
        assertEquals(BookingCategory.entries.toSet(), categoriesWithOffers)
        assertTrue(SampleData.offers.isNotEmpty())
    }

    @Test
    fun `bilingual strings provide English and Bangla labels`() {
        val en = StringsProvider.get(AppLanguage.EN)
        val bn = StringsProvider.get(AppLanguage.BN)
        assertEquals("Home", en.navHome)
        assertEquals("হোম", bn.navHome)
    }
}
