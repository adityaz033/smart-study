package com.example

import com.example.data.remote.AuthAndProfileRepository
import com.example.data.remote.INITIAL_SUPER_ADMIN_EMAIL
import com.example.data.remote.UserRole
import com.example.ui.navigation.AdminPanelRoute
import com.example.ui.navigation.StudyRoute
import com.example.ui.navigation.resolveStartDestinationForRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminRbacAndRoutingUnitTest {

    @Test
    fun `designated Super Admin email with verified email resolves to SUPER_ADMIN and routes to AdminPanelRoute`() {
        val role = AuthAndProfileRepository.resolveRoleFromTokenAndDoc(
            email = INITIAL_SUPER_ADMIN_EMAIL,
            emailVerified = true,
            claims = emptyMap(),
            adminDocRole = null
        )
        assertEquals(UserRole.SUPER_ADMIN, role)
        assertTrue(role.isAdminAccessAllowed)
        assertEquals(AdminPanelRoute, resolveStartDestinationForRole(role))

        // Case-insensitive match also works cleanly
        val upperRole = AuthAndProfileRepository.resolveRoleFromTokenAndDoc(
            email = "AdityaGamer1007@Gmail.com",
            emailVerified = true,
            claims = emptyMap(),
            adminDocRole = null
        )
        assertEquals(UserRole.SUPER_ADMIN, upperRole)
    }

    @Test
    fun `second normal Gmail account receives NORMAL_USER and routes to StudyRoute`() {
        val role = AuthAndProfileRepository.resolveRoleFromTokenAndDoc(
            email = "second.user@gmail.com",
            emailVerified = true,
            claims = emptyMap(),
            adminDocRole = null
        )
        assertEquals(UserRole.NORMAL_USER, role)
        assertFalse(role.isAdminAccessAllowed)
        assertEquals(StudyRoute, resolveStartDestinationForRole(role))
    }

    @Test
    fun `unverified spoofed Super Admin email is rejected and downgraded to NORMAL_USER`() {
        val role = AuthAndProfileRepository.resolveRoleFromTokenAndDoc(
            email = INITIAL_SUPER_ADMIN_EMAIL,
            emailVerified = false,
            claims = mapOf("role" to "SUPER_ADMIN", "super_admin" to true),
            adminDocRole = "super_admin"
        )
        assertEquals(UserRole.NORMAL_USER, role)
        assertFalse(role.isAdminAccessAllowed)
    }

    @Test
    fun `refreshed custom claims and server admins doc persist SUPER_ADMIN and ADMIN roles`() {
        val claimedSuper = AuthAndProfileRepository.resolveRoleFromTokenAndDoc(
            email = "ops@smartstudy.internal",
            emailVerified = true,
            claims = mapOf("role" to "SUPER_ADMIN", "super_admin" to true),
            adminDocRole = null
        )
        assertEquals(UserRole.SUPER_ADMIN, claimedSuper)

        val docAdmin = AuthAndProfileRepository.resolveRoleFromTokenAndDoc(
            email = "moderator@gmail.com",
            emailVerified = true,
            claims = emptyMap(),
            adminDocRole = "admin"
        )
        assertEquals(UserRole.ADMIN, docAdmin)
        assertTrue(docAdmin.isAdminAccessAllowed)
        assertEquals(AdminPanelRoute, resolveStartDestinationForRole(docAdmin))
    }

    @Test
    fun `missing or invalid role claims strictly default to NORMAL_USER`() {
        val missing = AuthAndProfileRepository.resolveRoleFromTokenAndDoc(
            email = "student@gmail.com",
            emailVerified = true,
            claims = emptyMap(),
            adminDocRole = null
        )
        val corrupted = AuthAndProfileRepository.resolveRoleFromTokenAndDoc(
            email = "student@gmail.com",
            emailVerified = true,
            claims = mapOf("role" to "OWNER_BYPASS"),
            adminDocRole = "ROOT"
        )
        assertEquals(UserRole.NORMAL_USER, missing)
        assertEquals(UserRole.NORMAL_USER, corrupted)
    }
}
