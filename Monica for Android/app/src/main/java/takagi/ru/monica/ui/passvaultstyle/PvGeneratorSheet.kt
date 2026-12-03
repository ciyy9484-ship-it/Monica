package takagi.ru.monica.ui.passvaultstyle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import takagi.ru.monica.util.PasswordGenerator

/**
 * PassVault 风格随机密码生成器底部弹层：
 * 大号蓝色生成结果 + 长度滑条 + 字符集开关 + 复制/刷新。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PvGeneratorSheet(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    var length by rememberSaveable { mutableIntStateOf(16) }
    var uppercase by rememberSaveable { mutableStateOf(true) }
    var lowercase by rememberSaveable { mutableStateOf(true) }
    var numbers by rememberSaveable { mutableStateOf(true) }
    var symbols by rememberSaveable { mutableStateOf(false) }
    var excludeSimilar by rememberSaveable { mutableStateOf(false) }
    var seed by remember { mutableIntStateOf(0) }

    val password = remember(seed, length, uppercase, lowercase, numbers, symbols, excludeSimilar) {
        PasswordGenerator.generatePassword(
            length = length,
            includeUppercase = uppercase,
            includeLowercase = lowercase,
            includeNumbers = numbers,
            includeSymbols = symbols,
            excludeSimilar = excludeSimilar,
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Spacer(Modifier.weight(1f))
                Text(
                    "随机密码生成器",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { seed++ }) {
                    Text("刷新", color = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                password,
                fontSize = 22.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            )
            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "长度：$length",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Slider(
                    value = length.toFloat(),
                    onValueChange = { length = it.toInt().coerceIn(6, 64) },
                    valueRange = 6f..64f,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp),
                )
            }

            PvSwitchRow("大写字母（A-Z）", uppercase) { uppercase = it }
            PvSwitchRow("小写字母（a-z）", lowercase) { lowercase = it }
            PvSwitchRow("常用数字（2-9）", numbers) { numbers = it }
            PvSwitchRow("特殊符号（!\$%^&*()[]@#_!）", symbols) { symbols = it }
            PvSwitchRow("易混字符（10ioIlLO）", excludeSimilar) { excludeSimilar = it }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                        as android.content.ClipboardManager
                    clipboard.setPrimaryClip(
                        android.content.ClipData.newPlainText("password", password)
                    )
                    android.widget.Toast.makeText(context, "已复制", android.widget.Toast.LENGTH_SHORT).show()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Text("复制", fontSize = 15.sp, color = Color.White)
            }
        }
    }
}

@Composable
private fun PvSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
    ) {
        Text(
            label,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
