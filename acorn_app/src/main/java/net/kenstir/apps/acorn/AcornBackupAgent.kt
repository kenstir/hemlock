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

package net.kenstir.apps.acorn

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.os.ParcelFileDescriptor
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import net.kenstir.logging.Log
import net.kenstir.ui.account.RestoreCredentialsManager

/**
 * BackupAgent for Acorn app supporting Tier-1 background Zero-Tap Sign-In restoration.
 */
class AcornBackupAgent : BackupAgent() {

    override fun onRestoreFinished() {
        super.onRestoreFinished()
        Log.d(TAG, "[creds] Background restoration finished. Checking restore credentials...")

        runBlocking(Dispatchers.IO) {
            try {
                val requestJson = RestoreCredentialsManager.getMockRequestOptionsJson()
                val restoreResponse = RestoreCredentialsManager.getRestoreKey(this@AcornBackupAgent, requestJson)
                if (!restoreResponse.isNullOrEmpty()) {
                    Log.d(TAG, "[creds] Zero-Tap Sign-In RestoreCredential successfully retrieved in background")
                    try {
                        if (FirebaseApp.getApps(this@AcornBackupAgent).isEmpty()) {
                            FirebaseApp.initializeApp(this@AcornBackupAgent)
                        }
                        if (FirebaseApp.getApps(this@AcornBackupAgent).isNotEmpty()) {
                            val token = FirebaseMessaging.getInstance().token.await()
                            Log.d(TAG, "[creds] FCM notification token refreshed after restore: $token")
                        } else {
                            Log.d(TAG, "[creds] Could not refresh FCM token: FirebaseApp is not initialized")
                        }
                    } catch (e: Exception) {
                        Log.d(TAG, "[creds] Could not refresh FCM token during restore", e)
                    }
                } else {
                    Log.d(TAG, "[creds] No restore credential retrieved during background restore")
                }
            } catch (e: Exception) {
                Log.d(TAG, "[creds] Error during background restore credential check", e)
            }
        }
    }

    override fun onBackup(
        oldState: ParcelFileDescriptor?,
        data: BackupDataOutput?,
        newState: ParcelFileDescriptor?
    ) {
        // Auto Backup / fullBackupOnly handled by system
    }

    override fun onRestore(
        data: BackupDataInput?,
        appVersionCode: Int,
        newState: ParcelFileDescriptor?
    ) {
        // Auto Backup / fullBackupOnly handled by system
    }

    companion object {
        private const val TAG = "BackupAgent"
    }
}
