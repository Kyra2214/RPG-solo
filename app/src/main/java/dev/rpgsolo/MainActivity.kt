package dev.rpgsolo

import android.content.ComponentCallbacks2
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import dev.rpgsolo.ui.AppModel
import dev.rpgsolo.ui.Diagnostics
import dev.rpgsolo.ui.RpgSoloApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Diagnostics.install(this)
        setContent { RpgSoloApp() }
    }

    /** 5.2.2/5.3.2: com a interface oculta ou memória baixa, o modelo local sai da memória (recarrega na próxima jogada). */
    @Suppress("OVERRIDE_DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            ViewModelProvider(this)[AppModel::class.java].trimLocalModel()
        }
    }
}
