package lv.kind.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import lv.kind.app.data.repository.KiNDRepository
import lv.kind.app.data.repository.SharedPrefsStatePersistence
import lv.kind.app.ui.KiNDApp
import lv.kind.app.ui.theme.KiNDTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = KiNDRepository(
            persistence = SharedPrefsStatePersistence(applicationContext)
        )
        setContent {
            KiNDTheme {
                KiNDApp(repository = repository)
            }
        }
    }
}
