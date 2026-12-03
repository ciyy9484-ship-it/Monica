package takagi.ru.monica.ui.passvaultstyle

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import takagi.ru.monica.data.Category
import takagi.ru.monica.data.LocalKeePassDatabase
import takagi.ru.monica.data.PasswordEntry
import takagi.ru.monica.data.primaryLinkedAppPackageName
import takagi.ru.monica.keepass.KeePassPasswordNativeScope
import takagi.ru.monica.util.TotpDataResolver
import takagi.ru.monica.util.TotpGenerator
import takagi.ru.monica.viewmodel.CategoryFilter
import takagi.ru.monica.viewmodel.PasswordViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * PassVault 风格主页（账号本子式布局）—— Monica 密码页的唯一样式。
 *
 * 数据管线与原生密码页完全同源：
 * - 选中 KeePass 数据库分类时走 native 实时读取（holdNativeKeePassRead +
 *   rememberKeePassListRead + filterNativeListRows），与原生 KeePass 视图一致；
 * - 其余分类走 viewModel.passwordEntries（Room 投影，含 KeePass/Bitwarden/MDBX
 *   投影条目）；
 * - 分类切换直接调用 passwordViewModel.setCategoryFilter，映射真实的
 *   CategoryFilter（All/Starred/Uncategorized/Custom/KeePassDatabase）。
 * 「动态密码」是本地视图：对当前数据流过滤 authenticatorKey 非空的条目。
 */

/** 分类条目：filter 为 null 表示「动态密码」本地视图。 */
internal data class PvCategory(
    val label: String,
    val filter: CategoryFilter?,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PassVaultStyleHome(
    passwordViewModel: PasswordViewModel,
    localKeePassViewModel: takagi.ru.monica.viewmodel.LocalKeePassViewModel,
    keepassDatabases: List<LocalKeePassDatabase>,
    categories: List<Category>,
    onOpenPasswordDetail: (Long) -> Unit,
    onAddPassword: () -> Unit,
    iconCardsEnabled: Boolean = true,
    unmatchedIconHandlingStrategy: takagi.ru.monica.data.UnmatchedIconHandlingStrategy =
        takagi.ru.monica.data.UnmatchedIconHandlingStrategy.DEFAULT_ICON,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    var selectedLabel by rememberSaveable { mutableStateOf(PV_CAT_ALL_LABEL) }
    var twoFactorMode by rememberSaveable { mutableStateOf(false) }
    var localSearch by rememberSaveable { mutableStateOf("") }

    val currentFilter by passwordViewModel.categoryFilter.collectAsState()
    val categoriesReady by passwordViewModel.categoriesReady.collectAsState()

    val categoryItems = remember(categories, keepassDatabases) {
        buildList {
            add(PvCategory("动态密码", filter = null))
            add(PvCategory("全部账号", filter = CategoryFilter.All))
            add(PvCategory("我的收藏", filter = CategoryFilter.Starred))
            add(PvCategory("未分类", filter = CategoryFilter.Uncategorized))
            categories.forEach { add(PvCategory(it.name, filter = CategoryFilter.Custom(it.id))) }
            keepassDatabases.forEach {
                add(PvCategory(it.name.ifBlank { "KDBX" }, filter = CategoryFilter.KeePassDatabase(it.id)))
            }
        }
    }

    fun selectCategory(item: PvCategory) {
        selectedLabel = item.label
        twoFactorMode = item.filter == null
        item.filter?.let(passwordViewModel::setCategoryFilter)
    }

    // VM filter 若已被恢复成某个分类（restoreLastCategoryFilter），回写选中标签。
    LaunchedEffect(categoriesReady) {
        if (!categoriesReady) return@LaunchedEffect
        val restored = currentFilter
        val matched = when (restored) {
            is CategoryFilter.All -> "全部账号"
            is CategoryFilter.Starred -> "我的收藏"
            is CategoryFilter.Uncategorized -> "未分类"
            is CategoryFilter.Custom -> categories.firstOrNull { it.id == restored.categoryId }?.name
            is CategoryFilter.KeePassDatabase ->
                keepassDatabases.firstOrNull { it.id == restored.databaseId }
                    ?.name?.ifBlank { "KDBX" }
            else -> null
        }
        if (matched != null) {
            selectedLabel = matched
            twoFactorMode = false
        }
    }

    // ── 数据管线（与原生密码页同源） ──
    val nativeScope = KeePassPasswordNativeScope.from(currentFilter)
    if (nativeScope != null) {
        DisposableEffect(nativeScope.databaseId) {
            val nativeRead = passwordViewModel.holdNativeKeePassRead(nativeScope.databaseId, refresh = false)
            val lockVersion = localKeePassViewModel.nativeLockVersions.value[nativeScope.databaseId] ?: 0L
            onDispose {
                nativeRead.close()
                if ((localKeePassViewModel.nativeLockVersions.value[nativeScope.databaseId] ?: 0L) == lockVersion) {
                    passwordViewModel.refreshKeePassOverviewAfterNativeRead(nativeScope.databaseId)
                }
            }
        }
    }
    val nativeListRead = takagi.ru.monica.ui.password.rememberKeePassListRead(
        nativeScope?.databaseId, passwordViewModel, localKeePassViewModel
    )
    val nativeRows = key(nativeListRead.snapshot, nativeScope, localSearch) {
        produceState<List<PasswordEntry>?>(null) {
            val snapshot = nativeListRead.snapshot
            if (snapshot != null && nativeScope != null) value = withContext(kotlinx.coroutines.Dispatchers.Default) {
                passwordViewModel.filterNativeListRows(snapshot.rows, nativeScope, localSearch)
            }
        }.value
    }
    val sharedPasswordEntries by passwordViewModel.passwordEntries.collectAsState()
    val baseEntries = if (nativeScope != null) nativeRows.orEmpty() else sharedPasswordEntries

    val search = localSearch.trim()
    val filtered = remember(baseEntries, twoFactorMode, search, selectedLabel) {
        var result = baseEntries
        if (twoFactorMode) result = result.filter { it.authenticatorKey.isNotBlank() }
        if (search.isNotBlank()) {
            val q = search.lowercase()
            result = result.filter { entry ->
                listOf(entry.title, entry.username, entry.email, entry.website)
                    .joinToString(" ").lowercase().contains(q)
            }
        }
        val collator = java.text.Collator.getInstance(java.util.Locale.CHINA)
        result.sortedWith(
            compareByDescending<PasswordEntry> { it.isFavorite }.thenBy(collator) { it.title }
        )
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val indexMap = remember(filtered) { buildPvIndexMap(filtered) }
    var showGeneratorSheet by remember { mutableStateOf(false) }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize()) {
            PvTopRow(onAdd = onAddPassword)

            Row(Modifier.weight(1f)) {
                PvCategoryRail(
                    categories = categoryItems,
                    selectedLabel = selectedLabel,
                    onSelect = ::selectCategory,
                    modifier = Modifier.width(96.dp),
                )

                Column(Modifier.weight(1f).fillMaxHeight()) {
                    if (twoFactorMode) {
                        PvTotpProgressBar()
                    }
                    PvGeneratorEntry(onOpen = { showGeneratorSheet = true })
                    PvSearchField(
                        value = localSearch,
                        onValueChange = { localSearch = it },
                        modifier = Modifier.padding(end = 22.dp, top = 2.dp, bottom = 4.dp),
                    )
                    Box(Modifier.weight(1f)) {
                        if (filtered.isEmpty()) {
                            PvEmptyView(catLabel = selectedLabel)
                        } else {
                            PvAccountList(
                                entries = filtered,
                                listState = listState,
                                twoFactorMode = twoFactorMode,
                                iconCardsEnabled = iconCardsEnabled,
                                unmatchedIconHandlingStrategy = unmatchedIconHandlingStrategy,
                                onClick = { entry ->
                                    if (twoFactorMode) {
                                        copyPvTotpCode(context, entry)
                                    } else {
                                        onOpenPasswordDetail(entry.id)
                                    }
                                },
                                onLongClick = { entry ->
                                    if (twoFactorMode) onOpenPasswordDetail(entry.id)
                                },
                                onToggleFavorite = { id, favorite ->
                                    passwordViewModel.toggleFavorite(id, favorite)
                                },
                            )
                            PvAlphabetIndex(
                                indexMap = indexMap,
                                modifier = Modifier.align(Alignment.CenterEnd),
                                onSelect = { index -> scope.launch { listState.scrollToItem(index) } },
                            )
                        }
                    }
                }
            }
        }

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

private const val PV_CAT_ALL_LABEL = "全部账号"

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
        IconButton(onClick = { /* 同步由 Monica 同步页/下拉触发 */ }) {
            Icon(Icons.Default.Refresh, contentDescription = "刷新", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PvCategoryRail(
    categories: List<PvCategory>,
    selectedLabel: String,
    onSelect: (PvCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(start = 10.dp, top = 4.dp).fillMaxHeight()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            categories.forEach { cat ->
                val isSelected = cat.label == selectedLabel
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
                        .clickable { onSelect(cat) }
                        .padding(vertical = 10.dp),
                )
            }
        }
        IconButton(onClick = { /* 设置由 Monica 底栏承担 */ }) {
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
    val fraction = remember {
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
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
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
    twoFactorMode: Boolean,
    iconCardsEnabled: Boolean,
    unmatchedIconHandlingStrategy: takagi.ru.monica.data.UnmatchedIconHandlingStrategy,
    onClick: (PasswordEntry) -> Unit,
    onLongClick: (PasswordEntry) -> Unit,
    onToggleFavorite: (Long, Boolean) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 4.dp, end = 28.dp, top = 2.dp, bottom = 96.dp),
    ) {
        itemsIndexed(entries, key = { _, item -> item.id }) { _, entry ->
            PvAccountRow(
                entry = entry,
                twoFactorMode = twoFactorMode,
                iconCardsEnabled = iconCardsEnabled,
                unmatchedIconHandlingStrategy = unmatchedIconHandlingStrategy,
                onClick = { onClick(entry) },
                onLongClick = { onLongClick(entry) },
                onToggleFavorite = onToggleFavorite,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PvAccountRow(
    entry: PasswordEntry,
    twoFactorMode: Boolean,
    iconCardsEnabled: Boolean,
    unmatchedIconHandlingStrategy: takagi.ru.monica.data.UnmatchedIconHandlingStrategy,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: (Long, Boolean) -> Unit,
) {
    var totpCode by remember(entry.id, entry.authenticatorKey) { mutableStateOf<String?>(null) }
    LaunchedEffect(entry.id, entry.authenticatorKey) {
        val secret = entry.authenticatorKey
        if (secret.isBlank()) {
            totpCode = null
            return@LaunchedEffect
        }
        suspend fun compute(): String? = runCatching {
            TotpDataResolver.parseStoredItemData(secret, entry.title, entry.username)
                ?.let { TotpGenerator.generateOtp(it) }
        }.getOrNull()
        totpCode = compute()
        while (true) {
            kotlinx.coroutines.delay(15_000)
            totpCode = compute()
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 9.dp, horizontal = 8.dp),
    ) {
        PvEntryIcon(
            entry = entry,
            iconCardsEnabled = iconCardsEnabled,
            unmatchedIconHandlingStrategy = unmatchedIconHandlingStrategy,
        )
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
        val favorite = entry.isFavorite
        Text(
            if (favorite) "★" else "☆",
            fontSize = 16.sp,
            color = if (favorite) Color(0xFFF5A623) else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(start = 6.dp)
                .clickable {
                    if (!twoFactorMode) onToggleFavorite(entry.id, !favorite)
                },
        )
    }
}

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

/**
 * 账号本子行首图标：与原生密码卡片相同的解析链（KeePass 自定义图标 / simple-icons /
 * 上传图标 / emoji / 应用图标 / favicon 自动匹配），解析不出时回退到 PassVault 式
 * 蓝色首字母色块。
 */
@Composable
private fun PvEntryIcon(
    entry: PasswordEntry,
    iconCardsEnabled: Boolean,
    unmatchedIconHandlingStrategy: takagi.ru.monica.data.UnmatchedIconHandlingStrategy,
) {
    if (!iconCardsEnabled) {
        PvSiteBadge(entry = entry)
        return
    }
    val keePassIcon = takagi.ru.monica.ui.icons.rememberKeePassCustomIcon(
        entry.keepassDatabaseId, entry.keepassEntryUuid,
        enabled = entry.customIconType == takagi.ru.monica.ui.icons.PASSWORD_ICON_TYPE_NONE
    )
    val simpleIcon = if (entry.customIconType == takagi.ru.monica.ui.icons.PASSWORD_ICON_TYPE_SIMPLE) {
        takagi.ru.monica.ui.icons.rememberSimpleIconBitmap(
            slug = entry.customIconValue,
            tintColor = MaterialTheme.colorScheme.primary,
            enabled = true
        )
    } else null
    val uploadedIcon = if (entry.customIconType == takagi.ru.monica.ui.icons.PASSWORD_ICON_TYPE_UPLOADED) {
        takagi.ru.monica.ui.icons.rememberUploadedPasswordIcon(entry.customIconValue)
    } else null
    val emojiIcon = entry.customIconValue.takeIf { entry.customIconType == takagi.ru.monica.ui.icons.PASSWORD_ICON_TYPE_EMOJI }
    val hasResolvedCustomIcon = simpleIcon != null || uploadedIcon != null || emojiIcon != null || keePassIcon != null
    val primaryAppPackageName = if (hasResolvedCustomIcon) "" else entry.primaryLinkedAppPackageName()
    val appIcon = if (
        !hasResolvedCustomIcon &&
        primaryAppPackageName.isNotBlank() &&
        !takagi.ru.monica.autofill_ng.ui.isWebAddress(entry.website)
    ) {
        takagi.ru.monica.autofill_ng.ui.rememberAppIcon(primaryAppPackageName)
    } else null
    val autoMatchedSimpleIcon = takagi.ru.monica.ui.icons.rememberAutoMatchedSimpleIcon(
        website = entry.website,
        title = entry.title,
        appPackageName = primaryAppPackageName,
        tintColor = MaterialTheme.colorScheme.primary,
        enabled = !hasResolvedCustomIcon &&
            entry.customIconType == takagi.ru.monica.ui.icons.PASSWORD_ICON_TYPE_NONE
    )
    val favicon = if (!hasResolvedCustomIcon && entry.website.isNotBlank()) {
        takagi.ru.monica.autofill_ng.ui.rememberFavicon(
            url = entry.website,
            enabled = autoMatchedSimpleIcon.resolved && autoMatchedSimpleIcon.slug == null
        )
    } else null

    if (emojiIcon != null) {
        takagi.ru.monica.ui.icons.EmojiIconText(emoji = emojiIcon, size = 40.dp)
    } else if (simpleIcon != null) {
        Image(
            bitmap = simpleIcon,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(40.dp).padding(2.dp)
        )
    } else if (uploadedIcon != null) {
        Image(
            bitmap = uploadedIcon,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(40.dp).padding(2.dp)
        )
    } else if (keePassIcon != null) {
        takagi.ru.monica.ui.icons.KeePassCustomIconImage(keePassIcon, Modifier.size(40.dp).padding(2.dp))
    } else if (autoMatchedSimpleIcon.bitmap != null) {
        Image(
            bitmap = autoMatchedSimpleIcon.bitmap,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(40.dp).padding(2.dp)
        )
    } else if (favicon != null) {
        Image(
            bitmap = favicon,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(40.dp).padding(2.dp)
        )
    } else if (appIcon != null) {
        Image(
            bitmap = appIcon,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(40.dp).padding(2.dp)
        )
    } else if (takagi.ru.monica.ui.icons.shouldShowFallbackSlot(unmatchedIconHandlingStrategy)) {
        takagi.ru.monica.ui.icons.UnmatchedIconFallback(
            strategy = unmatchedIconHandlingStrategy,
            primaryText = entry.website,
            secondaryText = entry.title,
            defaultIcon = Icons.Default.Key,
            iconSize = 40.dp
        )
    } else {
        PvSiteBadge(entry = entry)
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
        TotpDataResolver.parseStoredItemData(entry.authenticatorKey, entry.title, entry.username)
            ?.let { TotpGenerator.generateOtp(it) }
    }.getOrNull() ?: return
    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("TOTP", code))
    android.widget.Toast.makeText(context, "已复制 $code", android.widget.Toast.LENGTH_SHORT).show()
}
