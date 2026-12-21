package app.gurmangid

import android.app.Application
import app.gurmangid.data.Repository

class GurmanApp : Application() {
    val repository by lazy { Repository(this) }
}
