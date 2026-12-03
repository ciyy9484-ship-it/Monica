package takagi.ru.monica.ui.passvaultstyle

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val PV_INDEX_LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ#"

/**
 * A-Z 字母索引条：点按跳转，按住拖动连续定位。PassVault（账号本子）样式。
 */
@Composable
internal fun PvAlphabetIndex(
    indexMap: Map<Char, Int>,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    var activeIndex by remember { mutableIntStateOf(-1) }
    var boxHeightPx by remember { mutableFloatStateOf(0f) }

    fun letterAt(y: Float): Int {
        if (boxHeightPx <= 0f) return -1
        return ((y / boxHeightPx) * PV_INDEX_LETTERS.length).toInt()
            .coerceIn(0, PV_INDEX_LETTERS.length - 1)
    }

    fun jump(i: Int) {
        if (i < 0) return
        indexMap[PV_INDEX_LETTERS[i]]?.let(onSelect)
    }

    Box(
        modifier
            .fillMaxHeight()
            .width(22.dp)
            .padding(end = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.75f))
                .pointerInput(indexMap) {
                    detectTapGestures(
                        onPress = { offset ->
                            boxHeightPx = size.height.toFloat()
                            val idx = letterAt(offset.y)
                            activeIndex = idx
                            jump(idx)
                            try { awaitRelease() } finally { activeIndex = -1 }
                        }
                    )
                }
                .pointerInput(indexMap) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            boxHeightPx = size.height.toFloat()
                            val idx = letterAt(offset.y)
                            activeIndex = idx
                            jump(idx)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val idx = letterAt(change.position.y)
                            if (idx != activeIndex) {
                                activeIndex = idx
                                jump(idx)
                            }
                        },
                        onDragEnd = { activeIndex = -1 },
                        onDragCancel = { activeIndex = -1 },
                    )
                }
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PV_INDEX_LETTERS.forEachIndexed { i, letter ->
                val available = indexMap.containsKey(letter)
                Text(
                    text = letter.toString(),
                    fontSize = 8.5.sp,
                    lineHeight = 9.sp,
                    fontWeight = if (i == activeIndex) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        i == activeIndex -> MaterialTheme.colorScheme.primary
                        !available -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(vertical = 0.2.dp),
                )
            }
        }
    }
}
