package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.pdf.BlankPageTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("INKBOOK", appName)
  }

  @Test
  fun `verify blank page templates`() {
    val defaultTemplate = BlankPageTemplate.BLACK_BLANK
    assertEquals("Pitch Black Blank", defaultTemplate.displayName)
    assertEquals(true, defaultTemplate.isDark)
    assertNotNull(BlankPageTemplate.WHITE_BLANK)
    assertNotNull(BlankPageTemplate.BLACK_RULED)
  }
}
