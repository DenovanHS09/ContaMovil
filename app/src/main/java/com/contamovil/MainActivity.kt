package com.contamovil

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.contamovil.feature.contabilidad.ui.ContabilidadScreen
import com.contamovil.feature.contabilidad.ui.theme.ContaMovilTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ContaMovilTheme {
                ContabilidadScreen()
            }
        }
    }
}
