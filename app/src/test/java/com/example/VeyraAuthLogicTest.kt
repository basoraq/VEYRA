package com.example

import com.example.data.firebase.isConfigurationCancellation
import com.example.data.firebase.isValidWebClientId
import com.example.data.firebase.mapFirebaseAuthErrorMessage
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VeyraAuthLogicTest {

    @Test
    fun `web client id validation accepts real google oauth client ids and rejects placeholders`() {
        assertTrue(isValidWebClientId("574122560379-8ucoa27qver3jt5pt83fgsd9b0so0634.apps.googleusercontent.com"))
        assertFalse(isValidWebClientId(null))
        assertFalse(isValidWebClientId(""))
        assertFalse(isValidWebClientId("   "))
        assertFalse(isValidWebClientId("YOUR_WEB_CLIENT_ID.apps.googleusercontent.com"))
        assertFalse(isValidWebClientId("invalid-client-id"))
    }

    @Test
    fun `configuration cancellation detector flags play services sha1 and reauth failures`() {
        assertTrue(isConfigurationCancellation("[16] Account reauth failed."))
        assertTrue(isConfigurationCancellation("[28444] Developer console is not set up correctly."))
        assertTrue(isConfigurationCancellation("Caller has been temporarily blocked due to too many canceled sign-in attempts"))
        assertFalse(isConfigurationCancellation("activity is cancelled by the user."))
        assertFalse(isConfigurationCancellation(null))
    }

    @Test
    fun `firebase auth error mapper produces clear turkish diagnostics with error code`() {
        val disabledProvider = mapFirebaseAuthErrorMessage("ERROR_OPERATION_NOT_ALLOWED", "disabled")
        assertTrue(disabledProvider.contains("ERROR_OPERATION_NOT_ALLOWED"))
        assertTrue(disabledProvider.contains("Google"))

        val invalidCred = mapFirebaseAuthErrorMessage("ERROR_INVALID_CREDENTIAL", "invalid")
        assertTrue(invalidCred.contains("ERROR_INVALID_CREDENTIAL"))
        assertTrue(invalidCred.contains("SHA-1"))

        val networkErr = mapFirebaseAuthErrorMessage("ERROR_NETWORK_REQUEST_FAILED", "offline")
        assertTrue(networkErr.contains("ERROR_NETWORK_REQUEST_FAILED"))
    }
}
