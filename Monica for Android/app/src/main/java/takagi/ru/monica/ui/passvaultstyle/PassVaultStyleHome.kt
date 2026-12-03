package takagi.ru.monica.ui.passvaultstyle

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import takagi.ru.monica.data.Category
import takagi.ru.monica.data.PasswordEntry
import takagi.ru.monica.data.SecureItem
import takagi.ru.monica.util.TotpDataResolver
import takagi.ru.monica.util.TotpGenerator
import takagi.ru.monica.viewmodel.CategoryFilter
import takagi.ru.monica.viewmodel.PasswordViewModel
import kotlinx.coroutines.launch

/**
 * PassVault 风格主界面（账号本子式布局）：
 * 左侧分类栏 + 大标题行 + 扁平账号列表 + A-Z 索引条 + 底部弹层详情。
 * 只读映射 Monica 的数据源；编辑/详情仍跳转 Monica 原生页面。
 */

internal const val PV_CAT_2FA = "2fa"
internal const val PV_CAT_ALL = "all"
internal const val PV_CAT_FAV = "fav"
internal const val PV_CAT_UNCATEGORIZED = "uncategorized"

/** 侧栏分类条目：id + 显示名 */
internal data class PvCategory(val id: String, val label: String)

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PassVaultStyleHome(
    passwordViewModel: PasswordViewModel,
    categories: List<Category>,
    onOpenPasswordDetail: (Long) -> Unit,
    onAddPassword: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGenerator: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val allPasswords by passwordViewModel.allPasswordsForUi.collectAsState()
    val searchQuery by passwordViewModel.searchQuery.collectAsState()

    var selectedCat by rememberSaveable { mutableStateOf(PV_CAT_ALL) }
    var localSearch by rememberSaveable { mutableStateOf("") }
    var showGeneratorSheet by remember { mutableStateOf(false) }

    val effectiveSearch = localSearch.ifBlank { searchQuery }

    // 动态密码视图：取自密码条目上绑定的 TOTP 密钥
    val totpEntries = remember(allPasswords) {
        allPasswords.filter { it.authenticatorKey.isNotBlank() }
    }

    val categoryItems = remember(categories, totpEntries.size) {
        buildList {
            add(PvCategory(PV_CAT_2FA, "动态密码"))
            add(PvCategory(PV_CAT_ALL, "全部账号"))
            add(PvCategory(PV_CAT_FAV, "我的收藏"))
            add(PvCategory(PV_CAT_UNCATEGORIZED, "未分类"))
            categories.forEach { add(PvCategory("cat:${it.id}", it.name)) }
        }
    }

    val filtered = remember(allPasswords, totpEntries, selectedCat, effectiveSearch) {
        val base = when {
            selectedCat == PV_CAT_2FA -> totpEntries
            selectedCat == PV_CAT_FAV -> allPasswords.filter { it.isFavorite }
            selectedCat == PV_CAT_UNCATEGORIZED -> allPasswords.filter { it.categoryId == null }
            selectedCat.startsWith("cat:") -> {
                val catId = selectedCat.removePrefix("cat:").toLongOrNull()
                allPasswords.filter { it.categoryId == catId }
            }
            else -> allPasswords
        }
        val q = effectiveSearch.trim().lowercase()
        if (q.isBlank()) base else base.filter { entry ->
            listOf(entry.title, entry.username, entry.email, entry.website)
                .joinToString(" ").lowercase().contains(q)
        }
    }

    val sorted = remember(filtered) {
        // favorites 置顶，其余按中文拼音（Collator）+ 字母排序，和 PassVault 的账号本子一致
        val collator = java.text.Collator.getInstance(java.util.Locale.CHINA)
        filtered.sortedWith(
            compareByDescending<PasswordEntry> { it.isFavorite }
                .thenBy(collator) { it.title }
        )
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val indexMap = remember(sorted) { buildPvIndexMap(sorted) }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize()) {
            // ── 顶行：大标题 + 新增 + 刷新 ──
            PvTopRow(onAdd = onAddPassword)

            Row(Modifier.weight(1f)) {
                // ── 左侧分类栏 ──
                PvCategoryRail(
                    categories = categoryItems,
                    selected = selectedCat,
                    onSelect = { selectedCat = it },
                    modifier = Modifier.width(96.dp),
                )

                // ── 右侧内容 ──
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    if (selectedCat == PV_CAT_2FA) {
                        PvTotpProgressBar()
                    }
                    PvGeneratorEntry(onOpen = { showGeneratorSheet = true })
                    PvSearchField(
                        value = effectiveSearch,
                        onValueChange = { localSearch = it },
                        modifier = Modifier.padding(end = 22.dp, top = 2.dp, bottom = 4.dp),
                    )
                    Box(Modifier.weight(1f)) {
                        if (sorted.isEmpty()) {
                            PvEmptyView(catLabel = categoryItems.firstOrNull { it.id == selectedCat }?.label ?: "")
                        } else {
                            PvAccountList(
                                entries = sorted,
                                listState = listState,
                                onClick = { entry ->
                                    if (selectedCat == PV_CAT_2FA) {
                                        // 动态密码视图：点击复制验证码
                                        copyPvTotpCode(context, entry)
                                    } else {
                                        onOpenPasswordDetail(entry.id)
                                    }
                                },
                                onLongClick = { entry ->
                                    if (selectedCat == PV_CAT_2FA) {
                                        onOpenPasswordDetail(entry.id)
                                    }
                                },
                            )
                            PvAlphabetIndex(
                                indexMap = indexMap,
                                modifier = Modifier.align(Alignment.CenterEnd),
                                onSelect = { index ->
                                    scope.launch { listState.scrollToItem(index) }
                                },
                            )
                        }
                    }
                }
            }
        }

        // 右下角 FAB
        FloatingActionButton(
            onClick = onAddPassword,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 24.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(Icons.Default.Add, contentDescription = "新增")
        }
    }

    if (showGeneratorSheet) {
        PvGeneratorSheet(onDismiss = { showGeneratorSheet = false })
    }
}

@Composable
private fun PvTopRow(onAdd: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "PassVault",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onAdd) {
            Icon(Icons.Default.Add, contentDescription = "新增", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = { /* 同步由 Monica 下拉或同步页触发 */ }) {
            Icon(Icons.Default.Refresh, contentDescription = "刷新", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PvCategoryRail(
    categories: List<PvCategory>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(start = 10.dp, top = 4.dp).fillMaxHeight()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            categories.forEach { cat ->
                val isSelected = cat.id == selected
                Text(
                    text = cat.label,
                    fontSize = if (isSelected) 15.sp else 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(cat.id) }
                        .padding(vertical = 10.dp),
                )
            }
        }
        IconButton(onClick = { /* 设置入口由 Monica 底栏承担 */ }) {
            Icon(
                Icons.Default.Settings,
                contentDescription = "设置",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PvGeneratorEntry(onOpen: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text("🎲", fontSize = 15.sp)
        Text(
            "密码生成器",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp),
        )
        Text("›", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PvSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = { Text("🔍 搜索") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = Color.Transparent,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ),
    )
}

@Composable
private fun PvTotpProgressBar() {
    // 每 30 秒一圈的进度指示（视觉件，与验证器页共用节拍可后续接入）
    val frac = remember {
        val epoch = System.currentTimeMillis() / 1000
        (epoch % 30) / 30f
    }
    Box(
        Modifier
            .fillMaxWidth()
            .padding(end = 22.dp, bottom = 4.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f)),
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(frac.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PvAccountList(
    entries: List<PasswordEntry>,
    listState: LazyListState,
    onClick: (PasswordEntry) -> Unit,
    onLongClick: (PasswordEntry) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 4.dp, end = 28.dp, top = 2.dp, bottom = 96.dp),
    ) {
        itemsIndexed(entries, key = { _, item -> item.id }) { _, entry ->
            PvAccountRow(
                entry = entry,
                onClick = { onClick(entry) },
                onLongClick = { onLongClick(entry) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PvAccountRow(
    entry: PasswordEntry,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    var totpCode by remember(entry.id, entry.authenticatorKey) { mutableStateOf<String?>(null) }
    LaunchedEffect(entry.id, entry.authenticatorKey) {
        val secret = entry.authenticatorKey
        if (secret.isBlank()) {
            totpCode = null
            return@LaunchedEffect
        }
        totpCode = runCatching {
            val parsed = TotpDataResolver.parseStoredItemData(secret, entry.title, entry.username)
            parsed?.let { TotpGenerator.generateOtp(it) }
        }.getOrNull()
        // 每 15s 刷新一次（30s 窗口的一半，保证码不过期太久）
        while (true) {
            kotlinx.coroutines.delay(15_000)
            totpCode = runCatching {
                val parsed = TotpDataResolver.parseStoredItemData(secret, entry.title, entry.username)
                parsed?.let { TotpGenerator.generateOtp(it) }
            }.getOrNull()
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 9.dp, horizontal = 8.dp),
    ) {
        PvSiteBadge(entry = entry)
        Column(
            Modifier
                .weight(1f)
                .padding(start = 12.dp),
        ) {
            Text(
                entry.title.ifBlank { "未命名" },
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val sub = entry.username.ifBlank { entry.email }
            if (sub.isNotBlank()) {
                Text(
                    sub,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
            if (entry.authenticatorKey.isNotBlank()) {
                Text(
                    totpCode?.chunked(1)?.joinToString(" ") ?: "······",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp,
                    color = Color(0xFF2E7D32),
                    maxLines = 1,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
        }
        Text(
            if (entry.isFavorite) "★" else "☆",
            fontSize = 15.sp,
            color = if (entry.isFavorite) Color(0xFFF5A623) else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

/** PassVault 风格的站点徽标：蓝色圆角方块 + 首字母（PassVault 无网时就是这类色块） */
@Composable
private fun PvSiteBadge(entry: PasswordEntry) {
    val letter = entry.title.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF3482FF)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            letter,
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun PvEmptyView(catLabel: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            "「$catLabel」还没有条目",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
        )
    }
}

internal fun buildPvIndexMap(entries: List<PasswordEntry>): Map<Char, Int> {
    val map = mutableMapOf<Char, Int>()
    entries.forEachIndexed { i, entry ->
        val c = entry.title.trim().firstOrNull()?.uppercaseChar() ?: '#'
        val key = if (c in 'A'..'Z') c else '#'
        if (!map.containsKey(key)) map[key] = i
    }
    return map
}

private fun copyPvTotpCode(context: android.content.Context, entry: PasswordEntry) {
    val code = runCatching {
        val parsed = TotpDataResolver.parseStoredItemData(entry.authenticatorKey, entry.title, entry.username)
        parsed?.let { TotpGenerator.generateOtp(it) }
    }.getOrNull() ?: return
    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("TOTP", code))
    android.widget.Toast.makeText(context, "已复制 $code", android.widget.Toast.LENGTH_SHORT).show()
}
