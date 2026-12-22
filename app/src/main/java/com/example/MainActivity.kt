package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.data.ai.configureAppCheck
import com.example.ui.HisabBondhuApp
import com.example.ui.theme.HisabBondhuTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            HisabBondhuTheme {
                HisabBondhuApp()
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HisabBondhuAppPreview() {
    HisabBondhuTheme {
        HisabBondhuApp()
    }
}
