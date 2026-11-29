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
    assertEquals("Photo Select Pro", appName)
  }

  @Test
  fun `password hash verifies valid and rejects wrong secret`() {
    val hash = com.example.security.PasswordHasher.hashSecret("StudioSecret99!")
    org.junit.Assert.assertTrue(hash.startsWith("pbkdf2_sha256$"))
    org.junit.Assert.assertTrue(com.example.security.PasswordHasher.verifySecret("StudioSecret99!", hash))
    org.junit.Assert.assertFalse(com.example.security.PasswordHasher.verifySecret("WrongPass", hash))
  }
}
