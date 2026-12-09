/*
 * Copyright (c) 2025 Kenneth H. Cox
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

package net.kenstir.ui.util

import android.content.Context
import android.widget.ImageView
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.imageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.Disposable
import coil3.request.ImageRequest
import coil3.request.target
import net.kenstir.logging.Log
import okhttp3.OkHttpClient

object CoilImageLoader {
    fun initImageLoader(context: Context, okHttpClient: OkHttpClient) {
        val imageLoader = ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(
                    callFactory = {
                        okHttpClient
                    }
                ))
            }
            .build()
        SingletonImageLoader.setSafe { imageLoader }
    }
}

/**
 * Loads an image from a URL into an ImageView, with a callback for success.
 *
 * This is a slight variation of the standard Coil extension fun load().
 */
inline fun ImageView.loadFromUrl(url: String?, crossinline onSuccess: () -> Unit = {}): Disposable {
    val request = ImageRequest.Builder(context)
        .data(url)
        .target(this)
        .listener(
            onSuccess = { _, result ->
                // CW MARS sometimes returns a 1x1 PNG instead of a 404 for missing images; skip those
                Log.d("Image+", "$url: loaded: ${result.image.width} x ${result.image.height}")
                if (result.image.width > 1 && result.image.height > 1) {
                    onSuccess()
                }
            },
            onError = { _, result ->
                Log.d("Image+", "$url: failed: ${result.throwable.message}")
            }
        )
        .build()
    return context.imageLoader.enqueue(request)
}
