package org.museswitcher.android.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.museswitcher.android.data.AccountRecord
import org.museswitcher.android.data.AccountRouting
import org.museswitcher.android.data.AccountsLayout
import org.museswitcher.android.ui.theme.AtelierDanger
import org.museswitcher.android.ui.theme.AtelierOnline
import org.museswitcher.android.ui.theme.AtelierPrimaryLight
import org.museswitcher.android.ui.theme.AtelierWarn

/**
 * Accounts start page, ServerBox-inspired (idea only): summary on top,
 * a layout button opening a bottom sheet (auto/cards/rows/grid), tap an
 * account to open it. Rows show name + status dot only.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AccountsHomeScreen(
    snackbarHostState: SnackbarHostState,
    accounts: List<AccountRecord>,
    activeAccountId: String?,
    layout: AccountsLayout,
    locale: UiLocale,
    onLayoutChange: (AccountsLayout) -> Unit,
    onSelectAccount: (AccountRecord) -> Unit,
    onAddAccount: () -> Unit,
    onEditAccount: (AccountRecord) -> Unit,
    onTogglePin: (AccountRecord) -> Unit,
    onDeleteAccount: (AccountRecord) -> Unit,
    onOpenSettings: () -> Unit,
    onQuickImportBackup: () -> Unit,
) {
    val sorted = accounts.sortedWith(
        compareByDescending<AccountRecord> { it.pinned }.thenBy { it.createdAtMs }
    )
    var showLayoutSheet by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.background, tonalElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(56.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = AppLang.tr(locale, "账号", "Accounts", "계정", "Аккаунты", fa = "حساب‌ها"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { showLayoutSheet = true }) {
                        Icon(
                            imageVector = layoutIcon(layout),
                            contentDescription = AppLang.tr(locale, "布局", "Layout", "레이아웃", "Вид", fa = "چیدمان"),
                        )
                    }
                    IconButton(onClick = onAddAccount) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = AppLang.tr(locale, "新增账号", "Add account", "계정 추가", "Добавить аккаунт", fa = "افزودن حساب"),
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = AppLang.tr(locale, "设置", "Settings", "설정", "Настройки", fa = "تنظیمات"),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp),
        ) {
            if (sorted.isEmpty()) {
                EmptyHome(locale, onAddAccount, onQuickImportBackup)
            } else {
                SummaryBar(sorted, locale)
                Spacer(Modifier.height(10.dp))
                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    val fontScale = LocalDensity.current.fontScale
                    // Summary + top bar already excluded: this box is the list area.
                    val resolved = layout.resolve(
                        count = sorted.size,
                        widthDp = maxWidth.value,
                        heightDp = maxHeight.value,
                        fontScale = fontScale,
                    )
                    when (resolved) {
                        AccountsLayout.CARDS, AccountsLayout.AUTO -> LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 14.dp),
                        ) {
                            items(sorted, key = { it.id }) { acc ->
                                AccountCard(
                                    account = acc,
                                    isActive = acc.id == activeAccountId,
                                    locale = locale,
                                    onSelect = { onSelectAccount(acc) },
                                    onEdit = { onEditAccount(acc) },
                                    onTogglePin = { onTogglePin(acc) },
                                    onDelete = { onDeleteAccount(acc) },
                                )
                            }
                        }
                        AccountsLayout.ROWS -> LazyColumn(
                            contentPadding = PaddingValues(bottom = 14.dp),
                        ) {
                            items(sorted, key = { it.id }) { acc ->
                                AccountRow(
                                    account = acc,
                                    isActive = acc.id == activeAccountId,
                                    onSelect = { onSelectAccount(acc) },
                                    onEdit = { onEditAccount(acc) },
                                )
                            }
                        }
                        AccountsLayout.GRID -> LazyVerticalGrid(
                            columns = GridCells.Fixed(AccountsLayout.gridColumnsFor(maxWidth.value)),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 14.dp),
                        ) {
                            gridItems(sorted, key = { it.id }) { acc ->
                                AccountTile(
                                    account = acc,
                                    isActive = acc.id == activeAccountId,
                                    onSelect = { onSelectAccount(acc) },
                                    onEdit = { onEditAccount(acc) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLayoutSheet) {
        ModalBottomSheet(onDismissRequest = { showLayoutSheet = false }) {
            Column(modifier = Modifier.navigationBarsPadding().padding(bottom = 12.dp)) {
                for (mode in AccountsLayout.values()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onLayoutChange(mode)
                                showLayoutSheet = false
                            }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(layoutIcon(mode), contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = layoutLabel(mode, locale),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        if (mode == layout) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                val autoResolved = AccountsLayout.AUTO.resolve(
                    count = sorted.size,
                    widthDp = 360f,
                    heightDp = 560f,
                )
                Text(
                    text = "${layoutLabel(AccountsLayout.AUTO, locale)} · ${sorted.size} → ${layoutLabel(autoResolved, locale)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
            }
        }
    }
}

private fun layoutIcon(layout: AccountsLayout) = when (layout) {
    AccountsLayout.AUTO -> Icons.Default.AutoMode
    AccountsLayout.CARDS -> Icons.Default.ViewAgenda
    AccountsLayout.ROWS -> Icons.Default.ViewList
    AccountsLayout.GRID -> Icons.Default.GridView
}

private fun layoutLabel(layout: AccountsLayout, locale: UiLocale): String = when (layout) {
    AccountsLayout.AUTO -> AppLang.tr(locale, "自动", "Auto", "자동", "Авто", fa = "خودکار")
    AccountsLayout.CARDS -> AppLang.tr(locale, "卡片", "Cards", "카드", "Карточки", fa = "کارت‌ها")
    AccountsLayout.ROWS -> AppLang.tr(locale, "行", "Rows", "행", "Строки", fa = "ردیف‌ها")
    AccountsLayout.GRID -> AppLang.tr(locale, "网格", "Grid", "그리드", "Сетка", fa = "شبکه‌ای")
}

@Composable
private fun SummaryBar(accounts: List<AccountRecord>, locale: UiLocale) {
    val ready = accounts.count {
        (it.authState == "ok" || it.authState == "authenticated") && it.botState != "needs_auth"
    }
    val waiting = accounts.count { it.botState == "needs_auth" }
    val quotas = accounts.mapNotNull { AccountRouting.remainingQuotaPercent(it) }
    val avgQuota = if (quotas.isEmpty()) null else quotas.average().toInt()
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().border(
            0.75.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
            RoundedCornerShape(14.dp),
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SummaryItem(
                value = "${accounts.size}",
                label = AppLang.tr(locale, "账号", "Accounts", "계정", "Аккаунтов", fa = "حساب"),
            )
            SummaryItem(
                value = "$ready",
                label = AppLang.tr(locale, "就绪", "Ready", "준비됨", "Готово", fa = "آماده"),
            )
            SummaryItem(
                value = "$waiting",
                label = AppLang.tr(locale, "待批准", "Waiting", "승인 대기", "Ждёт", fa = "منتظر تأیید"),
            )
            SummaryItem(
                value = avgQuota?.let { "$it%" } ?: "—",
                label = AppLang.tr(locale, "平均剩余", "Avg left", "평균 잔여", "Ср. остаток", fa = "میانگین سهمیه"),
            )
        }
    }
}

@Composable
private fun SummaryItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AccountCard(
    account: AccountRecord,
    isActive: Boolean,
    locale: UiLocale,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
) {
    val remPct = AccountRouting.remainingQuotaPercent(account)
    Surface(
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isActive) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                RoundedCornerShape(16.dp),
            )
            .combinedClickable(onClick = onSelect, onLongClick = onEdit)
            .padding(14.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HomeAvatar(account, 40)
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        account.alias,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        account.email ?: statusText(account, locale),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (remPct != null) {
                    Text(
                        "$remPct%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = quotaColor(remPct),
                    )
                }
            }
            if (remPct != null) {
                Spacer(Modifier.height(9.dp))
                LinearProgressIndicator(
                    progress = { ((100 - remPct).coerceIn(0, 100)) / 100f },
                    color = quotaColor(remPct),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(99.dp)),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StatusChip(statusText(account, locale), statusDotColor(account))
                if (!account.proxyUrl.isNullOrBlank()) {
                    StatusChip(
                        AppLang.tr(locale, "代理", "Proxy", "프록시", "Прокси", fa = "پروکسی"),
                        MaterialTheme.colorScheme.primary,
                    )
                }
                if (!account.timezone.isNullOrBlank()) {
                    StatusChip(account.timezone, MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onTogglePin, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.PushPin,
                        contentDescription = AppLang.tr(locale, "置顶", "Pin", "상단 고정", "Закрепить", fa = "سنجاق"),
                        tint = if (account.pinned) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = AppLang.tr(locale, "编辑", "Edit", "편집", "Изменить", fa = "ویرایش"),
                        modifier = Modifier.size(16.dp),
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = AppLang.tr(locale, "删除", "Delete", "삭제", "Удалить", fa = "حذف"),
                        tint = AtelierDanger,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

/** Rows: name + status dot only, per user spec. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AccountRow(
    account: AccountRecord,
    isActive: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                else Color.Transparent
            )
            .combinedClickable(onClick = onSelect, onLongClick = onEdit)
            .padding(horizontal = 14.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(9.dp).clip(CircleShape).background(statusDotColor(account)),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            account.alias,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AccountTile(
    account: AccountRecord,
    isActive: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
) {
    val remPct = AccountRouting.remainingQuotaPercent(account)
    Surface(
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isActive) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                RoundedCornerShape(16.dp),
            )
            .combinedClickable(onClick = onSelect, onLongClick = onEdit)
            .padding(12.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HomeAvatar(account, 40)
            Spacer(Modifier.height(7.dp))
            Text(
                account.alias,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                remPct?.let { "$it%" } ?: "—",
                style = MaterialTheme.typography.labelMedium,
                color = remPct?.let { quotaColor(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HomeAvatar(account: AccountRecord, sizeDp: Int) {
    val bg = try {
        Color(android.graphics.Color.parseColor(account.avatarColor))
    } catch (_: Exception) {
        AtelierPrimaryLight
    }
    Box(modifier = Modifier.size(sizeDp.dp)) {
        Box(
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(bg),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                account.alias.trim().take(1).uppercase().ifEmpty { "M" },
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
        }
        Box(
            modifier = Modifier
                .size(10.dp)
                .align(Alignment.BottomEnd)
                .clip(CircleShape)
                .background(statusDotColor(account))
                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
        )
    }
}

@Composable
private fun StatusChip(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

@Composable
private fun EmptyHome(locale: UiLocale, onAddAccount: () -> Unit, onImportBackup: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            AppLang.tr(locale, "还没有账号", "No accounts yet", "아직 계정이 없습니다", "Пока нет аккаунтов", fa = "هنوز حسابی نیست"),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(18.dp))
        Button(onClick = onAddAccount, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(AppLang.tr(locale, "新增账号", "Add account", "계정 추가", "Добавить аккаунт", fa = "افزودن حساب"))
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onImportBackup, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.CloudDownload, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(AppLang.tr(locale, "导入备份", "Import backup", "백업 가져오기", "Импорт бэкапа", fa = "وارد کردن بکاپ"))
        }
    }
}

private fun quotaColor(remPct: Int): Color = when {
    remPct <= 15 -> AtelierDanger
    remPct >= 60 -> AtelierOnline
    else -> AtelierWarn
}

private fun statusDotColor(acc: AccountRecord): Color = when {
    acc.authState == "logged_out" -> AtelierDanger
    acc.botState == "needs_auth" -> AtelierWarn
    acc.botState == "working" -> AtelierPrimaryLight
    acc.authState == "ok" || acc.authState == "authenticated" -> AtelierOnline
    else -> Color(0xFF94A3B8)
}

private fun statusText(acc: AccountRecord, locale: UiLocale): String = when {
    acc.authState == "logged_out" ->
        AppLang.tr(locale, "需登录", "Sign in", "로그인 필요", "Войти", fa = "نیاز به ورود")
    acc.botState == "needs_auth" ->
        AppLang.tr(locale, "待批准", "Waiting approval", "승인 대기", "Ждёт одобрения", fa = "منتظر تأیید")
    acc.botState == "working" ->
        AppLang.tr(locale, "回复中…", "Replying…", "응답 중…", "Отвечает…", fa = "در حال پاسخ…")
    acc.authState == "ok" || acc.authState == "authenticated" ->
        AppLang.tr(locale, "就绪", "Ready", "준비됨", "Готово", fa = "آماده")
    else -> AppLang.tr(locale, "未知", "Unknown", "알 수 없음", "Неизвестно", fa = "نامشخص")
}
