package com.codeair.mhe.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codeair.mhe.R
import com.codeair.mhe.data.ApiKeyInfo
import com.codeair.mhe.data.GEMINI_API_MODELS
import com.codeair.mhe.model.AgentKind
import com.codeair.mhe.model.DSH_PROTOCOL_PROVIDERS
import com.codeair.mhe.model.ProviderKind
import com.codeair.mhe.model.ProviderProfile
import com.codeair.mhe.model.RoleAgent
import com.codeair.mhe.model.defaultDshApiForProvider
import com.codeair.mhe.model.inferredDshApiForUrl
import com.codeair.mhe.model.providersForAgent
import com.codeair.mhe.network.ConnectionValidation
import com.codeair.mhe.network.DiscoveredModel
import com.codeair.mhe.network.ModelDiscoveryResult
import com.codeair.mhe.runtime.AntigravityAuthStatus
import com.codeair.mhe.session.AgentSessionStatus
import com.codeair.mhe.session.PersistedAgentSession
import com.codeair.mhe.ui.theme.AstryxRadiusContainer
import com.codeair.mhe.ui.theme.PocketGreen
import com.codeair.mhe.ui.theme.PocketOrange
import kotlinx.coroutines.launch

private data class KeyConnectionStatus(
    val message: String,
    val successful: Boolean? = null,
    val providerMessage: String? = null,
    val label: String = if (successful == true) "Đã xác minh" else "Thất bại",
)

/** Fallback Antigravity CLI model slugs, shown only when the live `agy models` refresh returns nothing. Bare model slugs only: effort is selected separately and never baked into the slug; the live refresh stays the source of truth. */
internal val ANTIGRAVITY_FALLBACK_MODELS: List<String> = listOf(
    "claude-sonnet-4-6",
)

/** Formats Antigravity model identifiers into clean, human-friendly names. */
internal fun formatAntigravityModelName(id: String): String = when (id) {
    "claude-sonnet-4-6" -> "Claude Sonnet 4.6"
    else -> id.split("-").joinToString(" ") { word ->
        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.ROOT) else it.toString() }
    }
}

/** Returns tier classification badges for Antigravity models. */
internal fun formatAntigravityModelTier(id: String): String = when {
    id.contains("3.8") -> "Khuyên dùng"
    id.contains("3.6") -> "Ổn định"
    id.contains("3.1-pro") -> "Suy luận Pro"
    id.contains("claude") -> "Anthropic"
    id.contains("gpt") -> "Mã nguồn mở"
    else -> ""
}

/** Run-button states from artifact 04: Idle / Installing / Running / Needs input / Blocked / Done. Pure derivation from real state only — installing wins, then a pending tool approval (the agent waits for the user in chat), then a live run, then a blocked terminal (project settings can fix it), then a finished run. */
internal enum class AgentRunButtonState { IDLE, INSTALLING, RUNNING, NEEDS_INPUT, BLOCKED, DONE }

internal fun agentRunButtonState(
    installing: Boolean,
    running: Boolean,
    needsInput: Boolean,
    lastRunFinished: Boolean,
    blocked: Boolean = false,
): AgentRunButtonState = when {
    installing -> AgentRunButtonState.INSTALLING
    needsInput -> AgentRunButtonState.NEEDS_INPUT
    running -> AgentRunButtonState.RUNNING
    blocked -> AgentRunButtonState.BLOCKED
    lastRunFinished -> AgentRunButtonState.DONE
    else -> AgentRunButtonState.IDLE
}

/** Elapsed time as "33s" / "1m 08s". Pure; `nowMillis` is injected so the value stays testable. */
internal fun formatRunElapsed(startedAtMillis: Long, nowMillis: Long): String {
    val seconds = ((nowMillis - startedAtMillis) / 1000).coerceAtLeast(0)
    return if (seconds < 60) "${seconds}s" else "${seconds / 60}m ${"%02d".format(seconds % 60)}s"
}

/** Session-history status as the artifact's run labels. */
internal fun sessionRunLabel(status: AgentSessionStatus): String = when (status) {
    AgentSessionStatus.RUNNING -> "Đang chạy"
    AgentSessionStatus.COMPLETED -> "Hoàn tất"
    AgentSessionStatus.FAILED -> "Thất bại"
    AgentSessionStatus.INTERRUPTED -> "Đã dừng"
}

/**
 * Recent-run subtitle (HTML §4): "Passed, 33s" for a finished run,
 * "Stopped by user at 20s" for a user-cancelled one. No tools-used
 * clause: past sessions persist no tool-call count, so none is claimed.
 * Pure.
 */
internal fun recentRunSubtitle(session: PersistedAgentSession): String {
    val elapsed = formatRunElapsed(session.startedAt, session.updatedAt)
    return when (session.status) {
        AgentSessionStatus.COMPLETED -> "Đạt, $elapsed"
        AgentSessionStatus.INTERRUPTED ->
            if (session.summary?.contains("timed out", ignoreCase = true) == true) "Đã dừng, $elapsed"
            else "Người dùng đã dừng lúc $elapsed"
        AgentSessionStatus.FAILED -> "Thất bại, $elapsed"
        AgentSessionStatus.RUNNING -> "Đang chạy, $elapsed"
    }
}

/**
 * Agent setup, opened directly from the Agents menu. There is no
 * agents list screen. Model pickers stay bottom sheets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentScreen(
    state: AppUiState,
    onSaveProvider: (ProviderProfile, String) -> Unit,
    onDiscoverModels: suspend (ProviderProfile, String) -> ModelDiscoveryResult,
    onValidateProvider: suspend (ProviderProfile, String, List<DiscoveredModel>) -> ConnectionValidation,
    onPing: () -> Unit,
    getSavedApiKey: (ProviderKind) -> String,
    getSavedApiKeys: (ProviderKind) -> List<ApiKeyInfo>,
    onAddApiKey: (ProviderKind, String, String) -> List<ApiKeyInfo>,
    onActivateApiKey: (ProviderKind, String) -> List<ApiKeyInfo>,
    onRemoveApiKey: (ProviderKind, String) -> List<ApiKeyInfo>,
    onSelectAgent: (AgentKind) -> Unit = {},
    // Run: selects the agent and opens its project chat. The caller owns
    // selection + navigation; this screen never navigates itself.
    onRunAgent: (AgentKind) -> Unit = {},
    onRunAgentInBackground: (AgentKind) -> Unit = {},
    onStopRun: () -> Unit = {},
    // Role agents: presets over the real providers (see RoleAgents.kt).
    onRunRole: (RoleAgent) -> Unit = {},
    onAddRole: (String, String, AgentKind?, String) -> Unit = { _, _, _, _ -> },
    onRemoveRole: (String) -> Unit = {},
    onStartTeam: (String) -> Unit = {},
    onStopTeam: () -> Unit = {},
    onOpenTeamChat: () -> Unit = {},
    // Opens the project chat where a pending approval waits for its
    // answer. Defaults to the team-chat opener, which opens the same
    // project workspace; wire a dedicated chat-tab opener when one exists.
    onOpenProjectChat: () -> Unit = onOpenTeamChat,
    onOpenProjectSettings: () -> Unit = {},
    onInstallAgent: (AgentKind) -> Unit = {},
    onCancelAgentInstall: () -> Unit = {},
    onCheckAgentUpdates: () -> Unit = {},
    onUpdateAgent: (AgentKind) -> Unit = {},
    onCancelAgentUpdate: (AgentKind) -> Unit = {},
    onRefreshInstalledAgents: () -> Unit = {},
    onStartAntigravityLogin: () -> Unit = {},
    onSubmitAntigravityCode: (String) -> Unit = {},
    onLogoutAntigravity: () -> Unit = {},
    onRefreshAntigravityModels: () -> Unit = {},
    onSetAntigravityModel: (String) -> Unit = {},
    onSetAntigravityEffort: (String) -> Unit = {},
    onStartAntigravityAddAccount: () -> Unit = {},
    onSwitchAntigravityAccount: (String) -> Unit = {},
    onRemoveAntigravityAccount: (String) -> Unit = {},
    onToggleAntigravityAutoRoundRobin: (Boolean) -> Unit = {},
    onToggleGeminiApiMode: (Boolean) -> Unit = {},
    onSaveGeminiApiKey: (String) -> Unit = {},
    onClearGeminiApiKey: () -> Unit = {},
    onSetGeminiApiModel: (String) -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onNewChat: () -> Unit = {},
) {
    LaunchedEffect(Unit) { onRefreshInstalledAgents() }
    val scope = rememberCoroutineScope()
    var selectedKind by rememberSaveable(state.provider.kind) { mutableStateOf(state.provider.kind) }
    var baseUrl by rememberSaveable(state.provider.baseUrl) { mutableStateOf(state.provider.baseUrl) }
    var model by rememberSaveable(state.provider.model) { mutableStateOf(state.provider.model) }
    var dshApi by rememberSaveable(state.provider.dshApi) { mutableStateOf(state.provider.dshApi) }
    var openRouterProviderOrder by rememberSaveable(state.provider.openRouterProviderOrder) {
        mutableStateOf(state.provider.openRouterProviderOrder)
    }
    var openRouterAllowFallbacks by rememberSaveable(state.provider.openRouterAllowFallbacks) {
        mutableStateOf(state.provider.openRouterAllowFallbacks)
    }
    var customHeaders by rememberSaveable(state.provider.customHeaders) {
        mutableStateOf(state.provider.customHeaders)
    }
    var apiKey by remember(selectedKind) { mutableStateOf(getSavedApiKey(selectedKind)) }
    var savedKeys by remember(selectedKind, state.activeApiKeyName) {
        mutableStateOf(getSavedApiKeys(selectedKind))
    }
    var newKeyName by rememberSaveable(selectedKind) { mutableStateOf("") }
    var newApiKey by remember(selectedKind) { mutableStateOf("") }
    var newKeyVisible by rememberSaveable(selectedKind, savedKeys.isEmpty()) { mutableStateOf(savedKeys.isEmpty()) }
    var models by remember(selectedKind, baseUrl) { mutableStateOf(emptyList<DiscoveredModel>()) }
    var modelSearch by rememberSaveable(selectedKind) { mutableStateOf("") }
    var showModels by rememberSaveable { mutableStateOf(false) }
    var isDiscovering by remember { mutableStateOf(false) }
    var isValidating by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var statusOk by remember { mutableStateOf(false) }
    var statusProviderMessage by remember { mutableStateOf<String?>(null) }
    var keyConnectionStatuses by remember(selectedKind) {
        mutableStateOf<Map<String, KeyConnectionStatus>>(emptyMap())
    }
    // Antigravity model sheet state
    var showAntigravityModelSheet by rememberSaveable { mutableStateOf(false) }
    var antigravitySearch by rememberSaveable { mutableStateOf("") }
    var antigravityCode by rememberSaveable { mutableStateOf("") }
    var viewedAgent by rememberSaveable { mutableStateOf(state.agentKind) }

    val orderedAgents = remember(state.primaryAgentKind) {
        val primary = state.primaryAgentKind
        buildList {
            add(AgentKind.CUSTOM)
            if (primary != AgentKind.CUSTOM) add(primary)
            AgentKind.entries.forEach { if (it != AgentKind.CUSTOM && it != primary) add(it) }
        }
    }
    val viewedAgentInstalled = viewedAgent == AgentKind.CUSTOM ||
        viewedAgent == state.agentKind ||
        state.installedAgentVersions.containsKey(viewedAgent)

    val providerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val antigravitySheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val filteredModels = remember(models, modelSearch) {
        val q = modelSearch.trim()
        if (q.isBlank()) models else models.filter {
            it.id.contains(q, true) || it.displayName.contains(q, true)
        }
    }

    val antigravityModelList = remember(state.antigravityModels) {
        if (state.antigravityModels.isNotEmpty()) state.antigravityModels
        else ANTIGRAVITY_FALLBACK_MODELS
    }

    val filteredAntigravityModels = remember(antigravityModelList, antigravitySearch) {
        val q = antigravitySearch.trim()
        if (q.isBlank()) antigravityModelList
        else antigravityModelList.filter {
            it.contains(q, true) || formatAntigravityModelName(it).contains(q, true)
        }
    }

    fun discoverModels() {
        val effectiveKey = apiKey.trim().ifBlank { newApiKey.trim() }
        val supportsPublicDiscovery = selectedKind == ProviderKind.LLM_ROUTER ||
            selectedKind == ProviderKind.OPENCODE_ZEN
        if (effectiveKey.isBlank() && !supportsPublicDiscovery) {
            status = "Vui lòng nhập hoặc lưu API Key trước để quét danh sách mô hình."
            statusOk = false
            statusProviderMessage = null
            newKeyVisible = true
            showModels = true
            return
        }
        scope.launch {
            isDiscovering = true
            status = "Đang quét mô hình từ ${selectedKind.title}…"
            statusOk = true
            statusProviderMessage = null
            val kind = selectedKind
            val url = if (kind.fixedBaseUrl) kind.defaultBaseUrl else baseUrl.trim()
            val profile = ProviderProfile(
                kind,
                url,
                model.trim(),
                dshApi = dshApi,
                openRouterProviderOrder = openRouterProviderOrder,
                openRouterAllowFallbacks = openRouterAllowFallbacks,
                customHeaders = customHeaders,
            )
            when (val result = onDiscoverModels(profile, effectiveKey)) {
                is ModelDiscoveryResult.Success -> {
                    models = result.models
                    if (apiKey.isBlank() && newApiKey.isNotBlank()) {
                        val keyName = newKeyName.trim().ifBlank { "${kind.title} Key" }
                        savedKeys = onAddApiKey(kind, keyName, newApiKey.trim())
                        apiKey = getSavedApiKey(kind)
                        newKeyName = ""
                        newApiKey = ""
                        newKeyVisible = false
                    }
                    status = "Đã tìm thấy ${result.models.size} mô hình từ ${selectedKind.title}."
                    statusOk = true
                    statusProviderMessage = null
                    showModels = true
                }
                is ModelDiscoveryResult.Failure -> {
                    status = result.message
                    statusOk = false
                    statusProviderMessage = result.providerMessage
                }
            }
            isDiscovering = false
        }
    }

    // ── Antigravity Model Modal Bottom Sheet ──
    if (showAntigravityModelSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAntigravityModelSheet = false },
            sheetState = antigravitySheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.82f)
                    .padding(horizontal = 20.dp)
                    .imePadding()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Chọn mô hình", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "${filteredAntigravityModels.size} mô hình khả dụng cho Antigravity",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onRefreshAntigravityModels, enabled = !state.antigravityModelsLoading) {
                        if (state.antigravityModelsLoading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Refresh, "Làm mới mô hình")
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = antigravitySearch,
                    onValueChange = { antigravitySearch = it },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    placeholder = { Text("Tìm mô hình") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(12.dp))

                if (filteredAntigravityModels.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Không tìm thấy mô hình khớp", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filteredAntigravityModels, key = { it }) { modelId ->
                            val isSelected = state.antigravityModel == modelId
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) PocketOrange.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) PocketOrange.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSetAntigravityModel(modelId)
                                        showAntigravityModelSheet = false
                                    },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                formatAntigravityModelName(modelId),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = if (isSelected) PocketOrange else MaterialTheme.colorScheme.onSurface,
                                            )
                                            val tier = formatAntigravityModelTier(modelId)
                                            if (tier.isNotEmpty()) {
                                                Spacer(Modifier.width(8.dp))
                                                Surface(
                                                    color = if (isSelected) PocketOrange.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                                                    shape = RoundedCornerShape(4.dp),
                                                ) {
                                                    Text(
                                                        tier,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            modelId,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    AgentSelectionDot(selected = isSelected)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Provider Models Modal Bottom Sheet ──
    if (showModels) {
        ModalBottomSheet(
            onDismissRequest = { showModels = false },
            sheetState = providerSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.82f)
                    .padding(horizontal = 20.dp)
                    .imePadding()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Các mô hình khả dụng", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            if (models.isEmpty()) selectedKind.title else "${filteredModels.size} / ${models.size}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = ::discoverModels, enabled = !isDiscovering) {
                        if (isDiscovering) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = PocketOrange)
                        } else {
                            Icon(Icons.Default.Refresh, "Làm mới mô hình")
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = modelSearch,
                    onValueChange = { modelSearch = it },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    placeholder = { Text("Tìm mô hình hoặc nhập ID tùy chỉnh") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                Spacer(Modifier.height(12.dp))

                if (status != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (statusOk) PocketOrange.copy(alpha = 0.09f)
                        else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (statusOk) PocketOrange.copy(alpha = 0.28f)
                            else MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isDiscovering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 1.6.dp,
                                    color = PocketOrange,
                                )
                            } else {
                                Icon(
                                    if (statusOk) Icons.Default.Info else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (statusOk) PocketOrange else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                status.orEmpty(),
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = if (statusOk) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                            )
                            }
                            statusProviderMessage?.let { providerMessage ->
                                Text(
                                    "Nhà cung cấp: $providerMessage",
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 23.dp, top = 5.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (isDiscovering) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(Modifier.size(32.dp), color = PocketOrange, strokeWidth = 3.dp)
                            Spacer(Modifier.height(14.dp))
                            Text(
                                "Đang quét mô hình từ ${selectedKind.title}…",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else if (filteredModels.isEmpty()) {
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (modelSearch.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = PocketOrange.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        model = modelSearch.trim()
                                        modelSearch = ""
                                        showModels = false
                                    },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Default.Check, null, tint = PocketOrange, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("Dùng ID mô hình tùy chỉnh:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(modelSearch.trim(), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PocketOrange)
                                    }
                                }
                            }
                        }


                        Button(
                            onClick = ::discoverModels,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Quét danh sách mô hình", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }

                        val recommended = remember(selectedKind) { defaultModelsForProvider(selectedKind) }
                        if (recommended.isNotEmpty()) {
                            Text(
                                "Mô hình khuyên dùng",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            recommended.forEach { opt ->
                                val isSelected = model == opt.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) PocketOrange.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) PocketOrange.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            model = opt.id
                                            modelSearch = ""
                                            showModels = false
                                        },
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                opt.displayName,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = if (isSelected) PocketOrange else MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                opt.id,
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        AgentSelectionDot(selected = isSelected)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (modelSearch.isNotBlank() && filteredModels.none { it.id.equals(modelSearch.trim(), ignoreCase = true) }) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = PocketOrange.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            model = modelSearch.trim()
                                            modelSearch = ""
                                            showModels = false
                                        },
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Default.Check, null, tint = PocketOrange, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text("Dùng ID mô hình tùy chỉnh:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(modelSearch.trim(), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PocketOrange)
                                        }
                                    }
                                }
                            }
                        }
                        items(filteredModels, key = { it.id }) { option ->
                            val isSelected = model == option.id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) PocketOrange.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) PocketOrange.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        model = option.id
                                        modelSearch = ""
                                        showModels = false
                                    },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                option.displayName,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                // Medium: raw PocketOrange text is
                                                // low-contrast in light theme; the
                                                // theme primary is the same hue,
                                                // darker in light mode.
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (option.isFree) {
                                                Spacer(Modifier.width(6.dp))
                                                // Medium: hardcoded mint was low-contrast
                                                // on light surfaces; theme tertiary is
                                                // the same hue, darker in light mode.
                                                Text("MIỄN PHÍ", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        if (option.displayName != option.id) {
                                            Text(
                                                option.id,
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    AgentSelectionDot(selected = isSelected)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            ConzyxHeader(
                onMenuClick = onOpenDrawer,
                title = stringResource(R.string.agent_setup),
                // Menu matches the screen showing. The list has no
                // extra actions; setup only checks for updates.
                menuItems = listOf(
                    HeaderMenuItem("Kiểm tra cập nhật") { onCheckAgentUpdates() },
                ),
                isWorking = state.isRunning,
                onBack = onOpenDrawer,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
                    // ── 1b. Compact 3-Way Segmented Engine Selector ──
                    item {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                // Square icon tabs, equal spacing: one 56.dp square
                                // tile per agent with its official brand icon (Custom
                                // keeps its word). The selected tab gets a white tile
                                // behind its icon; unselected tabs are transparent.
                                Row(
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    orderedAgents.forEach { agent ->
                                        val isSelected = viewedAgent == agent
                                        // Custom is bring-your-own-API: always available, no install needed.
                                        val isInstalled = agent == AgentKind.CUSTOM ||
                                            agent == state.agentKind || state.installedAgentVersions.containsKey(agent)
                                        val updateAvailable = state.agentUpdates.containsKey(agent)
                                        val isHeroTab = agent == AgentKind.CUSTOM
                                        val tabIconRes = when (agent) {
                                            AgentKind.ANTIGRAVITY -> R.drawable.ic_agent_antigravity
                                            AgentKind.CLAUDE_CODE -> R.drawable.ic_agent_claude
                                            AgentKind.CODEX -> R.drawable.ic_agent_codex
                                            AgentKind.DEEPSEEK_HARNESS -> R.drawable.ic_agent_deepseek
                                            AgentKind.CUSTOM -> null
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            // Dark tile, not white: the brand icons are
                                            // all bright, so they stay readable on the
                                            // near-black card, and the tile matches it.
                                            color = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                                            border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                            else if (isHeroTab && !isSelected) BorderStroke(1.dp, PocketOrange.copy(alpha = 0.6f)) else null,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .alpha(if (state.agentInstalling == null) 1f else 0.4f)
                                                .clickable(enabled = state.agentInstalling == null) {
                                                    viewedAgent = agent
                                                    if (isInstalled) onSelectAgent(agent)
                                                },
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (tabIconRes != null) {
                                                    Image(
                                                        painter = painterResource(tabIconRes),
                                                        contentDescription = agent.title,
                                                        modifier = Modifier.size(32.dp),
                                                    )
                                                } else {
                                                    // Custom keeps its word, first in tab order.
                                                    // The hero word is orange; on the dark
                                                    // selected tile it stays readable in
                                                    // either theme.
                                                    Text(
                                                        "API riêng",
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        fontSize = 10.sp,
                                                        color = if (isHeroTab) PocketOrange else if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                    )
                                                }
                                                if (updateAvailable) {
                                                    Box(
                                                        Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(top = 4.dp, end = 4.dp)
                                                            .size(6.dp)
                                                            .background(PocketOrange, CircleShape)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Medium: progress used to render only when the
                            // installing agent was also the viewed tab, so it
                            // vanished whenever the viewed tab differed.
                            if (state.agentInstalling != null) {
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        DownloadProgressCard(
                                            message = state.agentMessage
                                                ?: "Đang cài đặt ${state.agentInstalling?.title}…",
                                            fraction = state.agentProgress,
                                            downloadedBytes = state.agentDownloadedBytes,
                                            totalBytes = state.agentTotalBytes,
                                            bytesPerSecond = state.agentBytesPerSecond,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                            TextButton(onClick = onCancelAgentInstall) {
                                                Text("Huỷ cài đặt", color = MaterialTheme.colorScheme.error, fontSize = 11.sp, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            } else if (!viewedAgentInstalled) {
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(Modifier.padding(16.dp)) {
                                        Text(
                                            "${viewedAgent.title} chưa được cài đặt",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "Cài gói tác nhân ${viewedAgent.downloadNote} để dùng với các dự án hiện có.",
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (state.agentInstallFailedKind == viewedAgent) {
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                state.agentMessage ?: "Cài đặt thất bại. Nhấn Thử lại.",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                        Spacer(Modifier.height(12.dp))
                                        Button(
                                            onClick = { onInstallAgent(viewedAgent) },
                                            enabled = state.agentInstalling == null,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PocketOrange,
                                                contentColor = Color(0xFF0D0D0D),
                                            ),
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                        ) {
                                            Text(if (state.agentInstallFailedKind == viewedAgent) "Thử lại" else "Cài đặt", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text(
                            if (viewedAgent == AgentKind.CUSTOM) "API riêng" else viewedAgent.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // ── 2. Primary Configuration Card (Antigravity OR Custom OR Provider) ──
                    item {
                        // Cards are keyed on the VIEWED tab, not the active agent. The old
                        // gating (viewedAgent == state.agentKind) hid the Antigravity
                        // multi-account card whenever another agent was active, which
                        // looked like the feature had been removed. It was never removed.
                        if (viewedAgent == AgentKind.ANTIGRAVITY && viewedAgentInstalled) {
                            AgentAntigravityCard(
                                state = state,
                                code = antigravityCode,
                                onCode = { antigravityCode = it },
                                onStartLogin = onStartAntigravityLogin,
                                onSubmitCode = { onSubmitAntigravityCode(antigravityCode); antigravityCode = "" },
                                onLogout = onLogoutAntigravity,
                                onRefreshModels = onRefreshAntigravityModels,
                                onOpenModelSheet = { showAntigravityModelSheet = true },
                                onSetEffort = onSetAntigravityEffort,
                                onTest = onPing,
                                onStartAddAccount = onStartAntigravityAddAccount,
                                onSwitchAccount = onSwitchAntigravityAccount,
                                onRemoveAccount = onRemoveAntigravityAccount,
                                onToggleAutoRoundRobin = onToggleAntigravityAutoRoundRobin,
                                onToggleGeminiApiMode = onToggleGeminiApiMode,
                                onSaveGeminiApiKey = onSaveGeminiApiKey,
                                onClearGeminiApiKey = onClearGeminiApiKey,
                                onSetGeminiApiModel = onSetGeminiApiModel,
                            )
                        } else if (viewedAgent == AgentKind.CODEX && viewedAgentInstalled) {
                            AgentCodexCard(
                                state = state,
                                onSaveProvider = onSaveProvider,
                                getSavedApiKey = getSavedApiKey,
                            )
                        } else if (viewedAgent == AgentKind.CUSTOM) {
                            AgentCustomCard(
                                state = state,
                                onSaveProvider = onSaveProvider,
                                getSavedApiKey = getSavedApiKey,
                            )
                        } else if (viewedAgent != state.agentKind) {
                            // Viewing an installed but inactive agent: its provider card
                            // belongs to the active agent, so offer to make this one
                            // active instead of showing a blank card. (If it is not
                            // installed, the install card above already covers it.)
                            if (viewedAgentInstalled) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(Modifier.padding(16.dp)) {
                                        Text(
                                            "${viewedAgent.title} đã được cài đặt",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "Chọn làm tác nhân chính để cấu hình tại đây.",
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        Button(
                                            onClick = { onSelectAgent(viewedAgent) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PocketOrange,
                                                contentColor = Color(0xFF0D0D0D),
                                            ),
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                        ) {
                                            Text("Đặt ${viewedAgent.title} làm chính", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        } else {
                            AgentProviderCard(
                                state = state,
                                selectedKind = selectedKind,
                                baseUrl = baseUrl,
                                model = model,
                                dshApi = dshApi,
                                openRouterProviderOrder = openRouterProviderOrder,
                                openRouterAllowFallbacks = openRouterAllowFallbacks,
                                customHeaders = customHeaders,
                                onCustomHeaders = { customHeaders = it; status = null; statusProviderMessage = null },
                                apiKey = apiKey,
                                models = models,
                                isDiscovering = isDiscovering,
                                isValidating = isValidating,
                                status = status,
                                statusOk = statusOk,
                                statusProviderMessage = statusProviderMessage,
                                keyConnectionStatuses = keyConnectionStatuses,
                                savedKeys = savedKeys,
                                newKeyName = newKeyName,
                                newApiKey = newApiKey,
                                newKeyVisible = newKeyVisible,
                                onProvider = { kind ->
                                    selectedKind = kind
                                    baseUrl = kind.defaultBaseUrl
                                    model = kind.defaultModel
                                    dshApi = defaultDshApiForProvider(kind)
                                    openRouterProviderOrder = ""
                                    openRouterAllowFallbacks = true
                                    models = emptyList()
                                    modelSearch = ""
                                    showModels = false
                                    newKeyName = ""
                                    newApiKey = ""
                                    status = null
                                    statusProviderMessage = null
                                },
                                onBaseUrl = {
                                    baseUrl = it
                                    // v3.5.11: infer the gateway protocol from the
                                    // URL for Custom API on every agent.
                                    if (selectedKind == ProviderKind.CUSTOM) {
                                        dshApi = inferredDshApiForUrl(it)
                                    }
                                    models = emptyList()
                                    status = null
                                    statusProviderMessage = null
                                    keyConnectionStatuses = emptyMap()
                                },
                                onModel = { model = it; status = null; statusProviderMessage = null; keyConnectionStatuses = emptyMap() },
                                onDshApi = { dshApi = it; status = null; statusProviderMessage = null; keyConnectionStatuses = emptyMap() },
                                onOpenRouterProviderOrder = {
                                    openRouterProviderOrder = it
                                    status = null
                                    statusProviderMessage = null
                                    keyConnectionStatuses = emptyMap()
                                },
                                onOpenRouterAllowFallbacks = {
                                    openRouterAllowFallbacks = it
                                    status = null
                                    statusProviderMessage = null
                                    keyConnectionStatuses = emptyMap()
                                },
                                onNewKeyName = { newKeyName = it },
                                onNewApiKey = { newApiKey = it },
                                onToggleNewKey = { newKeyVisible = !newKeyVisible },
                                onAddKey = {
                                    savedKeys = onAddApiKey(selectedKind, newKeyName, newApiKey.trim())
                                    newKeyName = ""
                                    newApiKey = ""
                                    apiKey = getSavedApiKey(selectedKind)
                                    status = "Đã thêm API Key cho ${selectedKind.title}."
                                    statusOk = true
                                },
                                onActivateKey = { keyId ->
                                    savedKeys = onActivateApiKey(selectedKind, keyId)
                                    apiKey = getSavedApiKey(selectedKind)
                                    status = "Đã đổi API Key đang dùng cho ${selectedKind.title}."
                                    statusOk = true
                                },
                                onRemoveKey = { keyId ->
                                    savedKeys = onRemoveApiKey(selectedKind, keyId)
                                    apiKey = getSavedApiKey(selectedKind)
                                    keyConnectionStatuses = keyConnectionStatuses - keyId
                                    status = "Đã xóa API Key khỏi ${selectedKind.title}."
                                    statusOk = true
                                },
                                onOpenModelSheet = {
                                    showModels = true
                                },
                                onDiscover = ::discoverModels,
                                onValidate = {
                                    scope.launch {
                                        isValidating = true
                                        val activeKeyId = savedKeys.firstOrNull { it.isActive }?.id
                                        if (activeKeyId != null) {
                                            keyConnectionStatuses = keyConnectionStatuses +
                                                (activeKeyId to KeyConnectionStatus("Đang kiểm tra kết nối…"))
                                            status = null
                                        } else {
                                            status = "Đang kiểm tra kết nối…"
                                            statusOk = true
                                        }
                                        val kind = selectedKind
                                        val url = if (kind.fixedBaseUrl) kind.defaultBaseUrl else baseUrl.trim()
                                        val profile = ProviderProfile(
                                            kind,
                                            url,
                                            model.trim(),
                                            dshApi = dshApi,
                                            openRouterProviderOrder = openRouterProviderOrder,
                                            openRouterAllowFallbacks = openRouterAllowFallbacks,
                                            customHeaders = customHeaders,
                                        )
                                        if (kind == ProviderKind.CLAUDE) {
                                            onSaveProvider(profile, apiKey.trim())
                                            status = "Đã lưu an toàn token đăng ký Claude. Gửi một tin nhắn để xác minh gói đăng ký."
                                            statusOk = true
                                            activeKeyId?.let {
                                                keyConnectionStatuses = keyConnectionStatuses +
                                                    (it to KeyConnectionStatus("Đã lưu token đăng ký", true, label = "Đã lưu"))
                                            }
                                        } else when (val result = onValidateProvider(profile, apiKey.trim(), models)) {
                                            is ConnectionValidation.Success -> {
                                                onSaveProvider(profile, apiKey.trim())
                                                if (activeKeyId != null) {
                                                    keyConnectionStatuses = keyConnectionStatuses +
                                                        (activeKeyId to KeyConnectionStatus(result.message, true, label = "Đã xác minh"))
                                                } else {
                                                    status = result.message
                                                    statusOk = true
                                                }
                                            }
                                            is ConnectionValidation.Failure -> {
                                                if (activeKeyId != null) {
                                                    keyConnectionStatuses = keyConnectionStatuses +
                                                        (activeKeyId to KeyConnectionStatus(result.message, false, result.providerMessage, result.label))
                                                } else {
                                                    status = result.message
                                                    statusOk = false
                                                    statusProviderMessage = result.providerMessage
                                                }
                                            }
                                        }
                                        isValidating = false
                                    }
                                },
                            )
                        }
                    }
                    // ── 3. Runtime Updates Card (per-tab: only the viewed agent's updates) ──
                    item {
                        AgentUpdateBlock(
                            state = state,
                            viewedAgent = viewedAgent,
                            onCheck = onCheckAgentUpdates,
                            onUpdate = onUpdateAgent,
                            onCancelUpdate = onCancelAgentUpdate,
                        )
                    }
                    // ── 4. Subtle Footer ──
                    item {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp, bottom = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                "API key được mã hóa an toàn trên Android · Terminal dùng được ở mọi dự án",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp,
                            )
                        }
                    }
        }
    }
}


@Composable
private fun AgentAntigravityCard(
    state: AppUiState,
    code: String,
    onCode: (String) -> Unit,
    onStartLogin: () -> Unit,
    onSubmitCode: () -> Unit,
    onLogout: () -> Unit,
    onRefreshModels: () -> Unit,
    onOpenModelSheet: () -> Unit,
    onSetEffort: (String) -> Unit,
    onTest: () -> Unit,
    onStartAddAccount: () -> Unit = {},
    onSwitchAccount: (String) -> Unit = {},
    onRemoveAccount: (String) -> Unit = {},
    onToggleAutoRoundRobin: (Boolean) -> Unit = {},
    onToggleGeminiApiMode: (Boolean) -> Unit = {},
    onSaveGeminiApiKey: (String) -> Unit = {},
    onClearGeminiApiKey: () -> Unit = {},
    onSetGeminiApiModel: (String) -> Unit = {},
) {
    val clipboard = LocalClipboardManager.current
    val auth = state.antigravityAuth
    var submittingCode by remember { mutableStateOf(false) }
    LaunchedEffect(code) { submittingCode = false }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(AstryxRadiusContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GeminiApiModeSection(
                enabled = state.geminiApiMode,
                keySaved = state.geminiApiKeySaved,
                model = state.geminiApiModel,
                onToggle = onToggleGeminiApiMode,
                onSaveKey = onSaveGeminiApiKey,
                onClearKey = onClearGeminiApiKey,
                onSetModel = onSetGeminiApiModel,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            Text("Tài khoản Google", fontSize = 20.sp, fontWeight = FontWeight.Bold)

            // Multiple Connected Google Accounts List
            if (auth.accounts.isNotEmpty()) {
                Text(
                    "Tài khoản Google đã kết nối (${auth.accounts.size})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    auth.accounts.forEach { account ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (account.isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(
                                1.dp,
                                if (account.isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .background(
                                                if (account.isActive) PocketOrange.copy(alpha = 0.15f)
                                                else MaterialTheme.colorScheme.surfaceVariant,
                                                CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (account.isActive) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Tài khoản đang hoạt động",
                                                tint = PocketOrange,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f), CircleShape),
                                            )
                                        }
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            account.email,
                                            fontSize = 13.sp,
                                            fontWeight = if (account.isActive) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.clickable { clipboard.setText(AnnotatedString(account.email)) },
                                        )
                                        if (account.isQuotaExhausted) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                                modifier = Modifier.padding(top = 2.dp),
                                            ) {
                                                Text(
                                                    "Đã chạm giới hạn lượt",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.error,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (!account.isActive) {
                                        TextButton(
                                            onClick = { onSwitchAccount(account.email) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        ) {
                                            Text("Dùng", fontSize = 11.sp, color = PocketOrange)
                                        }
                                    }
                                    IconButton(
                                        onClick = { onRemoveAccount(account.email) },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Xóa tài khoản",
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Tự xoay vòng tài khoản", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Tự chuyển sang tài khoản Google tiếp theo khi hết hạn mức",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = auth.autoRoundRobin,
                            onCheckedChange = onToggleAutoRoundRobin,
                        )
                    }
                }
            } else {
                // Fallback Single Account Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(PocketOrange.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                            .border(1.dp, PocketOrange.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("G", color = PocketOrange, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        val email = auth.accountEmail
                        Text(
                            email ?: if (auth.status == AntigravityAuthStatus.SIGNED_IN) "Đã kết nối" else "Chưa đăng nhập",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = email?.let { Modifier.clickable { clipboard.setText(AnnotatedString(it)) } } ?: Modifier,
                        )
                        Text(
                            if (auth.status == AntigravityAuthStatus.SIGNED_IN) "Đã kết nối với Google" else "Cần cho Antigravity",
                            fontSize = 11.sp,
                            color = if (auth.status == AntigravityAuthStatus.SIGNED_IN) PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (auth.status == AntigravityAuthStatus.SIGNED_IN) {
                        Box(
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable { onLogout() }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "Ngắt kết nối",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Issue 12: the auth message always shows when not signed
            // in. It used to be dropped here, so failures were silent
            // and a stuck attempt was only a bare progress bar.
            if (auth.status != AntigravityAuthStatus.SIGNED_IN) {
                auth.message?.takeIf { it.isNotBlank() }?.let { message ->
                    Text(
                        message,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = if (auth.status == AntigravityAuthStatus.ERROR) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Authentication actions. Issue 12: a Sign in button is
            // always visible while not signed in, even mid-attempt, so
            // the user can always start again in place.
            when (auth.status) {
                AntigravityAuthStatus.STARTING, AntigravityAuthStatus.COMPLETING -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Button(
                        onClick = onStartLogin,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Đăng nhập", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
                AntigravityAuthStatus.AWAITING_CODE -> {
                    auth.authorizationUrl?.let { url ->
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(url)) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Sao chép URL", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedTextField(
                        value = code,
                        onValueChange = onCode,
                        label = { Text("Mã xác thực dùng 1 lần") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Button(
                        onClick = {
                            if (!submittingCode) {
                                submittingCode = true
                                onSubmitCode()
                            }
                        },
                        enabled = code.isNotBlank() && !submittingCode,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        if (submittingCode) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Đang đăng nhập…", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        } else {
                            Text("Gửi", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = onStartLogin,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Đăng nhập", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
                AntigravityAuthStatus.SIGNED_OUT, AntigravityAuthStatus.ERROR -> {
                    Button(
                        onClick = onStartLogin,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Đăng nhập", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
                AntigravityAuthStatus.SIGNED_IN -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onStartAddAccount,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Thêm tài khoản", fontSize = 12.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onLogout,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Đăng xuất", fontSize = 12.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            if (auth.status == AntigravityAuthStatus.SIGNED_IN) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                // Active Intelligence Model Tile
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Mô hình đang hoạt động",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable(enabled = !state.antigravityModelsLoading) { onRefreshModels() }
                                .padding(start = 6.dp, top = 2.dp, bottom = 2.dp),
                        ) {
                            if (state.antigravityModelsLoading) {
                                CircularProgressIndicator(Modifier.size(11.dp), strokeWidth = 1.4.dp)
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                "Đồng bộ",
                                fontSize = 11.sp,
                                color = PocketOrange,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenModelSheet() },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(PocketOrange.copy(alpha = 0.12f), RoundedCornerShape(9.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = PocketOrange,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                val currentModel = state.antigravityModel.ifBlank { "Chọn mô hình" }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        formatAntigravityModelName(currentModel),
                                        modifier = Modifier.weight(1f),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    currentModel,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                contentDescription = "Chọn mô hình",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                // Reasoning Depth (Effort) Segmented Capsule
                Column(modifier = Modifier.fillMaxWidth()) {
                    val effortCaption = when (state.antigravityEffort) {
                        "low" -> "Phản hồi nhanh · suy luận nhẹ"
                        "medium" -> "Cân bằng tốc độ & logic"
                        "high" -> "Độ sâu suy luận tối đa"
                        else -> "Cân bằng tốc độ & logic"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Độ sâu suy luận",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            effortCaption,
                            fontSize = 11.sp,
                            color = PocketOrange,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            listOf("low", "medium", "high").forEach { effort ->
                                val isSelected = state.antigravityEffort == effort
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSelected) PocketOrange else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSetEffort(effort) },
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            effort.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.ROOT) else it.toString() },
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (auth.status == AntigravityAuthStatus.SIGNED_IN) {
                OutlinedButton(
                    onClick = onTest,
                    enabled = state.apiPingStatus != ApiPingStatus.PINGING,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.7f)),
                ) {
                    if (state.apiPingStatus == ApiPingStatus.PINGING) {
                        CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 1.8.dp, color = PocketOrange)
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Default.Refresh, null, Modifier.size(16.dp), tint = PocketOrange)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        if (state.apiPingStatus == ApiPingStatus.PINGING) "Đang kiểm tra kết nối…" else "Kiểm tra kết nối",
                        color = PocketOrange,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                state.apiPingMessage?.takeIf { state.apiPingStatus != ApiPingStatus.IDLE }?.let { message ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (state.apiPingStatus == ApiPingStatus.FAILED) Icons.Default.Warning else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (state.apiPingStatus == ApiPingStatus.FAILED) MaterialTheme.colorScheme.error else PocketOrange,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            message,
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                            color = if (state.apiPingStatus == ApiPingStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Text(
                "Tự duyệt lệnh · Chạy trong môi trường Linux riêng",
                fontSize = 10.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GeminiApiModeSection(
    enabled: Boolean,
    keySaved: Boolean,
    model: String,
    onToggle: (Boolean) -> Unit,
    onSaveKey: (String) -> Unit,
    onClearKey: () -> Unit,
    onSetModel: (String) -> Unit,
) {
    val context = LocalContext.current
    var keyInput by remember { mutableStateOf("") }
    var modelMenuOpen by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text("Dùng Gemini API", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Dùng API key Gemini riêng thay cho đăng nhập Google",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = enabled, onCheckedChange = onToggle)
            }
            if (enabled) {
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    label = { Text(if (keySaved) "Thay thế API Key" else "Gemini API Key") },
                    placeholder = { Text("Dán API key vào đây") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://aistudio.google.com/apikey"),
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Lấy key", fontSize = 12.sp, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            onSaveKey(keyInput)
                            keyInput = ""
                        },
                        enabled = keyInput.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Lưu", fontSize = 12.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (keySaved) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = PocketOrange,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            "Đã lưu API key trên thiết bị này",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onClearKey,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text("Gỡ bỏ", fontSize = 11.sp, maxLines = 1)
                        }
                    }
                } else {
                    Text(
                        "Lưu API key để bật chế độ Gemini API",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Text(
                    "Mô hình",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ExposedDropdownMenuBox(
                    expanded = modelMenuOpen,
                    onExpandedChange = { modelMenuOpen = !modelMenuOpen },
                ) {
                    OutlinedTextField(
                        value = GEMINI_API_MODELS.firstOrNull { it.first == model }?.second ?: model,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelMenuOpen) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                    AnimatedExposedDropdownMenu(
                        expanded = modelMenuOpen,
                        onDismissRequest = { modelMenuOpen = false },
                    ) {
                        GEMINI_API_MODELS.forEach { (id, label) ->
                            DropdownMenuItem(
                                text = { Text(label, fontSize = 13.sp) },
                                onClick = {
                                    onSetModel(id)
                                    modelMenuOpen = false
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgentProviderCard(
    state: AppUiState,
    selectedKind: ProviderKind,
    baseUrl: String,
    model: String,
    dshApi: String,
    openRouterProviderOrder: String,
    openRouterAllowFallbacks: Boolean,
    customHeaders: String = "",
    onCustomHeaders: (String) -> Unit = {},
    apiKey: String,
    models: List<DiscoveredModel>,
    isDiscovering: Boolean,
    isValidating: Boolean,
    status: String?,
    statusOk: Boolean,
    statusProviderMessage: String?,
    keyConnectionStatuses: Map<String, KeyConnectionStatus>,
    savedKeys: List<ApiKeyInfo>,
    newKeyName: String,
    newApiKey: String,
    newKeyVisible: Boolean,
    onProvider: (ProviderKind) -> Unit,
    onBaseUrl: (String) -> Unit,
    onModel: (String) -> Unit,
    onDshApi: (String) -> Unit,
    onOpenRouterProviderOrder: (String) -> Unit,
    onOpenRouterAllowFallbacks: (Boolean) -> Unit,
    onNewKeyName: (String) -> Unit,
    onNewApiKey: (String) -> Unit,
    onToggleNewKey: () -> Unit,
    onAddKey: () -> Unit,
    onActivateKey: (String) -> Unit,
    onRemoveKey: (String) -> Unit,
    onOpenModelSheet: () -> Unit,
    onDiscover: () -> Unit,
    onValidate: () -> Unit,
) {
    val visibleKinds = remember(state.agentKind) { providersForAgent(state.agentKind) }
    var connectionExpanded by rememberSaveable(selectedKind) { mutableStateOf(false) }
    // Keep this state across provider changes so selecting Custom API can
    // immediately reveal its required setup instead of resetting on recomposition.
    var endpointExpanded by rememberSaveable(state.agentKind) { mutableStateOf(false) }
    var keysExpanded by rememberSaveable(state.agentKind, selectedKind) { mutableStateOf(false) }
    var addKeyExpanded by rememberSaveable(savedKeys.isEmpty()) { mutableStateOf(savedKeys.isEmpty()) }
    val activeKey = savedKeys.firstOrNull { it.isActive }
    val activeKeyStatus = activeKey?.let { keyConnectionStatuses[it.id] }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(AstryxRadiusContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
        ) {
            Text("Nhà cung cấp AI", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))

            PremiumSummaryRow(
                icon = Icons.Default.Link,
                title = selectedKind.title,
                subtitle = selectedKind.subtitle,
                expanded = connectionExpanded,
                onClick = { connectionExpanded = !connectionExpanded },
            )

            AnimatedVisibility(connectionExpanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f),
                    ) {
                        Column {
                            visibleKinds.forEachIndexed { index, kind ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onProvider(kind)
                                            connectionExpanded = false
                                            endpointExpanded = kind == ProviderKind.CUSTOM
                                        }
                                        .padding(horizontal = 13.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(kind.title, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                        Text(kind.subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    AgentSelectionDot(selectedKind == kind)
                                }
                                if (index != visibleKinds.lastIndex) {
                                    HorizontalDivider(Modifier.padding(start = 13.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                }
                            }
                        }
                    }

                }
            }

            if (selectedKind != ProviderKind.CLAUDE) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                PremiumSummaryRow(
                    icon = Icons.Default.Info,
                    title = if (selectedKind == ProviderKind.CUSTOM) "Cài đặt API tùy chỉnh" else "Endpoint & giao thức",
                    subtitle = buildString {
                        append(baseUrl.ifBlank { "Cần nhập Base URL" })
                        if (state.agentKind == AgentKind.DEEPSEEK_HARNESS && selectedKind in DSH_PROTOCOL_PROVIDERS) {
                            append(" · ")
                            append(if (selectedKind.fixedProtocol) defaultDshApiForProvider(selectedKind) else dshApi)
                        }
                    },
                    expanded = endpointExpanded,
                    onClick = { endpointExpanded = !endpointExpanded },
                )

                AnimatedVisibility(endpointExpanded) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (selectedKind == ProviderKind.CUSTOM) {
                            Text(
                                "Nhập địa chỉ cổng API, sau đó thêm API key.",
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedTextField(
                            value = baseUrl,
                            onValueChange = { if (!selectedKind.fixedBaseUrl) onBaseUrl(it) },
                            label = { Text("Base URL") },
                            supportingText = if (selectedKind.fixedBaseUrl) ({ Text("Cố định bởi ${selectedKind.title}") }) else null,
                            readOnly = selectedKind.fixedBaseUrl,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        )
                        OutlinedTextField(
                            value = customHeaders,
                            onValueChange = onCustomHeaders,
                            label = { Text("Tiêu đề tùy chỉnh (Headers)") },
                            placeholder = { Text("X-Custom-Header: value") },
                            supportingText = {
                                Text("Tùy chọn. Mỗi dòng 1 cặp Ten: gia_tri gửi kèm mỗi yêu cầu.")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            minLines = 1,
                            maxLines = 4,
                        )
                        if (selectedKind == ProviderKind.LLM_ROUTER) {
                            OutlinedTextField(
                                value = openRouterProviderOrder,
                                onValueChange = onOpenRouterProviderOrder,
                                label = { Text("Thứ tự nhà cung cấp") },
                                placeholder = { Text("exacto, together") },
                                supportingText = {
                                    Text("Danh sách nhà cung cấp OpenRouter (tùy chọn), cách nhau bằng dấu phẩy.")
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Cho phép nhà cung cấp dự phòng", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text(
                                        "Tắt để chỉ dùng các nhà cung cấp liệt kê ở trên.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = openRouterAllowFallbacks,
                                    onCheckedChange = onOpenRouterAllowFallbacks,
                                    enabled = openRouterProviderOrder.isNotBlank(),
                                )
                            }
                        }
                        // v3.5.11: same picker fix as setup. Custom API
                        // shows the gateway protocol picker on every agent.
                        if ((selectedKind == ProviderKind.CUSTOM || (state.agentKind == AgentKind.DEEPSEEK_HARNESS && selectedKind in DSH_PROTOCOL_PROVIDERS)) && !selectedKind.fixedProtocol) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text("Giao thức cổng API", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(5.dp))
                                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)) {
                                    Column {
                                        listOf("anthropic-messages", "openai-completions", "openai-responses").forEach { option ->
                                            Row(
                                                Modifier.fillMaxWidth().clickable { onDshApi(option) }.padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(option, Modifier.weight(1f), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                                AgentSelectionDot(dshApi == option)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Mô hình & quyền truy cập", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(
                        if (isDiscovering) "Đang quét…" else if (models.isEmpty()) "Quét danh sách mô hình" else "${models.size} mô hình",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PocketOrange,
                        modifier = Modifier.clickable(enabled = !isDiscovering, onClick = onDiscover).padding(6.dp),
                    )
                }

                PremiumSummaryRow(
                    icon = Icons.Default.AutoAwesome,
                    title = "Mô hình AI",
                    subtitle = model.ifBlank { "Chọn hoặc nhập ID mô hình" },
                    expanded = false,
                    onClick = onOpenModelSheet,
                )
            } else {
                Text(
                    "Chạy `claude setup-token` trên máy tính đã đăng nhập Claude, sau đó dán token vào đây.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }

            if (status != null) {
                Column(modifier = Modifier.padding(start = 48.dp, end = 8.dp, bottom = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (statusOk) Icons.Default.Info else Icons.Default.Warning, null, tint = if (statusOk) PocketOrange else MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(status, fontSize = 10.sp, lineHeight = 14.sp, color = if (statusOk) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                    }
                    statusProviderMessage?.let { providerMessage ->
                        Text("Nhà cung cấp: $providerMessage", fontSize = 10.sp, lineHeight = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 21.dp, top = 4.dp))
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            PremiumSummaryRow(
                icon = Icons.Default.Key,
                title = if (selectedKind == ProviderKind.CLAUDE) "Token đăng ký" else "Thông tin xác thực",
                subtitle = buildString {
                    append(activeKey?.name ?: if (selectedKind == ProviderKind.CLAUDE) "Chưa lưu token đăng ký" else "Chưa lưu API key")
                    if (activeKey != null) append(" · Đang dùng")
                    activeKeyStatus?.let {
                        append(" · ")
                        append(when (it.successful) { true -> "Đã xác minh"; false -> it.label; null -> "Đang kiểm tra" })
                    }
                },
                positive = activeKeyStatus?.successful == true,
                error = activeKeyStatus?.successful == false,
                expanded = keysExpanded,
                onClick = { keysExpanded = !keysExpanded },
            )

            activeKeyStatus?.let { keyStatus ->
                if (!keysExpanded) {
                    Text(
                        keyStatus.message,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        color = when (keyStatus.successful) {
                            true -> PocketOrange
                            false -> MaterialTheme.colorScheme.error
                            null -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(start = 48.dp, end = 8.dp, bottom = 8.dp),
                    )
                    keyStatus.providerMessage?.let { providerMessage ->
                        Text(
                            "Nhà cung cấp: $providerMessage",
                            fontSize = 10.sp,
                            lineHeight = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 48.dp, end = 8.dp, bottom = 8.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(keysExpanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (selectedKind == ProviderKind.CLAUDE) "Token đã lưu (${savedKeys.size})" else "Key đã lưu (${savedKeys.size})", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        Text(
                            if (addKeyExpanded) "Huỷ" else "+ Thêm key",
                            fontSize = 11.sp,
                            color = PocketOrange,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { addKeyExpanded = !addKeyExpanded }.padding(6.dp),
                        )
                    }
                    savedKeys.forEach { key ->
                        val keyStatus = keyConnectionStatuses[key.id]
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)) {
                            Column {
                                Row(
                                    Modifier.fillMaxWidth().clickable { onActivateKey(key.id) }.padding(start = 12.dp, top = 7.dp, bottom = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(key.name, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                        Text(if (key.isActive) "Đang hoạt động" else "Chạm để kích hoạt", fontSize = 10.sp, color = if (key.isActive) PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    AgentSelectionDot(key.isActive)
                                    IconButton(onClick = { onRemoveKey(key.id) }) {
                                        Icon(Icons.Default.DeleteSweep, "Xóa", Modifier.size(17.dp))
                                    }
                                }
                                keyStatus?.let {
                                    Row(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (it.successful == null) CircularProgressIndicator(Modifier.size(13.dp), strokeWidth = 1.5.dp)
                                        else Icon(if (it.successful) Icons.Default.CheckCircle else Icons.Default.Warning, null, tint = if (it.successful) PocketOrange else MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(7.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(it.message, fontSize = 10.sp, lineHeight = 14.sp, color = if (it.successful == false) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                                            it.providerMessage?.let { providerMessage ->
                                                Text("Nhà cung cấp: $providerMessage", fontSize = 10.sp, lineHeight = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(addKeyExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newKeyName,
                                onValueChange = { input ->
                                    if ((input.startsWith("sk-") || input.startsWith("ant-") || input.length > 30) && !input.contains(" ") && newApiKey.isBlank()) {
                                        onNewApiKey(input.trim())
                                        onNewKeyName("${selectedKind.title} Key")
                                    } else onNewKeyName(input)
                                },
                                label = { Text(if (selectedKind == ProviderKind.CLAUDE) "Tên token" else "Tên key") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                            )
                            OutlinedTextField(
                                value = newApiKey,
                                onValueChange = onNewApiKey,
                                label = { Text(if (selectedKind == ProviderKind.CLAUDE) "Token cài đặt Claude" else "API Key") },
                                singleLine = true,
                                visualTransformation = if (newKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = { IconButton(onClick = onToggleNewKey) { Icon(if (newKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility, "Ẩn/hiện") } },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                            )
                            Button(
                                onClick = { onAddKey(); addKeyExpanded = false },
                                enabled = newKeyName.isNotBlank() && newApiKey.isNotBlank(),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                            ) { Text(if (selectedKind == ProviderKind.CLAUDE) "Lưu token" else "Lưu key", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onValidate,
                enabled = apiKey.isNotBlank() && !isDiscovering && !isValidating &&
                    (selectedKind == ProviderKind.CLAUDE || (baseUrl.isNotBlank() && model.isNotBlank())),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.7f)),
            ) {
                if (isValidating) {
                    CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 1.8.dp, color = PocketOrange)
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(if (selectedKind == ProviderKind.CLAUDE) Icons.Default.Check else Icons.Default.Refresh, null, Modifier.size(16.dp), tint = PocketOrange)
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    when {
                        isValidating && selectedKind == ProviderKind.CLAUDE -> "Đang lưu token…"
                        isValidating -> "Đang kiểm tra kết nối…"
                        selectedKind == ProviderKind.CLAUDE -> "Lưu token đăng ký"
                        else -> "Kiểm tra kết nối"
                    },
                    color = PocketOrange,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PremiumSummaryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    positive: Boolean = false,
    error: Boolean = false,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(38.dp).background(PocketOrange.copy(alpha = 0.10f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = PocketOrange, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(
                subtitle,
                fontSize = 11.sp,
                color = when {
                    error -> MaterialTheme.colorScheme.error
                    positive -> PocketOrange
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                // Medium: the subtitle stayed capped at 2 lines even when
                // the row was expanded — the full message was unreachable.
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = if (expanded) "Thu gọn" else "Mở rộng",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Bring-your-own-API configuration card for the Custom agent.
 *
 * No binary install, no runtime updates — the user plugs in their own
 * OpenAI-compatible or Claude-compatible endpoint (base URL + API key + model)
 * and the Custom agent chats directly via that API.
 */
/**
 * Codex CLI configuration card. Same save pattern as the Custom card: base
 * URL + API key + model saved directly, with no provider-validation round
 * trip (an Anthropic-style ping would fail against an OpenAI endpoint).
 * Base URL and model are optional: blank means the OpenAI default and the
 * Codex default respectively. Install / update live in the generic
 * not-installed card and the per-tab Runtime updates block.
 */
@Composable
private fun AgentCodexCard(
    state: AppUiState,
    onSaveProvider: (ProviderProfile, String) -> Unit,
    getSavedApiKey: (ProviderKind) -> String,
) {
    val currentProfile = state.provider.takeIf { it.kind == ProviderKind.OPENAI }
    var model by rememberSaveable { mutableStateOf(currentProfile?.model.orEmpty()) }
    var apiKey by remember { mutableStateOf(getSavedApiKey(ProviderKind.OPENAI)) }
    var keyVisible by rememberSaveable { mutableStateOf(false) }
    var savedTick by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Codex CLI", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
            "OpenAI Codex CLI — lập trình tự động bằng OpenAI API key, cài qua npm trong Linux.",
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it; savedTick = false; saveError = null },
            label = { Text("API Key") },
            singleLine = true,
            visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { keyVisible = !keyVisible }) {
                    Icon(
                        if (keyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (keyVisible) "Ẩn key" else "Hiện key",
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        )
        OutlinedTextField(
            value = model,
            onValueChange = { model = it; savedTick = false },
            label = { Text("Mô hình (tùy chọn)") },
            placeholder = { Text("gpt-6.2-sol (để trống = mặc định Codex)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        )

        Button(
            onClick = {
                val profile = ProviderProfile(
                    kind = ProviderKind.OPENAI,
                    model = model.trim(),
                    dshApi = "openai-completions",
                )
                if (apiKey.isNotBlank()) {
                    // Medium: "Đã lưu" used to show unconditionally, even if
                    // the Keystore write threw. The tick now reflects the
                    // actual save outcome; a failure shows its reason.
                    val result = runCatching { onSaveProvider(profile, apiKey.trim()) }
                    savedTick = result.isSuccess
                    saveError = result.exceptionOrNull()?.let { it.message ?: "Không thể lưu API Key" }
                }
            },
            enabled = apiKey.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        ) {
            if (savedTick) {
                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(if (savedTick) "Đã lưu" else "Lưu", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
        saveError?.let {
            Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
        }

        Text(
            "API key được mã hóa an toàn trên Android và truyền qua biến môi trường cho Codex.",
            fontSize = 11.sp,
            lineHeight = 15.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        )
    }
}

@Composable
private fun AgentCustomCard(
    state: AppUiState,
    onSaveProvider: (ProviderProfile, String) -> Unit,
    getSavedApiKey: (ProviderKind) -> String,
) {
    val currentProfile = state.provider.takeIf { it.kind == ProviderKind.CUSTOM }
    var apiType by rememberSaveable {
        mutableStateOf(
            when (currentProfile?.dshApi) {
                "anthropic-messages" -> "anthropic-messages"
                else -> "openai-completions"
            }
        )
    }
    var baseUrl by rememberSaveable { mutableStateOf(currentProfile?.baseUrl.orEmpty()) }
    var model by rememberSaveable { mutableStateOf(currentProfile?.model.orEmpty()) }
    var apiKey by remember { mutableStateOf(getSavedApiKey(ProviderKind.CUSTOM)) }
    var keyVisible by rememberSaveable { mutableStateOf(false) }
    var savedTick by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("API riêng của bạn", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
            "Dùng 14 model Kilo Free (không cần API key) hoặc gắn API key riêng của bất kỳ nhà cung cấp nào.",
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // 1-tap Kilo Free preset (keyless, 14 live free models)
        val kiloModels = remember {
            listOf(
                "kilo-auto/free" to "Kilo Auto Free",
                "openrouter/free" to "OpenRouter Free",
                "nvidia/nemotron-3.5-super-vl:free" to "Nemotron 3.5 Super VL",
                "nvidia/nemotron-3.5-lightning:free" to "Nemotron 3.5 Lightning",
                "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning:free" to "Nemotron 3 Nano Omni 30B",
                "prime-intellect/intellect-4:free" to "Intellect 4",
                "upstage/solar-mini-4-5-free" to "Solar Mini 4.5",
                "recursive/flint-v1.1:free" to "Recursive Flint v1.1",
                "~recursive/flint-latest:free" to "Recursive Flint Latest",
                "scaledown/toolcall:free" to "ScaleDown ToolCall",
                "liquid/lfm-3-1.7b:free" to "Liquid LFM 3 1.7B",
                "particle-ai/particle-1:free" to "Particle 1",
                "reflection/beam-contributor" to "Beam Contributor",
                "stealth/glyph-cluster" to "Glyph Cluster",
            )
        }
        var showKiloPicker by rememberSaveable { mutableStateOf(false) }
        OutlinedButton(
            onClick = {
                apiType = "openai-completions"
                baseUrl = "https://api.kilo.ai/api/gateway"
                apiKey = ""
                if (model.isBlank()) model = "kilo-auto/free"
                savedTick = false
                saveError = null
                showKiloPicker = !showKiloPicker
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.6f)),
        ) {
            Text(
                "Chọn nhanh Kilo Free (14 model · không cần key)",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = PocketOrange,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showKiloPicker) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    kiloModels.forEach { (id, label) ->
                        val selected = model == id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    apiType = "openai-completions"
                                    baseUrl = "https://api.kilo.ai/api/gateway"
                                    apiKey = ""
                                    model = id
                                    savedTick = false
                                    saveError = null
                                    showKiloPicker = false
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                label,
                                modifier = Modifier.weight(1f),
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) PocketOrange else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                "MIỄN PHÍ",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = PocketOrange,
                            )
                        }
                    }
                }
            }
        }

        // API type selector
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    "openai-completions" to "Chuẩn OpenAI",
                    "anthropic-messages" to "Chuẩn Claude",
                ).forEach { (value, label) ->
                    val selected = apiType == value
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (selected) PocketOrange.copy(alpha = 0.16f) else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, PocketOrange.copy(alpha = 0.5f)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { apiType = value },
                    ) {
                        Text(
                            label,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            label = { Text("Base URL") },
            placeholder = {
                Text(
                    if (apiType == "anthropic-messages") "https://api.anthropic.com"
                    else "https://api.openai.com/v1"
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        )
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it; savedTick = false; saveError = null },
            label = { Text("API Key (để trống nếu dùng Kilo Free / local)") },
            singleLine = true,
            visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { keyVisible = !keyVisible }) {
                    Icon(
                        if (keyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (keyVisible) "Ẩn key" else "Hiện key",
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        )
        OutlinedTextField(
            value = model,
            onValueChange = { model = it; savedTick = false; saveError = null },
            label = { Text("Mô hình") },
            placeholder = {
                Text(
                    if (apiType == "anthropic-messages") "claude-sonnet-4-6"
                    else "kilo-auto/free"
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        )

        val isKeylessEndpoint = baseUrl.contains("api.kilo.ai", ignoreCase = true) ||
            baseUrl.contains("localhost", ignoreCase = true) ||
            baseUrl.contains("127.0.0.1")
        Button(
            onClick = {
                val cleanUrl = baseUrl.trim().trimEnd('/')
                val isKilo = cleanUrl.contains("api.kilo.ai", ignoreCase = true)
                val profile = ProviderProfile(
                    kind = if (isKilo) ProviderKind.KILO_FREE else ProviderKind.CUSTOM,
                    baseUrl = cleanUrl,
                    model = model.trim(),
                    dshApi = apiType,
                    hasSecret = isKilo || isKeylessEndpoint || apiKey.isNotBlank(),
                )
                val result = runCatching { onSaveProvider(profile, if (isKilo) "" else apiKey.trim()) }
                savedTick = result.isSuccess
                saveError = result.exceptionOrNull()?.let { it.message ?: "Không thể lưu cấu hình API" }
            },
            enabled = baseUrl.isNotBlank() && model.isNotBlank() && (isKeylessEndpoint || apiKey.isNotBlank()),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        ) {
            if (savedTick) {
                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(if (savedTick) "Đã lưu" else "Lưu cấu hình", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
        saveError?.let {
            Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
        }

        Text(
            "Chat trực tiếp qua API riêng. Để sửa tệp/chạy lệnh, cài thêm Claude Code hoặc DeepSeek.",
            fontSize = 11.sp,
            lineHeight = 15.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        )
    }
}

/**
 * Compact Runtime Updates Card.
 */
@Composable
private fun AgentUpdateBlock(
    state: AppUiState,
    viewedAgent: AgentKind,
    onCheck: () -> Unit,
    onUpdate: (AgentKind) -> Unit,
    onCancelUpdate: (AgentKind) -> Unit = {},
) {
    // Each tab shows ONLY its own agent's update checker — never another agent's.
    val update = state.agentUpdates[viewedAgent]
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // The ViewModel silently ignores a check while a task runs, so
            // the button is disabled then — and, unlike before, it now
            // LOOKS disabled and says why instead of looking clickable.
            val canCheck = !state.agentUpdatesChecking && state.agentUpdating == null && state.agentInstalling == null && !state.isRunning
            Column(Modifier.weight(1f)) {
                Text("Cập nhật môi trường", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                // Never claim "up to date" without a check: agents that are not
                // installed, or were never checked, used to show that same text,
                // so Check updates looked like it did nothing.
                val isInstalled = viewedAgent == AgentKind.CUSTOM ||
                    viewedAgent == state.agentKind ||
                    state.installedAgentVersions.containsKey(viewedAgent)
                Text(
                    when {
                        viewedAgent == AgentKind.CUSTOM -> "API riêng gọi trực tiếp API của bạn — không cần cập nhật môi trường"
                        update != null -> "Có 1 bản cập nhật mới cho ${viewedAgent.title}"
                        !isInstalled -> "${viewedAgent.title} chưa được cài đặt — cài đặt trước rồi kiểm tra cập nhật"
                        state.agentUpdatesChecking -> state.agentUpdateMessage?.takeIf { it.isNotBlank() } ?: "Đang kiểm tra cập nhật…"
                        state.agentUpdatesCheckError != null -> "Không kiểm tra được cập nhật: ${state.agentUpdatesCheckError}"
                        !canCheck -> "Không thể kiểm tra cập nhật khi đang chạy tác vụ, cài đặt hoặc cập nhật"
                        !state.agentUpdatesChecked -> "Nhấn Kiểm tra cập nhật để xem có phiên bản mới không"
                        else -> "${viewedAgent.title} đã ở bản mới nhất"
                    },
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (viewedAgent != AgentKind.CUSTOM) {
                Row(
                    modifier = Modifier
                        .clickable(enabled = canCheck, onClick = onCheck)
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.agentUpdatesChecking) {
                        CircularProgressIndicator(Modifier.size(13.dp), strokeWidth = 1.6.dp)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = PocketOrange.copy(alpha = if (canCheck) 1f else 0.38f), modifier = Modifier.size(14.dp))
                    }
                    Spacer(Modifier.width(5.dp))
                    Text("Kiểm tra cập nhật", color = PocketOrange.copy(alpha = if (canCheck) 1f else 0.38f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (update != null) {
            val agent = viewedAgent
            val updating = state.agentUpdating == agent
            val downloaded = state.agentUpdateDownloadedBytes
            val total = state.agentUpdateTotalBytes
            val fraction = if (updating && downloaded != null && total != null && total > 0L) {
                (downloaded.toFloat() / total).coerceIn(0f, 1f)
            } else state.agentUpdateProgress.coerceIn(0f, 1f)

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PocketOrange.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, PocketOrange.copy(alpha = 0.28f)),
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(agent.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("v${update.installedVersion} → v${update.latestVersion}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("CẬP NHẬT", color = PocketOrange, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    if (updating) {
                        DownloadProgressCard(
                            message = state.agentUpdateMessage ?: "Đang cập nhật ${agent.title}…",
                            fraction = state.agentUpdateProgress,
                            downloadedBytes = state.agentUpdateDownloadedBytes,
                            totalBytes = state.agentUpdateTotalBytes,
                            bytesPerSecond = state.agentUpdateBytesPerSecond,
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { onCancelUpdate(agent) }) {
                                Text("Huỷ cập nhật", color = MaterialTheme.colorScheme.error, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    } else {
                        if (state.agentUpdateFailedKind == agent) {
                            Text(
                                state.agentUpdateMessage ?: "Cập nhật thất bại. Nhấn Thử lại.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Button(
                            onClick = { onUpdate(agent) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = state.agentUpdating == null && state.agentInstalling == null,
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(if (state.agentUpdateFailedKind == agent) "Thử lại" else "Cập nhật", fontSize = 12.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

private fun formatAgentBytes(bytes: Long): String = when {
    bytes >= 1_048_576L -> "%.1f MB".format(bytes / 1_048_576.0)
    bytes >= 1_024L -> "%.1f KB".format(bytes / 1_024.0)
    else -> "$bytes B"
}

@Composable
private fun AgentSelectionDot(selected: Boolean) {
    Box(
        Modifier.size(22.dp).border(if (selected) 2.dp else 1.5.dp, if (selected) PocketOrange else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.size(10.dp).background(PocketOrange, CircleShape))
    }
}

/** Provides popular default models for providers when discovery hasn't been run or is unavailable. Internal so tests can pin the recommended IDs to verified ones. */
internal fun defaultModelsForProvider(kind: ProviderKind): List<DiscoveredModel> = when (kind) {
    ProviderKind.DEEPSEEK -> listOf(
        DiscoveredModel("deepseek-v4-flash", "DeepSeek-V4 Flash (fast)"),
        DiscoveredModel("deepseek-v4-pro", "DeepSeek-V4 Pro (reasoning)"),
    )
    ProviderKind.OPENCODE_ZEN -> listOf(
        DiscoveredModel(ProviderKind.OPENCODE_ZEN.defaultModel, "OpenCode Zen default"),
    )
    ProviderKind.KILO_FREE -> listOf(
        DiscoveredModel("kilo-auto/free", "Kilo Auto Free"),
        DiscoveredModel("openrouter/free", "OpenRouter Free"),
        DiscoveredModel("nvidia/nemotron-3.5-super-vl:free", "Nemotron 3.5 Super VL (Free)"),
        DiscoveredModel("nvidia/nemotron-3.5-lightning:free", "Nemotron 3.5 Lightning (Free)"),
        DiscoveredModel("nvidia/nemotron-3-nano-omni-30b-a3b-reasoning:free", "Nemotron 3 Nano Reasoning (Free)"),
        DiscoveredModel("prime-intellect/intellect-4:free", "Intellect 4 (Free)"),
        DiscoveredModel("upstage/solar-mini-4-5-free", "Solar Mini 4.5 (Free)"),
        DiscoveredModel("recursive/flint-v1.1:free", "Flint v1.1 (Free)"),
        DiscoveredModel("~recursive/flint-latest:free", "Flint Latest (Free)"),
        DiscoveredModel("scaledown/toolcall:free", "ScaleDown ToolCall (Free)"),
        DiscoveredModel("liquid/lfm-3-1.7b:free", "Liquid LFM 3 1.7B (Free)"),
        DiscoveredModel("particle-ai/particle-1:free", "Particle 1 (Free)"),
        DiscoveredModel("reflection/beam-contributor", "Beam Contributor (Free)"),
        DiscoveredModel("stealth/glyph-cluster", "Glyph Cluster (Free)"),
    )
    ProviderKind.NVIDIA_NIM -> listOf(
        DiscoveredModel("nvidia/llama-3.1-nemotron-70b-instruct", "Nemotron 70B Instruct (flagship)"),
        DiscoveredModel("nvidia/llama-3.1-nemotron-ultra-253b-v1", "Nemotron Ultra 253B"),
        DiscoveredModel("nvidia/llama-3.1-nemotron-nano-8b-v1", "Nemotron Nano 8B (fast)"),
        DiscoveredModel("nvidia/nemotron-4-340b-instruct", "Nemotron-4 340B Instruct"),
        DiscoveredModel("meta/llama-3.3-70b-instruct", "Llama 3.3 70B Instruct"),
        DiscoveredModel("meta/llama-3.1-405b-instruct", "Llama 3.1 405B Instruct"),
        DiscoveredModel("meta/llama-3.1-70b-instruct", "Llama 3.1 70B Instruct"),
        DiscoveredModel("meta/llama-3.1-8b-instruct", "Llama 3.1 8B Instruct (fast)"),
        DiscoveredModel("mistralai/mistral-large-2-instruct", "Mistral Large 2"),
        DiscoveredModel("mistralai/mixtral-8x22b-instruct-v0.1", "Mixtral 8x22B"),
        DiscoveredModel("qwen/qwen2.5-coder-32b-instruct", "Qwen 2.5 Coder 32B"),
        DiscoveredModel("qwen/qwen3-235b-a22b", "Qwen3 235B MoE"),
        DiscoveredModel("deepseek-ai/deepseek-r1", "DeepSeek R1 (reasoning)"),
        DiscoveredModel("deepseek-ai/deepseek-v3.1", "DeepSeek V3.1"),
        DiscoveredModel("google/gemma-3-27b-it", "Gemma 3 27B"),
        DiscoveredModel("microsoft/phi-4", "Phi-4"),
    )
    ProviderKind.ANTHROPIC -> listOf(
        DiscoveredModel("claude-sonnet-4-6", "Claude Sonnet 4.6 (recommended)"),
        DiscoveredModel("claude-opus-4-6", "Claude Opus 4.6 (most capable)"),
        DiscoveredModel("claude-haiku-4-5-20251001", "Claude Haiku 4.5 (fast)"),
    )
    ProviderKind.LLM_ROUTER -> listOf(
        DiscoveredModel("deepseek/deepseek-r1", "DeepSeek R1 (via OpenRouter)"),
        DiscoveredModel("anthropic/claude-sonnet-4.6", "Claude Sonnet 4.6"),
        DiscoveredModel("openai/gpt-4o", "GPT-4o"),
        DiscoveredModel("meta-llama/llama-3.3-70b-instruct", "Llama 3.3 70B"),
    )
    ProviderKind.KIMI -> listOf(
        DiscoveredModel("kimi-k2.6", "Kimi K2.6"),
        DiscoveredModel("kimi-k3", "Kimi K3 (flagship)"),
    )
    else -> if (kind.defaultModel.isNotBlank()) listOf(
        DiscoveredModel(kind.defaultModel, "${kind.title} Default (${kind.defaultModel})")
    ) else emptyList()
}
