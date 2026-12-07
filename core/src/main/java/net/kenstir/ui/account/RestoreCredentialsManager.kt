/*
 * Copyright (c) 2026 Kenneth H. Cox
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, see <https://www.gnu.org/licenses/>.
 */

package net.kenstir.ui.account

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.ClearCredentialStateRequest.Companion.TYPE_CLEAR_RESTORE_CREDENTIAL
import androidx.credentials.CreateRestoreCredentialRequest
import androidx.credentials.CreateRestoreCredentialResponse
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetRestoreCredentialOption
import androidx.credentials.RestoreCredential
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.CreateCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.credentials.exceptions.restorecredential.CreateRestoreCredentialDomException
import androidx.credentials.exceptions.restorecredential.E2eeUnavailableException
import net.kenstir.logging.Log
import androidx.core.content.edit

/**
 * Encapsulates Android Credential Manager Restore Credentials functionality for Zero-Tap Sign-In.
 */
object RestoreCredentialsManager {

    private const val TAG = "RestoreCredentials"
    private const val PREFS_NAME = "restore_cred_nobackup"
    private const val KEY_HAS_SYNCED = "has_synced_restore_credential"

    fun hasSyncedRestoreKey(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_HAS_SYNCED, false)
    }

    fun setSyncedRestoreKey(context: Context, synced: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit {
            putBoolean(KEY_HAS_SYNCED, synced)
        }
    }

    /**
     * Creates a restore key on the device.
     * Always attempts with cloud backup enabled first, falling back to local D2D if E2eeUnavailableException occurs.
     */
    suspend fun createRestoreKey(context: Context, requestJson: String): Boolean {
        val credentialManager = CredentialManager.create(context)
        val initialRequest = CreateRestoreCredentialRequest(requestJson, isCloudBackupEnabled = true)

        return try {
            Log.d(TAG, "[creds] Attempting to create cloud restore key...")
            val response = try {
                credentialManager.createCredential(context, initialRequest)
            } catch (e: E2eeUnavailableException) {
                Log.d(TAG, "[creds] Cloud E2EE unavailable; falling back to local D2D restore key", e)
                val fallbackRequest = CreateRestoreCredentialRequest(requestJson, isCloudBackupEnabled = false)
                credentialManager.createCredential(context, fallbackRequest)
            }

            if (response is CreateRestoreCredentialResponse) {
                Log.d(TAG, "[creds] Successfully created restore credential")
                setSyncedRestoreKey(context, synced = true)
                true
            } else {
                Log.d(TAG, "[creds] Unexpected creation response type: ${response::class.java.name}")
                false
            }
        } catch (e: CreateRestoreCredentialDomException) {
            Log.d(TAG, "[creds] Invalid WebAuthn creation JSON format", e)
            false
        } catch (e: CreateCredentialProviderConfigurationException) {
            Log.d(TAG, "[creds] Credential provider not configured or unavailable on device", e)
            false
        } catch (e: IllegalArgumentException) {
            Log.d(TAG, "[creds] Invalid arguments or Base64URL encoding in creation JSON", e)
            false
        } catch (e: CreateCredentialException) {
            Log.d(TAG, "[creds] Failed to create restore credential", e)
            false
        } catch (e: Exception) {
            Log.d(TAG, "[creds] Unexpected error during restore credential creation", e)
            false
        }
    }

    /**
     * Retrieves a transferred restore credential from the device.
     */
    suspend fun getRestoreKey(context: Context, authenticationJson: String): String? {
        val credentialManager = CredentialManager.create(context)
        val option = GetRestoreCredentialOption(authenticationJson)
        val request = GetCredentialRequest(listOf(option))

        return try {
            Log.d(TAG, "[creds] Requesting restore credential...")
            val response = credentialManager.getCredential(context, request)
            val credential = response.credential
            if (credential is RestoreCredential) {
                Log.d(TAG, "[creds] Successfully retrieved RestoreCredential")
                credential.authenticationResponseJson
            } else {
                Log.d(TAG, "[creds] Retrieved credential is not a RestoreCredential: ${credential::class.java.name}")
                null
            }
        } catch (_: NoCredentialException) {
            Log.d(TAG, "[creds] No restore credential present on device")
            null
        } catch (e: GetCredentialProviderConfigurationException) {
            Log.d(TAG, "[creds] Credential provider configuration unavailable on device", e)
            null
        } catch (e: GetCredentialException) {
            Log.d(TAG, "[creds] Failed to retrieve restore credential", e)
            null
        } catch (e: Exception) {
            Log.d(TAG, "[creds] Unexpected error retrieving restore credential", e)
            null
        }
    }

    /**
     * Performs dual-clear of credential state and restore key on user sign-out.
     */
    suspend fun clearRestoreKey(context: Context) {
        val credentialManager = CredentialManager.create(context)
        try {
            Log.d(TAG, "[creds] Clearing standard credential state...")
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: ClearCredentialException) {
            Log.d(TAG, "[creds] Error clearing standard credential state", e)
        }

        try {
            Log.d(TAG, "[creds] Clearing RestoreCredential state...")
            val clearRestoreRequest = ClearCredentialStateRequest(TYPE_CLEAR_RESTORE_CREDENTIAL)
            credentialManager.clearCredentialState(clearRestoreRequest)
        } catch (e: ClearCredentialException) {
            Log.d(TAG, "[creds] Error clearing RestoreCredential state", e)
        }

        setSyncedRestoreKey(context, synced = false)
        Log.d(TAG, "[creds] Cleared local restore credential sync state")
    }

    /**
     * Standard WebAuthn FIDO2 creation options JSON stub for testing/fallback.
     */
    fun getMockCreationOptionsJson(userHandle: String = "user_123"): String {
        return """
            {
              "challenge": "dGVzdF9jaGFsbGVuZ2VfMTIzNDU2Nzg5MA",
              "rp": {
                "name": "Hemlock Library",
                "id": "acorn.biblio.org"
              },
              "user": {
                "id": "$userHandle",
                "name": "user@acorn.biblio.org",
                "displayName": "Acorn User"
              },
              "pubKeyCredParams": [
                {
                  "type": "public-key",
                  "alg": -7
                },
                {
                  "type": "public-key",
                  "alg": -257
                }
              ],
              "attestation": "none",
              "authenticatorSelection": {
                "requireResidentKey": true,
                "residentKey": "required",
                "userVerification": "required"
              }
            }
        """.trimIndent()
    }

    /**
     * Standard WebAuthn FIDO2 request options JSON stub for testing/fallback.
     */
    fun getMockRequestOptionsJson(): String {
        return """
            {
              "challenge": "dGVzdF9jaGFsbGVuZ2VfMTIzNDU2Nzg5MA",
              "allowCredentials": [],
              "rpId": "acorn.biblio.org",
              "userVerification": "discouraged"
            }
        """.trimIndent()
    }
}
