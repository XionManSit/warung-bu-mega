package id.warungbmega
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  setContent { MaterialTheme(colorScheme=lightColorScheme(primary=Color(0xFF214C39))) {
   Surface(modifier=Modifier.fillMaxSize()) { Column(Modifier.padding(24.dp)) {
    Text("Warung Bu Mega", style=MaterialTheme.typography.headlineMedium)
    Text("Kare Sapi & Kambing")
    Text("F01 • Fondasi aplikasi. Kasir belum tersedia.")
   } }
  } }
 }
}
