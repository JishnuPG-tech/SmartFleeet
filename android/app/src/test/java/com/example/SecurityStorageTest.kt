package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PinHasher
import com.example.data.local.PreferencesRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecurityStorageTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `offline verifier is salted and does not store the password`() {
        val password = "test-password-9081"
        val first = PinHasher.hash("+919876543210", password)
        val second = PinHasher.hash("+919876543210", password)

        assertNotEquals(password, first)
        assertNotEquals(first, second)
        assertTrue(PinHasher.verify("+919876543210", password, first))
        assertFalse(PinHasher.verify("+919876543210", "wrong-password", first))
    }

    @Test
    fun `session token is encrypted and round trips through keystore`() {
        val preferences = context.getSharedPreferences("smartfleet_session", Context.MODE_PRIVATE)
        preferences.edit().clear().commit()
        val repository = PreferencesRepository(context)
        val token = "header.payload.signature"

        repository.setAuthToken(token)

        val stored = preferences.getString("jwt_token", null)
        assertTrue(stored!!.startsWith("v1:"))
        assertFalse(stored.contains(token))
        assertEquals(token, repository.getAuthToken())

        repository.setAuthToken(null)
        assertNull(repository.getAuthToken())
    }

    @Test
    fun `legacy plaintext session token is removed`() {
        val preferences = context.getSharedPreferences("smartfleet_session", Context.MODE_PRIVATE)
        preferences.edit().putString("jwt_token", "header.payload.signature").commit()

        assertNull(PreferencesRepository(context).getAuthToken())
        assertNull(preferences.getString("jwt_token", null))
    }
}
