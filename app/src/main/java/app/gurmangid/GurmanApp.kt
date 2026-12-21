package app.gurmangid

import android.app.Application
import app.gurmangid.data.Repository

class GurmanApp : Application() {
    private val repoDelegate = lazy { Repository(this) }
    val repository by repoDelegate
    val isRepositoryReady: Boolean get() = repoDelegate.isInitialized()
}
