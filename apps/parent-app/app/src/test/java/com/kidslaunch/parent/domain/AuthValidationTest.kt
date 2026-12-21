package com.kidslaunch.parent.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidationTest {

    @Test
    fun `email valid dan tidak valid`() {
        assertNull(AuthValidation.emailError("ayah@demo.com"))
        assertNull(AuthValidation.emailError("  ayah@demo.co.id  "))
        assertNotNull(AuthValidation.emailError(""))
        assertNotNull(AuthValidation.emailError("ayah"))
        assertNotNull(AuthValidation.emailError("ayah@demo"))
        assertNotNull(AuthValidation.emailError("a b@demo.com"))
    }

    @Test
    fun `nama wajib dan dibatasi 100 karakter`() {
        assertNull(AuthValidation.nameError("Budi"))
        assertNotNull(AuthValidation.nameError("   "))
        assertNull(AuthValidation.nameError("a".repeat(100)))
        assertNotNull(AuthValidation.nameError("a".repeat(101)))
    }

    @Test
    fun `password baru minimal 8 maksimal 72`() {
        assertNotNull(AuthValidation.newPasswordError(""))
        assertNotNull(AuthValidation.newPasswordError("1234567"))
        assertNull(AuthValidation.newPasswordError("12345678"))
        assertNull(AuthValidation.newPasswordError("a".repeat(72)))
        assertNotNull(AuthValidation.newPasswordError("a".repeat(73)))
    }

    @Test
    fun `password login hanya tidak boleh kosong`() {
        assertNotNull(AuthValidation.loginPasswordError(""))
        assertNull(AuthValidation.loginPasswordError("x"))
    }

    @Test
    fun `konfirmasi harus sama`() {
        assertNull(AuthValidation.confirmPasswordError("abc12345", "abc12345"))
        assertEquals("Konfirmasi password tidak sama", AuthValidation.confirmPasswordError("abc12345", "abc12346"))
        assertNotNull(AuthValidation.confirmPasswordError("abc12345", ""))
    }
}
