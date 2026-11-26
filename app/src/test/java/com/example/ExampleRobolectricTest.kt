package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Wang AI Video Maker", appName)
  }

  @Test
  fun `normalize backend url appends trailing slash and scheme`() {
    assertEquals(
      "https://api.example.com/",
      com.example.data.local.AppPreferences.normalizeUrl("https://api.example.com")
    )
    assertEquals(
      "http://192.168.1.10:3000/",
      com.example.data.local.AppPreferences.normalizeUrl("192.168.1.10:3000")
    )
  }
}
