package com.codeair.mhe.git.ui

import com.codeair.mhe.ui.AnimatedDropdownMenu
import com.codeair.mhe.ui.ConzyxHeader
import com.codeair.mhe.ui.HeaderMenuItem

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codeair.mhe.git.diff.GitDiffParser
import com.codeair.mhe.git.model.GitBranchInfo
import com.codeair.mhe.git.model.GitCommitInfo
import com.codeair.mhe.git.model.GitFileStatus
import com.codeair.mhe.git.model.GitResetMode
import com.codeair.mhe.git.model.GitStatusInfo
import com.codeair.mhe.git.workflow.WorkflowExecutionState
import com.codeair.mhe.git.workflow.WorkflowStage
import com.codeair.mhe.git.workflow.WorkflowStepStatus
import com.codeair.mhe.network.GitHubIssue
import com.codeair.mhe.network.GitHubPrStats
import com.codeair.mhe.network.GitHubPullRequest
import com.codeair.mhe.network.GitHubRelease
import com.codeair.mhe.network.GitHubRepository
import com.codeair.mhe.network.GitHubWorkflowRun
import com.codeair.mhe.network.PullRequestMergeMethod
import com.codeair.mhe.ui.GitHubAuthStatus
import com.codeair.mhe.ui.coordinators.github.RepoImportPreview
import com.codeair.mhe.ui.relativeTimeFromGithubIso
import com.codeair.mhe.ui.theme.AstryxRadiusContainer
import com.codeair.mhe.ui.theme.PocketGreen
import com.codeair.mhe.ui.theme.PocketOrange
import com.codeair.mhe.workspace.WorkspaceCheckpoint
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

/**
 * GitHub hub: one purpose per screen. HUB is the entry (connected repo,
 * account and status only, plus one row per job). AUTONOMOUS is reached
 * from an issue, so it goes back to ISSUES; every other screen goes
 * back to HUB. Nothing is hidden: every section of the old two-level
 * tab screen lives on exactly one of these.
 */
internal enum class GitHubSubScreen { HUB, REPOSITORIES, STAGING, BRANCHES, COMMITS, CHECKPOINTS, RELEASES, WORKFLOWS, PULL_REQUESTS, ISSUES, AUTONOMOUS }

/** Back goes to the screen the user came from; HUB is the entry. Pure. */
internal fun githubSubScreenParent(sub: GitHubSubScreen): GitHubSubScreen? = when (sub) {
    GitHubSubScreen.HUB -> null
    GitHubSubScreen.AUTONOMOUS -> GitHubSubScreen.ISSUES
    else -> GitHubSubScreen.HUB
}

/** "48 MB, 1,248 files" style size for the import preview (§6.6). */
private fun formatImportSize(bytes: Long): String = when {
    bytes < 1_024 -> "$bytes B"
    bytes < 1_048_576 -> "%.1f KB".format(bytes / 1_024.0)
    bytes < 1_073_741_824 -> "%.1f MB".format(bytes / 1_048_576.0)
    else -> "%.2f GB".format(bytes / 1_073_741_824.0)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GitHubStudioScreen(
    statusInfo: GitStatusInfo,
    branches: List<GitBranchInfo>,
    commits: List<GitCommitInfo>,
    issues: List<GitHubIssue>,
    pullRequests: List<GitHubPullRequest>,
    workflowRuns: List<GitHubWorkflowRun>,
    releases: List<GitHubRelease>,
    workflowState: WorkflowExecutionState,
    connectedRepo: String?,
    rawDiffOutput: String,
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit = {},
    onRefresh: () -> Unit,
    onStageFile: (String) -> Unit,
    onStageAll: () -> Unit,
    onUnstageFile: (String) -> Unit,
    onUnstageAll: () -> Unit,
    onDiscardFile: (String) -> Unit,
    onDiscardAll: () -> Unit,
    onCommit: (message: String, amend: Boolean, signOff: Boolean) -> Unit,
    onCreateBranch: (branch: String) -> Unit,
    onCheckoutBranch: (branch: String) -> Unit,
    onDeleteBranch: (branch: String) -> Unit,
    onMergeBranch: (branch: String) -> Unit,
    onRebaseBranch: (upstream: String) -> Unit,
    onPush: () -> Unit,
    // Prompt semantics: onPush already means "confirmed" to the caller
    // (PocketDevApp passes confirmed=true), so when this is false the
    // Push button asks first and only calls onPush on confirm.
    allowGitPush: Boolean = false,
    onPull: () -> Unit,
    onResetToCommit: (hash: String, mode: GitResetMode) -> Unit,
    onCreateIssue: (title: String, body: String) -> Unit,
    onMergePullRequest: (prNumber: Int, method: PullRequestMergeMethod) -> Unit,
    onStartAutonomousWorkflow: (issue: GitHubIssue) -> Unit,
    // §6.1/§6.5: the real connected account and its real repo list.
    githubLogin: String? = null,
    githubAuthStatus: GitHubAuthStatus = GitHubAuthStatus.DISCONNECTED,
    repositories: List<GitHubRepository> = emptyList(),
    repositoriesLoading: Boolean = false,
    repositoriesMessage: String? = null,
    onRefreshRepositories: () -> Unit = {},
    // §6.4/§6.6: direct GitHub import.
    onImportGitHubRepo: (GitHubRepository, String, Boolean) -> Unit = { _, _, _ -> },
    onFetchRepoBranches: suspend (String) -> List<String> = { emptyList() },
    onFetchRepoPreview: suspend (String, String) -> RepoImportPreview? = { _, _ -> null },
    // §6.12: the real checkpoint list (not the commit log).
    checkpoints: List<WorkspaceCheckpoint> = emptyList(),
    onRestoreCheckpoint: (String) -> Unit = {},
    onCreateCheckpoint: (String) -> Unit = {},
    // §6.13: live diff/checks stats per PR number.
    prStats: Map<Int, GitHubPrStats> = emptyMap(),
    onOpenUrl: (String) -> Unit = {},
) {
    var subScreen by rememberSaveable { mutableStateOf(GitHubSubScreen.HUB) }
    var viewingDiff by rememberSaveable { mutableStateOf(false) }
    var showImport by rememberSaveable { mutableStateOf(false) }
    var importRepo by remember { mutableStateOf<GitHubRepository?>(null) }
    // System back closes the overlay first (diff, then import), else
    // walks the hub chain. The refresh stays the coordinator's single
    // onRefresh; sub-screens only render their slice of the same data.
    BackHandler(enabled = viewingDiff || showImport || subScreen != GitHubSubScreen.HUB) {
        when {
            viewingDiff -> viewingDiff = false
            showImport -> showImport = false
            else -> subScreen = githubSubScreenParent(subScreen) ?: GitHubSubScreen.HUB
        }
    }

    if (viewingDiff) {
        val fileDiffs = remember(rawDiffOutput) { GitDiffParser.parse(rawDiffOutput) }
        GitDiffViewer(
            fileDiffs = fileDiffs,
            onClose = { viewingDiff = false },
            onOpenDrawer = onOpenDrawer,
        )
        return
    }

    if (showImport) {
        DirectGitHubImportScreen(
            repositories = repositories,
            repositoriesLoading = repositoriesLoading,
            repositoriesMessage = repositoriesMessage,
            initialRepo = importRepo,
            onRefreshRepositories = onRefreshRepositories,
            onFetchBranches = onFetchRepoBranches,
            onFetchPreview = onFetchRepoPreview,
            onImport = { repo, branch, linkPushes ->
                showImport = false
                onImportGitHubRepo(repo, branch, linkPushes)
            },
            onBack = { showImport = false },
            onOpenDrawer = onOpenDrawer,
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ConzyxHeader(
                onMenuClick = onOpenDrawer,
                title = when (subScreen) {
                    GitHubSubScreen.HUB -> null
                    GitHubSubScreen.REPOSITORIES -> "Kho lưu trữ"
                    GitHubSubScreen.STAGING -> "Staging"
                    GitHubSubScreen.BRANCHES -> "Nhánh"
                    GitHubSubScreen.COMMITS -> "Commit"
                    GitHubSubScreen.CHECKPOINTS -> "Điểm kiểm tra"
                    GitHubSubScreen.RELEASES -> "Bản phát hành"
                    GitHubSubScreen.WORKFLOWS -> "Quy trình"
                    GitHubSubScreen.PULL_REQUESTS -> "Pull Request"
                    GitHubSubScreen.ISSUES -> "Issue"
                    GitHubSubScreen.AUTONOMOUS -> "Tự động"
                },
                menuItems = listOf(
                    HeaderMenuItem("Xem diff") { viewingDiff = true },
                    HeaderMenuItem("Làm mới") { onRefresh() },
                ),
                onBack = if (subScreen == GitHubSubScreen.HUB) {
                    onBack
                } else {
                    { subScreen = githubSubScreenParent(subScreen) ?: GitHubSubScreen.HUB }
                },
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (!statusInfo.isGitRepo) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Không phải kho git", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Thư mục dự án này chưa có kho git. Hãy clone một kho hoặc chạy git init trong terminal để sử dụng GitHub Studio.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { showImport = true },
                        colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Nhập kho lưu trữ", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                when (subScreen) {
                    GitHubSubScreen.HUB -> GitHubHub(
                        connectedRepo = connectedRepo,
                        githubLogin = githubLogin,
                        githubAuthStatus = githubAuthStatus,
                        statusInfo = statusInfo,
                        openIssueCount = issues.count { it.state == "open" },
                        openPrCount = pullRequests.count { it.state == "open" },
                        workflowRunCount = workflowRuns.size,
                        onOpen = { subScreen = it },
                    )
                    GitHubSubScreen.REPOSITORIES -> Column(Modifier.fillMaxSize()) {
                        ReposSection(
                            repo = connectedRepo,
                            repositories = repositories,
                            repositoriesLoading = repositoriesLoading,
                            repositoriesMessage = repositoriesMessage,
                            onRefreshRepositories = onRefreshRepositories,
                            onImportRepo = { repo -> importRepo = repo; showImport = true },
                            onShowImport = { importRepo = null; showImport = true },
                        )
                    }
                    GitHubSubScreen.STAGING -> Column(Modifier.fillMaxSize()) {
                        StagingTab(
                            statusInfo = statusInfo,
                            onStageFile = onStageFile,
                            onStageAll = onStageAll,
                            onUnstageFile = onUnstageFile,
                            onUnstageAll = onUnstageAll,
                            onDiscardFile = onDiscardFile,
                            onDiscardAll = onDiscardAll,
                            onCommit = onCommit,
                            onViewDiff = { viewingDiff = true },
                        )
                    }
                    GitHubSubScreen.BRANCHES -> Column(Modifier.fillMaxSize()) {
                        BranchesTab(
                            branches = branches,
                            currentBranch = statusInfo.currentBranch,
                            onCreateBranch = onCreateBranch,
                            onCheckoutBranch = onCheckoutBranch,
                            onDeleteBranch = onDeleteBranch,
                            onMergeBranch = onMergeBranch,
                            onRebaseBranch = onRebaseBranch,
                            onPush = onPush,
                            allowGitPush = allowGitPush,
                            onPull = onPull,
                        )
                    }
                    GitHubSubScreen.COMMITS -> Column(Modifier.fillMaxSize()) {
                        CommitsTab(commits = commits, onResetToCommit = onResetToCommit)
                    }
                    GitHubSubScreen.CHECKPOINTS -> Column(Modifier.fillMaxSize()) {
                        CheckpointsTab(
                            checkpoints = checkpoints,
                            onRestoreCheckpoint = onRestoreCheckpoint,
                            onCreateCheckpoint = onCreateCheckpoint,
                        )
                    }
                    GitHubSubScreen.RELEASES -> Column(Modifier.fillMaxSize()) {
                        ReleasesSection(releases)
                    }
                    GitHubSubScreen.WORKFLOWS -> Column(Modifier.fillMaxSize()) {
                        ActionsSection(workflowRuns)
                    }
                    GitHubSubScreen.PULL_REQUESTS -> Column(Modifier.fillMaxSize()) {
                        if (connectedRepo == null) {
                            NoLinkedRepo(onImport = { showImport = true })
                        } else {
                            PullRequestsSection(pullRequests, prStats, onMergePullRequest, onOpenUrl)
                        }
                    }
                    GitHubSubScreen.ISSUES -> Column(Modifier.fillMaxSize()) {
                        if (connectedRepo == null) {
                            NoLinkedRepo(onImport = { showImport = true })
                        } else {
                            IssuesSection(
                                issues = issues,
                                onCreateIssue = onCreateIssue,
                                onOpenAutonomous = { subScreen = GitHubSubScreen.AUTONOMOUS },
                            )
                        }
                    }
                    GitHubSubScreen.AUTONOMOUS -> Column(Modifier.fillMaxSize()) {
                        AutonomousWorkflowTab(
                            issues = issues,
                            workflowState = workflowState,
                            onStartWorkflow = onStartAutonomousWorkflow,
                        )
                    }
                }
            }
        }
    }
}

/** One row that opens a GitHub sub-screen. Short label, chevron, nothing else. */
@Composable
private fun GitHubNavRow(title: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(AstryxRadiusContainer),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * GitHub Hub: connected repo, account and status summary only, then one
 * row per job in the old top-tab / sub-tab order. No refresh of its own:
 * it renders the same slices the coordinator already refreshed.
 */
@Composable
private fun GitHubHub(
    connectedRepo: String?,
    githubLogin: String?,
    githubAuthStatus: GitHubAuthStatus,
    statusInfo: GitStatusInfo,
    openIssueCount: Int,
    openPrCount: Int,
    workflowRunCount: Int,
    onOpen: (GitHubSubScreen) -> Unit,
) {
    val authLabel = when (githubAuthStatus) {
        GitHubAuthStatus.CONNECTED -> "Đã kết nối"
        GitHubAuthStatus.STARTING, GitHubAuthStatus.AWAITING_USER -> "Đang kết nối…"
        GitHubAuthStatus.ERROR -> "Lỗi"
        GitHubAuthStatus.DISCONNECTED -> "Chưa kết nối"
    }
    val changeCount = statusInfo.stagedFiles.size + statusInfo.unstagedFiles.size + statusInfo.untrackedFiles.size
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(connectedRepo ?: "Chưa liên kết kho nào", fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Tài khoản: ${githubLogin ?: "Chưa kết nối"}", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("GitHub: $authLabel", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    Text("Nhánh: ${statusInfo.currentBranch.ifBlank { "Không có nhánh" }}", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("$changeCount tệp đã thay đổi", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    Text("$openIssueCount issue mở · $openPrCount PR mở · $workflowRunCount lượt chạy quy trình", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
        // Old top-tab / sub-tab order: Repos, Staging, Branches,
        // Checkpoints, Commits, Releases, Workflows, Pull requests, Issues.
        item { GitHubNavRow("Kho lưu trữ") { onOpen(GitHubSubScreen.REPOSITORIES) } }
        item { GitHubNavRow("Staging") { onOpen(GitHubSubScreen.STAGING) } }
        item { GitHubNavRow("Nhánh") { onOpen(GitHubSubScreen.BRANCHES) } }
        item { GitHubNavRow("Điểm kiểm tra") { onOpen(GitHubSubScreen.CHECKPOINTS) } }
        item { GitHubNavRow("Commit") { onOpen(GitHubSubScreen.COMMITS) } }
        item { GitHubNavRow("Bản phát hành") { onOpen(GitHubSubScreen.RELEASES) } }
        item { GitHubNavRow("Quy trình") { onOpen(GitHubSubScreen.WORKFLOWS) } }
        item { GitHubNavRow("Pull Request") { onOpen(GitHubSubScreen.PULL_REQUESTS) } }
        item { GitHubNavRow("Issue") { onOpen(GitHubSubScreen.ISSUES) } }
    }
}

/** Empty Hub state shared by the PRs and Issues top tabs: no linked repo, no data to show. */
@Composable
private fun NoLinkedRepo(onImport: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Chưa liên kết kho GitHub", fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
        Spacer(Modifier.height(8.dp))
        Text(
            "Dự án này chưa có remote origin trên github.com, nên issue, PR, GitHub Actions và bản phát hành sẽ trống.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        DirectGitHubImportCard(onImport = onImport)
    }
}

@Composable
private fun StagingTab(
    statusInfo: GitStatusInfo,
    onStageFile: (String) -> Unit,
    onStageAll: () -> Unit,
    onUnstageFile: (String) -> Unit,
    onUnstageAll: () -> Unit,
    onDiscardFile: (String) -> Unit,
    onDiscardAll: () -> Unit,
    onCommit: (String, Boolean, Boolean) -> Unit,
    onViewDiff: () -> Unit
) {
    var commitMessage by rememberSaveable { mutableStateOf("") }
    var amend by rememberSaveable { mutableStateOf(false) }
    var signOff by rememberSaveable { mutableStateOf(false) }
    var fileQuery by rememberSaveable { mutableStateOf("") }
    val stagedFiles = statusInfo.stagedFiles.filter { it.path.contains(fileQuery, ignoreCase = true) }
    val worktreeFiles = (statusInfo.unstagedFiles + statusInfo.untrackedFiles)
        .filter { it.path.contains(fileQuery, ignoreCase = true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // File search filter
        item {
            OutlinedTextField(
                value = fileQuery,
                onValueChange = { fileQuery = it },
                label = { Text("Tìm tệp", maxLines = 1) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
        }

        // Commit Box
        item {
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Soạn Commit", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    OutlinedTextField(
                        value = commitMessage,
                        onValueChange = { commitMessage = it },
                        label = { Text("Nội dung commit") },
                        placeholder = { Text("feat: thêm tính năng mới...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = amend, onCheckedChange = { amend = it })
                        Text("Sửa commit gần nhất (Amend)", fontSize = 12.sp)
                        Spacer(Modifier.width(16.dp))
                        Checkbox(checked = signOff, onCheckedChange = { signOff = it })
                        Text("Ký xác nhận (-s)", fontSize = 12.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (commitMessage.isNotBlank()) {
                                    onCommit(commitMessage, amend, signOff)
                                    commitMessage = ""
                                }
                            },
                            enabled = commitMessage.isNotBlank() || amend,
                            colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Commit", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(onClick = onViewDiff) {
                            Text("Diff", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Staged Files Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Thay đổi đã stage (${statusInfo.stagedFiles.size})", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                if (statusInfo.stagedFiles.isNotEmpty()) {
                    TextButton(onClick = onUnstageAll) {
                        Text("Bỏ stage tất cả", fontSize = 11.5.sp, maxLines = 1)
                    }
                }
            }
        }

        if (stagedFiles.isEmpty()) {
            item {
                Text(
                    if (fileQuery.isBlank()) "Chưa có thay đổi nào được stage." else "Không có tệp đã stage nào khớp \"$fileQuery\".",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                )
            }
        } else {
            items(stagedFiles) { file ->
                FileRowItem(
                    file = file,
                    actionLabel = "Bỏ stage",
                    onAction = { onUnstageFile(file.path) }
                )
            }
        }

        // Unstaged & Untracked Files Section
        val unstagedTotal = statusInfo.unstagedFiles.size + statusInfo.untrackedFiles.size
        item {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Thay đổi chưa stage ($unstagedTotal)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                if (unstagedTotal > 0) {
                    Row {
                        TextButton(onClick = onStageAll) {
                            Text("Stage tất cả", fontSize = 11.5.sp, maxLines = 1)
                        }
                        TextButton(onClick = onDiscardAll) {
                            Text("Huỷ tất cả", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.error, maxLines = 1)
                        }
                    }
                }
            }
        }

        if (worktreeFiles.isEmpty()) {
            item {
                Text(
                    if (fileQuery.isBlank()) "Thư mục làm việc sạch." else "Không có tệp nào khớp \"$fileQuery\".",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                )
            }
        } else {
            items(worktreeFiles) { file ->
                FileRowItem(
                    file = file,
                    actionLabel = "Stage",
                    onAction = { onStageFile(file.path) },
                    onSecondaryAction = { onDiscardFile(file.path) }
                )
            }
        }
    }
}

@Composable
private fun FileRowItem(
    file: GitFileStatus,
    actionLabel: String,
    onAction: () -> Unit,
    onSecondaryAction: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = when {
                    file.isConflict -> MaterialTheme.colorScheme.error
                    file.isStaged -> PocketOrange
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            ) {
                Text(
                    text = if (file.isStaged) file.indexStatus.code else file.worktreeStatus.code,
                    color = if (file.isStaged) Color.Black else Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(file.path, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))

            TextButton(onClick = onAction) {
                Text(actionLabel, fontSize = 11.sp)
            }
            if (onSecondaryAction != null) {
                IconButton(onClick = onSecondaryAction, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Huỷ thay đổi", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun BranchesTab(
    branches: List<GitBranchInfo>,
    currentBranch: String,
    onCreateBranch: (String) -> Unit,
    onCheckoutBranch: (String) -> Unit,
    onDeleteBranch: (String) -> Unit,
    onMergeBranch: (String) -> Unit,
    onRebaseBranch: (String) -> Unit,
    onPush: () -> Unit,
    allowGitPush: Boolean = false,
    onPull: () -> Unit
) {
    var newBranchName by rememberSaveable { mutableStateOf("") }
    var showNewBranch by rememberSaveable { mutableStateOf(false) }
    var branchQuery by rememberSaveable { mutableStateOf("") }
    var showPushConfirm by remember { mutableStateOf(false) }
    val filteredBranches = branches.filter { it.name.contains(branchQuery, ignoreCase = true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = branchQuery,
                onValueChange = { branchQuery = it },
                label = { Text("Tìm nhánh", maxLines = 1) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onPull, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pull", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(onClick = { if (allowGitPush) onPush() else showPushConfirm = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Push", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        item {
            Text("Chọn nhánh (${filteredBranches.size} / ${branches.size})", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1)
        }

        item {
            Text(
                "Khi chuyển nhánh, một điểm kiểm tra sẽ được lưu trên nhánh hiện tại trước.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (filteredBranches.isEmpty()) {
            item {
                Text(
                    if (branchQuery.isBlank()) "Không có nhánh nào." else "Không có nhánh nào khớp \"$branchQuery\".",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                )
            }
        }

        items(filteredBranches) { branch ->
            val isCurrent = branch.isCurrent || branch.name == currentBranch
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.CallMerge,
                        contentDescription = null,
                        tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(branch.name, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium, fontSize = 13.sp, color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                            if (isCurrent) {
                                Spacer(Modifier.width(6.dp))
                                Text("(hiện tại)", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Default.Check, contentDescription = "Nhánh hiện tại", tint = PocketGreen, modifier = Modifier.size(14.dp))
                            }
                        }
                        if (!branch.latestCommitSubject.isNullOrBlank()) {
                            Text(branch.latestCommitSubject, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }

                    if (!isCurrent) {
                        TextButton(onClick = { onCheckoutBranch(branch.name) }) {
                            Text("Chuyển", fontSize = 11.sp, maxLines = 1)
                        }
                        IconButton(onClick = { onMergeBranch(branch.name) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.CallMerge, contentDescription = "Gộp nhánh", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onDeleteBranch(branch.name) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Xoá", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // G11: creation lives at the bottom behind a dark "+ New branch"
        // button; the same inline field logic as before, just moved down.
        item {
            if (showNewBranch) {
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newBranchName,
                            onValueChange = { newBranchName = it },
                            label = { Text("Tên nhánh mới") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (newBranchName.isNotBlank()) {
                                    onCreateBranch(newBranchName.trim())
                                    newBranchName = ""
                                    showNewBranch = false
                                }
                            },
                            enabled = newBranchName.isNotBlank()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                        }
                    }
                }
            } else {
                Button(
                    onClick = { showNewBranch = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("+ Nhánh mới", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    // Prompt semantics: shown only while the push toggle is off; confirm
    // calls onPush, which the caller treats as a confirmed push.
    if (showPushConfirm) {
        AlertDialog(
            onDismissRequest = { showPushConfirm = false },
            title = { Text("Push các commit lên remote?") },
            text = { Text("Đẩy các commit của nhánh hiện tại lên kho lưu trữ từ xa.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPushConfirm = false
                        onPush()
                    },
                ) { Text("Push", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
            dismissButton = {
                TextButton(onClick = { showPushConfirm = false }) { Text("Huỷ", maxLines = 1) }
            },
        )
    }
}

@Composable
private fun CommitsTab(
    commits: List<GitCommitInfo>,
    onResetToCommit: (hash: String, mode: GitResetMode) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var selectedCommitForReset by remember { mutableStateOf<GitCommitInfo?>(null) }

    val commitForReset = selectedCommitForReset
    if (commitForReset != null) {
        val target = commitForReset
        AlertDialog(
            onDismissRequest = { selectedCommitForReset = null },
            title = { Text("Đặt lại nhánh về ${target.shortHash}") },
            text = { Text("Chọn chế độ đặt lại để chuyển HEAD về commit: ${target.message.take(60)}...") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetToCommit(target.hash, GitResetMode.SOFT)
                        selectedCommitForReset = null
                    }
                ) {
                    Text("Soft", maxLines = 1)
                }
            },
            dismissButton = {
                Row {
                    OutlinedButton(
                        onClick = {
                            onResetToCommit(target.hash, GitResetMode.MIXED)
                            selectedCommitForReset = null
                        }
                    ) {
                        Text("Mixed", maxLines = 1)
                    }
                    Spacer(Modifier.width(6.dp))
                    OutlinedButton(
                        onClick = {
                            onResetToCommit(target.hash, GitResetMode.HARD)
                            selectedCommitForReset = null
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Hard", maxLines = 1)
                    }
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Nhật ký Commit (${commits.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
        }

        items(commits, key = { it.hash }) { commit ->
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    commit.shortHash,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(commit.authorName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text(commit.formattedDate, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Text(commit.message, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = { clipboard.setText(AnnotatedString(commit.hash)) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Sao chép hash", modifier = Modifier.size(16.dp))
                        }
                        TextButton(onClick = { selectedCommitForReset = commit }) {
                            Text("Đặt lại tại đây", fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectGitHubImportCard(onImport: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Nhập trực tiếp từ GitHub", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
            Text(
                "Nhập bất kỳ kho GitHub nào thẳng vào dự án Conzyx. Không cần tệp zip, không cần clone thủ công.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onImport,
                colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Nhập kho lưu trữ", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * §6.5: every repo the connected account can access, from the real GitHub
 * API list — name, Private/Public, language, updated time, branch. The
 * connected repo is badged; tapping any repo opens the import screen for
 * it. An empty list shows the real load state, never a fake count.
 */
@Composable
private fun ReposSection(
    repo: String?,
    repositories: List<GitHubRepository>,
    repositoriesLoading: Boolean,
    repositoriesMessage: String?,
    onRefreshRepositories: () -> Unit,
    onImportRepo: (GitHubRepository) -> Unit,
    onShowImport: () -> Unit,
) {
    var repoQuery by rememberSaveable { mutableStateOf("") }
    val filtered = remember(repoQuery, repositories) {
        val q = repoQuery.trim()
        if (q.isBlank()) repositories
        else repositories.filter { it.fullName.contains(q, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = repoQuery,
                onValueChange = { repoQuery = it },
                label = { Text("Tìm kho lưu trữ", maxLines = 1) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (repositoriesLoading) "Đang tải kho lưu trữ…"
                    else "${repositories.size} kho có thể truy cập",
                    fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRefreshRepositories, enabled = !repositoriesLoading) {
                    Text("Làm mới", fontSize = 11.sp, maxLines = 1)
                }
            }
        }

        if (repositoriesLoading) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Đang tải kho lưu trữ…", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else if (repositories.isEmpty()) {
            item {
                Text(
                    repositoriesMessage ?: "Chưa tải được kho nào. Hãy kết nối GitHub để liệt kê các kho tài khoản của bạn có thể truy cập.",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (filtered.isEmpty()) {
            item {
                Text("Không có kho nào khớp \"$repoQuery\".", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        } else {
            items(filtered, key = { it.fullName }) { repository ->
                val isConnected = repo != null && repository.fullName.equals(repo, ignoreCase = true)
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    onClick = { onImportRepo(repository) },
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(repository.fullName, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = PocketOrange.copy(alpha = 0.15f),
                                modifier = Modifier.border(1.dp, PocketOrange.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                            ) {
                                Text(
                                    if (isConnected) "Đã kết nối" else if (repository.private) "Riêng tư" else "Công khai",
                                    color = PocketOrange,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                            // G3: dark branch badge at the row end; the
                            // branch leaves the subtitle (the badge is it).
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    repository.defaultBranch,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            listOfNotNull(
                                if (repository.private) "Riêng tư" else "Công khai",
                                repository.language.takeIf { it.isNotBlank() },
                                "cập nhật ${relativeTimeFromGithubIso(repository.updatedAt)}",
                            ).joinToString(" · "),
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                        )
                        if (repository.description.isNotBlank()) {
                            Text(repository.description, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                }
            }
        }

        item { DirectGitHubImportCard(onImport = onShowImport) }
    }
}

/**
 * §6.12: the real checkpoint list — newest first, numbered by recency
 * (Checkpoint N is the Nth saved checkpoint), with a working Restore per
 * row. This is the workspace checkpoint list, not the commit log.
 */
@Composable
private fun CheckpointsTab(
    checkpoints: List<WorkspaceCheckpoint>,
    onRestoreCheckpoint: (String) -> Unit,
    onCreateCheckpoint: (String) -> Unit,
) {
    var restoringId by remember { mutableStateOf<String?>(null) }
    val total = checkpoints.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Điểm kiểm tra ($total)", fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                    Text(
                        "Điểm kiểm tra lưu lại toàn bộ trạng thái dự án. Khôi phục sẽ đưa mọi tệp quay lại thời điểm đó.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { onCreateCheckpoint("Điểm kiểm tra thủ công") },
                        colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Tạo điểm kiểm tra mới", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (checkpoints.isEmpty()) {
            item {
                Text("Chưa có điểm kiểm tra nào được lưu cho dự án này.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        items(checkpoints, key = { it.id }) { checkpoint ->
            val index = checkpoints.indexOf(checkpoint)
            val number = total - index
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Điểm kiểm tra $number", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                        Text(checkpoint.formattedDate, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    Text(checkpoint.label, fontSize = 12.sp, maxLines = 2)
                    Text("${checkpoint.fileCount} tệp", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = { restoringId = checkpoint.id },
                            enabled = restoringId == null,
                            colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                        ) {
                            Text("Khôi phục", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    val target = restoringId?.let { id -> checkpoints.firstOrNull { it.id == id } }
    if (target != null) {
        val number = total - checkpoints.indexOf(target)
        AlertDialog(
            onDismissRequest = { restoringId = null },
            title = { Text("Khôi phục điểm kiểm tra $number?") },
            text = { Text("Mọi tệp trong dự án này sẽ quay về \"${target.label}\". Các thay đổi sau đó sẽ bị mất nếu chưa được commit.") },
            confirmButton = {
                Button(
                    onClick = {
                        restoringId = null
                        onRestoreCheckpoint(target.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                ) { Text("Khôi phục", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
            dismissButton = {
                TextButton(onClick = { restoringId = null }) { Text("Huỷ", maxLines = 1) }
            },
        )
    }
}

/**
 * §6.6: direct GitHub import. Repository picker (owner/repo from the real
 * accessible list), branch picker (real branches from GitHub), "Link future
 * pushes" toggle (keeps the origin remote so commits push to this repo;
 * off removes it right after the clone), real import size + file count,
 * "Ready" state, and the "Private repos stay private" note. Nothing here
 * is estimated: without a preview the button stays disabled.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DirectGitHubImportScreen(
    repositories: List<GitHubRepository>,
    repositoriesLoading: Boolean,
    repositoriesMessage: String?,
    initialRepo: GitHubRepository?,
    onRefreshRepositories: () -> Unit,
    onFetchBranches: suspend (String) -> List<String>,
    onFetchPreview: suspend (String, String) -> RepoImportPreview?,
    onImport: (GitHubRepository, String, Boolean) -> Unit,
    onBack: () -> Unit,
    onOpenDrawer: () -> Unit = {},
) {
    var repoQuery by rememberSaveable { mutableStateOf("") }
    var selectedRepo by remember { mutableStateOf<GitHubRepository?>(initialRepo) }
    var branches by remember { mutableStateOf<List<String>>(emptyList()) }
    var branchesLoading by remember { mutableStateOf(false) }
    var selectedBranch by remember { mutableStateOf("") }
    var branchMenuOpen by remember { mutableStateOf(false) }
    var linkPushes by rememberSaveable { mutableStateOf(true) }
    var preview by remember { mutableStateOf<RepoImportPreview?>(null) }
    var previewLoading by remember { mutableStateOf(false) }
    var previewError by remember { mutableStateOf<String?>(null) }
    val filteredRepos = remember(repoQuery, repositories) {
        val q = repoQuery.trim()
        if (q.isBlank()) repositories
        else repositories.filter { it.fullName.contains(q, ignoreCase = true) }
    }

    // Branches load when the repo changes; the preview loads when the
    // repo or branch changes. Either failure leaves the previous preview
    // cleared and the error shown — never a stale or invented preview.
    LaunchedEffect(selectedRepo) {
        val repo = selectedRepo ?: return@LaunchedEffect
        branches = emptyList()
        selectedBranch = ""
        preview = null
        previewError = null
        branchesLoading = true
        branches = onFetchBranches(repo.fullName)
        branchesLoading = false
        selectedBranch = branches.firstOrNull { it == repo.defaultBranch } ?: branches.firstOrNull().orEmpty()
    }
    LaunchedEffect(selectedRepo, selectedBranch) {
        val repo = selectedRepo ?: return@LaunchedEffect
        if (selectedBranch.isBlank()) return@LaunchedEffect
        preview = null
        previewError = null
        previewLoading = true
        preview = runCatching { onFetchPreview(repo.fullName, selectedBranch) }.getOrNull()
        if (preview == null) previewError = "Không thể tải bản xem trước khi nhập cho ${repo.fullName}@$selectedBranch. Vui lòng kiểm tra kết nối và thử lại."
        previewLoading = false
    }

    Scaffold(
        topBar = {
            ConzyxHeader(
                onMenuClick = onOpenDrawer,
                menuItems = emptyList(),
                onBack = onBack,
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "Nhập bất kỳ kho GitHub nào thẳng vào dự án Conzyx. Không cần tệp zip, không cần clone thủ công.",
                    fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Text("Kho lưu trữ", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            }
            item {
                OutlinedTextField(
                    value = repoQuery,
                    onValueChange = { repoQuery = it },
                    label = { Text("Tìm kho lưu trữ", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )
            }
            if (repositoriesLoading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Loading repositories…", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else if (repositories.isEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            repositoriesMessage ?: "No repositories loaded. Connect GitHub to list the repos your account can access.",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = onRefreshRepositories, modifier = Modifier.fillMaxWidth()) {
                            Text("Làm mới kho lưu trữ", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            } else {
                items(filteredRepos, key = { it.fullName }) { repository ->
                    val selected = selectedRepo?.fullName == repository.fullName
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        onClick = { selectedRepo = repository },
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(repository.fullName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                                Text(
                                    "${if (repository.private) "Riêng tư" else "Công khai"} · ${repository.defaultBranch}" +
                                        (repository.language.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                                )
                            }
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = "Đã chọn", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            val repo = selectedRepo
            if (repo != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Nhánh", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        if (branchesLoading) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Đang tải nhánh…", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else if (branches.isEmpty()) {
                            Text("Chưa tải được nhánh nào cho ${repo.fullName}.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Box {
                                OutlinedButton(
                                    onClick = { branchMenuOpen = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(selectedBranch.ifBlank { "Chọn một nhánh" }, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                }
                                AnimatedDropdownMenu(expanded = branchMenuOpen, onDismissRequest = { branchMenuOpen = false }) {
                                    branches.forEach { branch ->
                                        DropdownMenuItem(
                                            text = { Text(branch, fontSize = 12.sp) },
                                            onClick = {
                                                selectedBranch = branch
                                                branchMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = linkPushes, onCheckedChange = { linkPushes = it })
                        Column {
                            Text("Liên kết các lần push sau", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(
                                if (linkPushes) "Các commit từ Conzyx sẽ push lên kho này."
                                else "Remote origin sẽ bị xoá sau khi nhập, nên không có gì được push lên GitHub.",
                                fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            when {
                                previewLoading -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Đang tải bản xem trước…", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                previewError != null -> Text(previewError!!, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                                preview != null -> {
                                    val p = preview!!
                                    Text(
                                        "Dung lượng nhập ${formatImportSize(p.sizeBytes)}, ${"%,d".format(p.fileCount)} tệp" +
                                            if (p.truncated) " (ít nhất — GitHub đã cắt gọn cây thư mục)" else "",
                                        fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2
                                    )
                                    if (p.language.isNotBlank()) {
                                        Text("Ngôn ngữ: ${p.language}", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    // G4: Ready is a badge chip, not green text.
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = PocketGreen
                                    ) {
                                        Text(
                                            "Sẵn sàng",
                                            color = Color.Black,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                else -> Text("Chọn một nhánh để xem trước khi nhập.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = { onImport(repo, selectedBranch, linkPushes) },
                        enabled = preview != null && selectedBranch.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Nhập từ GitHub", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                item {
                    Text(
                        "Sử dụng tài khoản GitHub đã kết nối của bạn. Kho riêng tư vẫn được giữ riêng tư.",
                        fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun IssuesSection(
    issues: List<GitHubIssue>,
    onCreateIssue: (String, String) -> Unit,
    onOpenAutonomous: () -> Unit = {},
) {
    var newTitle by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedButton(onClick = onOpenAutonomous, modifier = Modifier.fillMaxWidth()) {
                Text("Quy trình tự động", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        // Creation is inline: a title field plus a "Create issue" button
        // that posts directly.
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text("Tiêu đề issue mới", maxLines = 1) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )
                Button(
                    onClick = {
                        if (newTitle.isNotBlank()) {
                            onCreateIssue(newTitle, "")
                            newTitle = ""
                        }
                    },
                    enabled = newTitle.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tạo issue", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    "Issue sẽ được đăng lên kho GitHub đã liên kết bằng tài khoản của bạn.",
                    fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (issues.isEmpty()) {
            item {
                Text("Chưa tải được issue nào cho kho này.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }

        items(issues, key = { it.number }) { issue ->
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (issue.state == "open") PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Text(
                                "#${issue.number} ${issue.state.uppercase()}",
                                color = if (issue.state == "open") Color.Black else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(issue.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "bởi ${issue.user} • ${issue.comments} bình luận" + if (issue.createdAt.isNotBlank()) " • ${issue.createdAt}" else "",
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                    )
                    if (issue.labels.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            issue.labels.forEach { label ->
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                ) {
                                    Text(
                                        label,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                    if (issue.body.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(issue.body, fontSize = 11.5.sp, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/**
 * §6.13: PR cards with real diff stats (+N/−N), real checks status and an
 * "Open PR" button. Stats come from the PR detail + combined-status calls
 * in the refresh; a PR whose calls failed shows no stats row at all.
 */
@Composable
private fun PullRequestsSection(
    prs: List<GitHubPullRequest>,
    prStats: Map<Int, GitHubPrStats>,
    onMergePullRequest: (Int, PullRequestMergeMethod) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (prs.isEmpty()) {
            item {
                Text("Chưa tải được Pull Request nào cho kho này.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }

        items(prs, key = { it.number }) { pr ->
            val stats = prStats[pr.number]
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("#${pr.number} ${pr.title}", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (pr.state == "open") PocketOrange else MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Text(
                                if (stats?.merged == true) "MERGED" else pr.state.uppercase(),
                                color = if (pr.state == "open") Color.Black else Color.White,
                                fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text("${pr.headBranch} → ${pr.baseBranch}", fontSize = 11.5.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
                    Text("bởi ${pr.user}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    if (pr.body.isNotBlank()) {
                        Text(pr.body, fontSize = 11.5.sp, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (stats != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (stats.additions != null && stats.deletions != null) {
                                // G9: the diff is a dark badge, not plain text.
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        "+${stats.additions}, −${stats.deletions}",
                                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            val checksText = when {
                                stats.merged -> "Đã gộp"
                                stats.checksState == "success" -> "Kiểm tra đạt"
                                stats.checksState == "pending" -> "${stats.checksTotal ?: 0} kiểm tra đang chạy"
                                stats.checksState == "failure" || stats.checksState == "error" -> "Kiểm tra thất bại"
                                stats.checksState != null -> "Kiểm tra ${stats.checksState}"
                                else -> null
                            }
                            if (checksText != null) {
                                // G9: "Checks pass" is a green badge.
                                val (checksBg, checksFg) = when {
                                    stats.merged -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurface
                                    stats.checksState == "success" -> PocketGreen to Color.Black
                                    stats.checksState == "pending" -> PocketOrange to Color.Black
                                    stats.checksState == "failure" || stats.checksState == "error" -> MaterialTheme.colorScheme.error to Color.White
                                    else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurface
                                }
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = checksBg
                                ) {
                                    Text(
                                        checksText,
                                        fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                        color = checksFg,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (pr.htmlUrl.isNotBlank()) {
                            // G9: small filled "Open PR" button, not outlined.
                            Button(
                                onClick = { onOpenUrl(pr.htmlUrl) },
                                colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Mở PR", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (pr.state == "open") {
                            Button(
                                onClick = { onMergePullRequest(pr.number, PullRequestMergeMethod.SQUASH) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Squash & Gộp", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionsSection(runs: List<GitHubWorkflowRun>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (runs.isEmpty()) {
            item {
                Text("Chưa tải được lượt chạy quy trình nào cho kho này.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        } else {
            item {
                Text("Lượt chạy quy trình gần nhất", fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, softWrap = false)
            }
        }

        items(runs, key = { it.id }) { run ->
            WorkflowRunRow(run)
        }
    }
}

/**
 * One workflow run row (G1/G2): green Pass badge, Fail stays error, and
 * the subtitle is "Run <n> passed, <duration>" from the run's real
 * created/updated timestamps — never a hardcoded example.
 */
@Composable
private fun WorkflowRunRow(run: GitHubWorkflowRun) {
    val badgeLabel = when (run.conclusion) {
        "success" -> "Đạt"
        "failure", "cancelled" -> "Lỗi"
        else -> "Đang chạy"
    }
    val badgeBg = when (run.conclusion) {
        "success" -> PocketGreen
        "failure", "cancelled" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val duration = formatWorkflowRunDuration(run)
    val subtitle = when (run.conclusion) {
        "success" -> "Lượt chạy ${run.runNumber} đạt" + (duration?.let { ", $it" } ?: "")
        "failure", "cancelled" -> "Lượt chạy ${run.runNumber} thất bại" + (duration?.let { ", $it" } ?: "")
        else -> "Lượt chạy ${run.runNumber} " + when (run.status) {
            "in_progress" -> "đang chạy"
            "queued" -> "đang chờ"
            else -> run.status
        }
    }
    Card(
        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (run.conclusion == "success") Icons.Default.CheckCircle else Icons.Default.Error,
                contentDescription = null,
                tint = if (run.conclusion == "success") PocketGreen else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("${run.name} #${run.runNumber}", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                Text(subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = badgeBg
            ) {
                Text(
                    badgeLabel,
                    color = if (badgeBg == PocketGreen) Color.Black else Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}

/** "1m 12s" from a run's real created/updated timestamps; null when either is missing or unparseable. */
private fun formatWorkflowRunDuration(run: GitHubWorkflowRun): String? {
    val start = runCatching { java.time.Instant.parse(run.createdAt) }.getOrNull() ?: return null
    val end = runCatching { java.time.Instant.parse(run.updatedAt) }.getOrNull() ?: return null
    val seconds = java.time.Duration.between(start, end).seconds
    if (seconds < 0) return null
    return when {
        seconds < 60 -> "${seconds}s"
        seconds < 3600 -> "${seconds / 60}m ${seconds % 60}s"
        else -> "${seconds / 3600}h ${(seconds % 3600) / 60}m"
    }
}

@Composable
private fun ReleasesSection(releases: List<GitHubRelease>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (releases.isEmpty()) {
            item {
                Text("Chưa có bản phát hành nào cho kho này.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }

        items(releases) { rel ->
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(rel.name, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1)
                    Text("Tag: ${rel.tagName} • ${rel.publishedAt}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (rel.body.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(rel.body, fontSize = 11.5.sp, maxLines = 3)
                    }
                }
            }
        }
    }
}

@Composable
private fun AutonomousWorkflowTab(
    issues: List<GitHubIssue>,
    workflowState: WorkflowExecutionState,
    onStartWorkflow: (GitHubIssue) -> Unit
) {
    var selectedIssue by remember { mutableStateOf<GitHubIssue?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Công cụ tự động xử lý Issue thành PR", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Thực hiện toàn bộ chu trình: Issue → Hiểu → Tạo nhánh → Triển khai → Build → Kiểm thử → Sửa lỗi → Commit → Push → PR",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (!workflowState.isRunning && workflowState.currentStage != WorkflowStage.COMPLETED) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Chọn Issue mục tiêu", fontWeight = FontWeight.Bold, maxLines = 1)
                        if (issues.isEmpty()) {
                            Text("Không tìm thấy issue nào đang mở.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            issues.filter { it.state == "open" }.forEach { issue ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedIssue = issue },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selectedIssue?.number == issue.number) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                ) {
                                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("#${issue.number} ${issue.title}", fontSize = 12.5.sp, color = if (selectedIssue?.number == issue.number) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                                        if (selectedIssue?.number == issue.number) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { selectedIssue?.let { onStartWorkflow(it) } },
                            enabled = selectedIssue != null,
                            colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Sửa issue", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        if (workflowState.steps.isNotEmpty()) {
            item {
                Text("Quy trình thực thi tự động", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            items(workflowState.steps) { step ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = when (step.status) {
                            WorkflowStepStatus.SUCCESS -> PocketOrange.copy(alpha = 0.12f)
                            WorkflowStepStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            WorkflowStepStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.surface
                        },
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        when (step.status) {
                            WorkflowStepStatus.IN_PROGRESS -> CircularProgressIndicator(modifier = Modifier.size(16.dp))
                            WorkflowStepStatus.SUCCESS -> Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PocketOrange, modifier = Modifier.size(18.dp))
                            WorkflowStepStatus.FAILED -> Icon(Icons.Default.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            else -> Box(modifier = Modifier.size(18.dp).background(Color.Gray.copy(alpha = 0.3f), CircleShape))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(step.title, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text(step.detail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (workflowState.prUrl != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = PocketOrange.copy(alpha = 0.15f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Quy trình tự động đã hoàn tất!", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text("Pull Request: ${workflowState.prUrl}", fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}
