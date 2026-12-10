/*
 * Copyright (c) 2019 Kenneth H. Cox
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
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA 02111-1307 USA
 */

package net.kenstir.util

import kotlin.random.Random

/** returns custom message suitable for a user-facing message
 */
fun Exception.getCustomMessage(): String {
    when (this) {
        is android.accounts.OperationCanceledException -> return "Cancelled"
        is java.util.concurrent.CancellationException -> return "Cancelled"
        is java.util.concurrent.TimeoutException -> return "Timeout"
        is java.net.SocketTimeoutException -> return "Timeout"
        is java.io.InterruptedIOException -> return "Timeout"
        is java.net.ConnectException -> return "Connect timeout"
    }
    if (this is java.lang.IllegalStateException && cause is android.accounts.OperationCanceledException) {
        return "Cancelled"
    }
    this.message?.let { if (it.isNotEmpty()) return it }
    return "Unknown error"
}
val Exception.userMessage: String get() = getCustomMessage()

/** returns true if the exception caught during launch looks like the server is offline or unreachable
 */
fun Throwable?.isServerOfflineError(): Boolean {
    if (this == null) return false

    // see MiscExtensionsTest for a list of the cases that have been seen in the wild
    if (this is java.net.ConnectException) return true
    if (this is java.io.InterruptedIOException && this.message?.contains("timeout") == true) return true
    if (this is javax.net.ssl.SSLHandshakeException && this.message?.contains("connection closed") == true) return true

    val msg = this.message ?: ""
    return msg.contains("Connect timeout has expired")
}
val Throwable?.isServerOffline: Boolean get() = isServerOfflineError()

/** returns index of item in array that matches [element], or 0 if not found
 *
 * like indexOf but with a safe default
 */
fun <T> List<T>.indexOfOrZero(element: T): Int =
    indexOf(element).takeIf { it >= 0 } ?: 0
fun <T> Array<T>.indexOfOrZero(element: T?): Int =
    indexOf(element).takeIf { it >= 0 } ?: 0

/** returns index of first item in array that matches predicate, or 0 if not found
 *
 * like indexOfFirst but with a safe default
 */
fun <T> List<T>.indexOfFirstOrZero(predicate: (T) -> Boolean): Int =
    indexOfFirst(predicate).takeIf { it >= 0 } ?: 0

/** Injects a random failure for testing purposes
 */
fun injectRandomFailure(where: String, percentChance: Int) {
    val random = Random.nextInt(100)
    if (random < percentChance) {
        throw Exception("Random failure in $where")
    }
}
