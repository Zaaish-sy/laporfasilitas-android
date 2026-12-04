package com.saidtudio.laporfasilitas

import android.app.Application
import android.content.Context
import android.content.pm.ApplicationInfo
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LaporFasilitasApp : Application(), SingletonImageLoader.Factory {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        val isDebug = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        container = AppContainer(this, isDebug)
        appScope.launch {
            container.authRepository.isLoggedIn.collect { loggedIn ->
                if (!loggedIn) clearImageCaches()
            }
        }
    }

    /**
     * Photos of reports that are not published yet are private to their author. Coil must fetch them
     * through the app's own HTTP client, which adds the token; its default client would not.
     */
    override fun newImageLoader(context: Context): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = container.okHttpClient)) }
            .build()

    /**
     * Whenever nobody is signed in, the cached photos go too, so a private photo does not stay on a
     * shared phone. This covers signing out and the server revoking the token.
     */
    private fun clearImageCaches() {
        val imageLoader = SingletonImageLoader.get(this)
        imageLoader.memoryCache?.clear()
        imageLoader.diskCache?.clear()
    }
}
