package app.gurmangid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.gurmangid.ui.GurmanRoot
import app.gurmangid.ui.theme.GurmanTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as GurmanApp
        setContent {
            GurmanTheme {
                // База рецептов большая (десятки мегабайт JSON): грузим её в фоне, пока показываем заставку.
                var ready by remember { mutableStateOf(app.isRepositoryReady) }
                LaunchedEffect(Unit) {
                    if (!ready) { withContext(Dispatchers.Default) { app.repository.builtInRecipes }; ready = true }
                }
                if (ready) GurmanRoot() else Splash()
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun Splash() = Surface(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("ГурманГид", style = MaterialTheme.typography.headlineMedium)
        CircularProgressIndicator(Modifier)
        Text("Открываю книгу рецептов…", style = MaterialTheme.typography.bodyMedium)
    }
}
