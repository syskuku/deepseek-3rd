package com.dschat.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dschat.app.data.SessionMeta
import com.dschat.app.ui.theme.LocalDsColors
import java.util.Calendar
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassPopup
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 侧栏会话菜单请求：锚点使用窗口坐标，菜单由聊天页根 Box 的 GlassPopup 承载（避免被抽屉裁剪/变换）。 */
class SessionMenuRequest(
    val meta: SessionMeta,
    val anchor: Rect,
    val onRename: () -> Unit,
    val onDelete: () -> Unit,
    val onExport: () -> Unit,
)

/** 会话分组：今天 / 昨天 / 7 天内 / 30 天内 / 更早（原版 sessionGroups） */
private fun timeLabel(updatedAt: Long): String {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = updatedAt }
    return when {
        now.get(Calendar.YEAR) == then.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR) ->
            String.format("%02d:%02d", then.get(Calendar.HOUR_OF_DAY), then.get(Calendar.MINUTE))
        now.get(Calendar.YEAR) == then.get(Calendar.YEAR) ->
            "${then.get(Calendar.MONTH) + 1}月${then.get(Calendar.DAY_OF_MONTH)}日"
        else -> "${then.get(Calendar.YEAR)}/${then.get(Calendar.MONTH) + 1}/${then.get(Calendar.DAY_OF_MONTH)}"
    }
}

private fun groupLabel(updatedAt: Long): String {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = updatedAt }
    val startOfToday = (now.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    val days = ((startOfToday.timeInMillis - updatedAt) / 86_400_000L).toInt()
    return when {
        updatedAt >= startOfToday.timeInMillis -> "今天"
        days < 1 -> "昨天"
        days < 7 -> "7 天内"
        days < 30 -> "30 天内"
        else -> "更早"
    }
}

/**
 * 侧栏抽屉，对照原版 Sider.module.css（mobile 300dp）：
 * 侧栏底色 bluish-50、应用名品牌色 20sp/600、新对话白色胶囊按钮、
 * 分组标题 14sp 次要色、选中项 blue-100、底部设置入口。
 */
@Composable
fun SessionDrawerContent(
    sessions: List<SessionMeta>,
    activeId: String?,
    onNewChat: () -> Unit,
    onOpen: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onExportJson: (String) -> Unit,
    onSettings: () -> Unit,
    onOpenSessionMenu: ((SessionMenuRequest) -> Unit)? = null,
    transparentBackground: Boolean = false,
) {
    val ds = LocalDsColors.current
    val anchors = remember { mutableMapOf<String, Rect>() }
    var renameFor by remember { mutableStateOf<SessionMeta?>(null) }
    var deleteFor by remember { mutableStateOf<SessionMeta?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var backPreview by remember { mutableStateOf(0f) }
    AppPredictiveBack(
        enabled = renameFor != null || deleteFor != null || searchOpen,
        onProgress = { backPreview = it },
    ) {
        when {
            searchOpen -> searchOpen = false
            deleteFor != null -> deleteFor = null
            renameFor != null -> renameFor = null
        }
    }

    Box(modifier = Modifier.fillMaxHeight().width(300.dp)) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(300.dp)
            .then(
                if (transparentBackground) Modifier
                else Modifier.background(MiuixTheme.colorScheme.surface),
            )
            .graphicsLayer {
                val p = backPreview.coerceIn(0f, 1f)
                scaleX = 1f - 0.04f * p
                scaleY = 1f - 0.04f * p
                alpha = 1f - 0.10f * p
            }
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
            Text(
                "对话",
                fontSize = 30.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Normal,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Text(
                "DeepSeek(3rd) · 历史记录",
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onNewChat,
            modifier = Modifier.fillMaxWidth().height(46.dp),
            colors = ButtonDefaults.buttonColors(
                color = MiuixTheme.colorScheme.primary,
                contentColor = MiuixTheme.colorScheme.onPrimary,
            ),
            cornerRadius = 14.dp,
            minHeight = 46.dp,
            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Symbol(MiuixIcons.Symbol.Add, null, tint = MiuixTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("开启新对话", fontSize = 14.sp)
        }
        Spacer(Modifier.height(2.dp))

        val grouped = sessions.groupBy { groupLabel(it.updatedAt) }
        val order = listOf("今天", "昨天", "7 天内", "30 天内", "更早")
        if (sessions.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("还没有历史对话", fontSize = 14.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }
        } else {
            LazyColumn (
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 2.dp, bottom = 8.dp),
            ) {
                order.forEach { label ->
                    val groupItems = grouped[label] ?: return@forEach
                    item(key = "header-$label") {
                        SmallTitle(
                            text = label,
                            insideMargin = PaddingValues(start = 10.dp, top = 12.dp, bottom = 4.dp, end = 0.dp),
                        )
                    }
                    item(key = "group-$label") {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            insideMargin = PaddingValues(0.dp),
                        ) {
                            Column {
                                groupItems.forEachIndexed { index, meta ->
                                    val active = meta.id == activeId
                                    Box {
                                        Surface(
                                            onClick = { onOpen(meta.id) },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (active) MiuixTheme.colorScheme.tertiaryContainer else Color.Transparent,
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                                                    Text(
                                                        meta.title.ifBlank { "新对话" },
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Normal,
                                                        color = if (active) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        timeLabel(meta.updatedAt),
                                                        fontSize = 11.sp,
                                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        onOpenSessionMenu?.invoke(
                                                            SessionMenuRequest(
                                                                meta = meta,
                                                                anchor = anchors[meta.id] ?: Rect.Zero,
                                                                onRename = { renameFor = meta },
                                                                onDelete = { deleteFor = meta },
                                                                onExport = { onExportJson(meta.id) },
                                                            ),
                                                        )
                                                    },
                                                    modifier = Modifier.size(34.dp).onGloballyPositioned {
                                                        anchors[meta.id] = it.boundsInWindow()
                                                    },
                                                    minWidth = 34.dp,
                                                    minHeight = 34.dp,
                                                ) {
                                                    Symbol(
                                                        MiuixIcons.Symbol.More, "更多",
                                                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (index < groupItems.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            color = MiuixTheme.colorScheme.dividerLine,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
            insideMargin = PaddingValues(0.dp),
        ) {
            Surface(
                onClick = { searchOpen = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Symbol(
                        MiuixIcons.Symbol.Search, null,
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("搜索对话", fontSize = 15.sp, fontWeight = FontWeight.Normal, modifier = Modifier.weight(1f))
                    Symbol(
                        MiuixIcons.Symbol.ChevronForward, "搜索历史对话",
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp),
            insideMargin = PaddingValues(0.dp),
        ) {
            Surface(
                onClick = onSettings,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Symbol(
                        MiuixIcons.Symbol.Settings, null,
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("设置", fontSize = 15.sp, fontWeight = FontWeight.Normal, modifier = Modifier.weight(1f))
                    Symbol(
                        MiuixIcons.Symbol.ChevronForward, "打开设置",
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }

    }

    // 重命名对话框
    renameFor?.let { meta ->
        var text by remember(meta.id) { mutableStateOf(meta.title) }
        GlassDialog(
            show = true,
            title = "重命名对话",
            onDismissRequest = { renameFor = null },
            backdrop = LocalAppBackdrop.current,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                GlassTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = "新对话",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                )
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassDialogButton(
                        onClick = { renameFor = null },
                        modifier = Modifier.weight(1f),
                    ) { Text("取消", style = MiuixTheme.textStyles.button) }
                    GlassDialogButton(
                        onClick = { onRename(meta.id, text.ifBlank { "新对话" }); renameFor = null },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Primary,
                    ) { Text("确定", style = MiuixTheme.textStyles.button) }
                }
            }
        }
    }

    // 删除确认
    deleteFor?.let { meta ->
        GlassDialog(
            show = true,
            title = "永久删除对话",
            summary = "删除后，该对话及其中上传的文件将不可恢复。确认删除吗？",
            onDismissRequest = { deleteFor = null },
            backdrop = LocalAppBackdrop.current,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassDialogButton(
                        onClick = { deleteFor = null },
                        modifier = Modifier.weight(1f),
                    ) { Text("取消", style = MiuixTheme.textStyles.button) }
                    GlassDialogButton(
                        onClick = { onDelete(meta.id); deleteFor = null },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Destructive,
                    ) { Text("删除", style = MiuixTheme.textStyles.button) }
                }
            }
        }
    }

    // 会话搜索：按标题过滤，空查询列出最近的会话。
    if (searchOpen) {
        val q = searchQuery.trim()
        val results = remember(q, sessions) {
            if (q.isEmpty()) sessions.sortedByDescending { it.updatedAt }
            else sessions.filter { it.title.contains(q, ignoreCase = true) }.sortedByDescending { it.updatedAt }
        }
        GlassDialog(
            show = true,
            title = "搜索对话",
            onDismissRequest = { searchOpen = false },
            backdrop = LocalAppBackdrop.current,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                GlassTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = "输入对话标题关键词",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                )
                Spacer(Modifier.height(10.dp))
                if (results.isEmpty()) {
                    Text(
                        "没有找到匹配的对话",
                        fontSize = 14.sp,
                        color = ds.labelSecondary,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    )
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 330.dp)) {
                        items(results, key = { it.id }) { meta ->
                            GlassPopupItem(
                                text = meta.title.ifBlank { "新对话" },
                                summary = timeLabel(meta.updatedAt),
                                selected = meta.id == activeId,
                                onClick = { searchOpen = false; searchQuery = ""; onOpen(meta.id) },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                GlassDialogButton(
                    onClick = { searchOpen = false },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("关闭", style = MiuixTheme.textStyles.button)
                }
            }
        }
    }
}

/** 会话操作菜单项：Miuix 弹出菜单里的一行（图标 + 文字）。 */
@Composable
private fun SessionMenuItem(
    label: String,
    icon: VariableSymbol,
    color: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Symbol(icon, null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            fontSize = MiuixTheme.textStyles.body1.fontSize,
            fontWeight = FontWeight.Normal,
            color = color,
        )
    }
}
