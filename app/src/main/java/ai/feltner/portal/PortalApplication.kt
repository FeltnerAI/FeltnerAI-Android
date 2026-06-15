package ai.feltner.portal

import android.app.Application

/** Application entry point that owns the singleton [AppContainer]. */
class PortalApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
