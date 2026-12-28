package com.codeair.mhe.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.codeair.mhe.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.codeair.mhe.ui.theme.PocketGreen
import com.codeair.mhe.ui.theme.PocketOrange
import kotlinx.coroutines.launch

private val DarkButtonColor = Color(0xFF20242B)

/** Dark filled button (HTML `.btn.dark`): charcoal in both themes. */
@Composable
private fun darkButtonColors() = ButtonDefaults.buttonColors(
    containerColor = DarkButtonColor,
    contentColor = Color.White,
)

data class OnboardingTourSlide(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val highlights: List<String>,
    val badges: List<String>,
    val quote: String,
)

/**
 * Product Onboarding: 3 slides.
 * Slide 1 (welcome) sells the outcome. Slide 2 (permissions) has REAL
 * per-permission Allow/Connect buttons. Slide 3 (setup complete) shows
 * the REAL battery and auto-checkpoint state.
 */
@Composable
fun ProductOnboardingScreen(
    onComplete: () -> Unit,
    onTryNow: () -> Unit = onComplete,
    onSignIn: () -> Unit = {},
    onCreateFirstProject: () -> Unit = onComplete,
) {
    val context = LocalContext.current
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var notificationsGranted by remember {
        mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micGranted = granted
    }
    val notificationsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsGranted = granted
    }
    // Below Android 13 there is no notification runtime permission;
    // notifications are on unless the user turned them off in settings.
    val notificationsNeedRequest = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val slides = listOf(
        OnboardingTourSlide(
            title = "Welcome to Conzyx",
            subtitle = "Your pocket AI coding workspace.",
            icon = Icons.Default.AutoAwesome,
            highlights = listOf(
                "Chat with AI that writes, runs, and fixes code on your phone",
                "Preview real apps instantly in the built-in browser",
                "Commit, push, and open pull requests from your phone",
            ),
            badges = listOf("On-device", "Live preview", "Battery ready"),
            quote = "Your pocket pair programmer, available 24/7.",
        ),
        OnboardingTourSlide(
            title = "Permissions",
            subtitle = "A few permissions keep Conzyx working at its best.",
            icon = Icons.Default.Notifications,
            highlights = listOf(
                "Notifications: task results and approval requests reach you",
                "Battery: unrestricted, so long tasks keep running when the screen locks",
                "Storage: your projects live privately on this device",
            ),
            badges = listOf("Notifications", "Battery", "Storage"),
            quote = "Nothing leaves this phone unless you send it.",
        ),
        OnboardingTourSlide(
            title = "Setup complete",
            subtitle = "You're ready to build.",
            icon = Icons.Default.CheckCircle,
            highlights = listOf(
                "Pick an agent and open a project to start",
                "Checkpoints are saved automatically before each agent task",
                "Everything runs locally on your phone",
            ),
            badges = listOf("Pick an agent", "Auto checkpoints", "Local first"),
            quote = "From idea to pull request, entirely from your pocket.",
        ),
    )

    var showRestore by remember { mutableStateOf(false) }
    if (showRestore) {
        BackupRestoreDialog(onDismiss = { showRestore = false }, onRestored = onComplete)
    }
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Permissions page header: appbar title + "Step 2 of 3"
            // dark badge. The welcome and setup-complete pages have no
            // header row.
            if (pagerState.currentPage == 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Permissions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DarkButtonColor,
                    ) {
                        Text(
                            "Step 2 of 3",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            // Carousel Pager: page 0 is the welcome slide; pages 1 and 2
            // are custom — permission rows with real buttons, and the
            // setup-complete status rows with real state.
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = false,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
            ) { page ->
                when (page) {
                    1 -> PermissionsSlide(
                        micGranted = micGranted,
                        onAllowMic = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        notificationsGranted = notificationsGranted,
                        notificationsNeedRequest = notificationsNeedRequest,
                        onAllowNotifications = {
                            if (notificationsNeedRequest) {
                                notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                    )
                    2 -> SetupCompleteSlide()
                    else -> WelcomeSlide(slide = slides[0])
                }
            }

            // Bottom Navigation & Page Indicator
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Dot Indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(slides.size) { index ->
                        val isSelected = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant
                                ),
                        )
                    }
                }

                val page = pagerState.currentPage
                when (page) {
                    0 -> {
                        // Welcome: green "Get started" proceeds; "I have an
                        // account" really opens sign-in.
                        Button(
                            onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PocketOrange, contentColor = Color.Black,
                            ),
                        ) {
                            Text("Get started", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = onSignIn,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = darkButtonColors(),
                        ) {
                            Text("I have an account", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                        TextButton(onClick = { showRestore = true }) {
                            Text(stringResource(R.string.restore_from_backup), fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                    1 -> {
                        Button(
                            onClick = { scope.launch { pagerState.animateScrollToPage(2) } },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PocketOrange, contentColor = Color.Black,
                            ),
                        ) {
                            Text("Continue", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                    else -> {
                        Button(
                            onClick = onCreateFirstProject,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PocketOrange, contentColor = Color.Black,
                            ),
                        ) {
                            Text("Create my first project", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeSlide(slide: OnboardingTourSlide) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))
        Image(
            painter = painterResource(id = R.drawable.conzyx_logo),
            contentDescription = "Conzyx logo",
            modifier = Modifier.size(76.dp),
            contentScale = ContentScale.Fit,
        )
        Text(
            text = slide.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Build with agents that use your real tools: repos, terminal, skills and checkpoints, right from your phone.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PermissionsSlide(
    micGranted: Boolean,
    onAllowMic: () -> Unit,
    notificationsGranted: Boolean,
    notificationsNeedRequest: Boolean,
    onAllowNotifications: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))
        Image(
            painter = painterResource(id = R.drawable.conzyx_logo),
            contentDescription = "Conzyx logo",
            modifier = Modifier.size(64.dp),
            contentScale = ContentScale.Fit,
        )
        Text(
            text = "Allow what Conzyx needs. You can change any of this later in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        OnboardingPermissionRow(
            icon = Icons.Default.Mic,
            title = "Microphone",
            subtitle = "For voice commands",
            granted = micGranted,
            actionLabel = "Allow",
            onAction = onAllowMic,
        )
        OnboardingPermissionRow(
            icon = Icons.Default.Notifications,
            title = "Notifications",
            subtitle = "For run finished alerts",
            granted = notificationsGranted,
            actionLabel = if (notificationsNeedRequest) "Allow" else "Allowed",
            onAction = onAllowNotifications,
        )
        val context = LocalContext.current
        val batteryUnrestricted = remember {
            context.getSystemService(android.os.PowerManager::class.java)
                .isIgnoringBatteryOptimizations(context.packageName)
        }
        OnboardingPermissionRow(
            icon = Icons.Default.BatterySaver,
            title = "Battery",
            subtitle = "Set app battery usage to Unrestricted",
            granted = batteryUnrestricted,
            grantedLabel = "Unrestricted",
            actionLabel = "Open",
            onAction = {
                context.startActivity(
                    android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                )
            },
        )
        Text(
            text = "Nothing is required to look around. Each feature asks again at the moment it needs access.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun OnboardingPermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    grantedLabel: String = "Allowed",
    actionLabel: String,
    onAction: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            if (granted) {
                Text(
                    grantedLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PocketGreen,
                    maxLines = 1,
                )
            } else {
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = PocketOrange, contentColor = Color.Black),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                ) {
                    Text(actionLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun SetupCompleteSlide() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))
        Image(
            painter = painterResource(id = R.drawable.conzyx_logo),
            contentDescription = "Conzyx logo",
            modifier = Modifier.size(76.dp),
            contentScale = ContentScale.Fit,
        )
        Text(
            text = "Setup complete",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Your workspace is ready. Start with a project, or ask the agent to set one up for you.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        // First checkpoint (14.13): auto-checkpoints are always on before
        // agent tasks, so "On" is the real state, not a setting.
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text("First checkpoint", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text("Auto save is on", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PocketGreen,
                ) {
                    Text(
                        "On",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF061400),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
