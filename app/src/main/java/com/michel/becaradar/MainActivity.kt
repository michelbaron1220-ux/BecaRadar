gpackage com.michel.becaradar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.michel.becaradar.ui.theme.BecaRadarTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BecaRadarTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AppTitle(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun AppTitle(modifier: Modifier = Modifier) {
    Text(
        text = "BecaRadar",
        style = MaterialTheme.typography.displayLarge,
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun AppTitlePreview() {
    BecaRadarTheme {
        AppTitle()
    }
}
