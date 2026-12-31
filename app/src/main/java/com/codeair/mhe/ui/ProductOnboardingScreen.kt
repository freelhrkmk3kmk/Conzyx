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
            title = "Chào mừng đến với Conzyx",
            subtitle = "Không gian lập trình AI bỏ túi của bạn.",
            icon = Icons.Default.AutoAwesome,
            highlights = listOf(
                "Trò chuyện với AI có thể viết, chạy và sửa mã ngay trên điện thoại",
                "Xem trước ứng dụng thực tế tức thì trong trình duyệt tích hợp",
                "Commit, push và mở pull request ngay từ điện thoại",
            ),
            badges = listOf("Trên thiết bị", "Xem trước trực tiếp", "Sẵn sàng pin"),
            quote = "Lập trình viên cặp AI bỏ túi, sẵn sàng 24/7.",
        ),
        OnboardingTourSlide(
            title = "Quyền truy cập",
            subtitle = "Một vài quyền giúp Conzyx hoạt động tốt nhất.",
            icon = Icons.Default.Notifications,
            highlights = listOf(
                "Thông báo: kết quả tác vụ và yêu cầu phê duyệt gửi tới bạn",
                "Pin: không giới hạn, để tác vụ dài tiếp tục chạy khi khóa màn hình",
                "Bộ nhớ: các dự án được lưu riêng tư ngay trên thiết bị này",
            ),
            badges = listOf("Thông báo", "Pin", "Bộ nhớ"),
            quote = "Không có dữ liệu nào rời khỏi điện thoại trừ khi bạn gửi.",
        ),
        OnboardingTourSlide(
            title = "Hoàn tất thiết lập",
            subtitle = "Bạn đã sẵn sàng xây dựng.",
            icon = Icons.Default.CheckCircle,
            highlights = listOf(
                "Chọn một tác nhân và mở dự án để bắt đầu",
                "Điểm lưu được tạo tự động trước mỗi tác vụ của tác nhân",
                "Mọi thứ chạy cục bộ ngay trên điện thoại của bạn",
            ),
            badges = listOf("Chọn tác nhân", "Tự động tạo điểm lưu", "Ưu tiên cục bộ"),
            quote = "Từ ý tưởng đến pull request, hoàn toàn ngay trong túi bạn.",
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
            // Permissions page header: appbar title + "Bước 2 / 3"
            // dark badge. The welcome and setup-complete pages have no
            // header row.
            if (pagerState.currentPage == 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Quyền truy cập",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DarkButtonColor,
                    ) {
                        Text(
                            "Bước 2 / 3",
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
                        // Welcome: green "Bắt đầu ngay" proceeds; "I have an
                        // account" really opens sign-in.
                        Button(
                            onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PocketOrange, contentColor = Color.Black,
                            ),
                        ) {
                            Text("Bắt đầu ngay", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = onSignIn,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = darkButtonColors(),
                        ) {
                            Text("Đăng nhập", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
                            Text("Tiếp tục", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
                            Text("Tạo dự án", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
            text = "Xây dựng cùng các tác nhân sử dụng công cụ thực tế: kho mã, terminal, kỹ năng và điểm lưu ngay trên điện thoại.",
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
            text = "Cho phép các quyền Conzyx cần. Bạn có thể thay đổi sau trong Cài đặt.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        OnboardingPermissionRow(
            icon = Icons.Default.Mic,
            title = "Micrô",
            subtitle = "Dùng cho lệnh giọng nói",
            granted = micGranted,
            actionLabel = "Cho phép",
            onAction = onAllowMic,
        )
        OnboardingPermissionRow(
            icon = Icons.Default.Notifications,
            title = "Thông báo",
            subtitle = "Báo khi tác vụ hoàn thành",
            granted = notificationsGranted,
            actionLabel = if (notificationsNeedRequest) "Cho phép" else "Đã cho phép",
            onAction = onAllowNotifications,
        )
        val context = LocalContext.current
        val batteryUnrestricted = remember {
            context.getSystemService(android.os.PowerManager::class.java)
                .isIgnoringBatteryOptimizations(context.packageName)
        }
        OnboardingPermissionRow(
            icon = Icons.Default.BatterySaver,
            title = "Pin",
            subtitle = "Đặt mức dùng pin sang Không giới hạn",
            granted = batteryUnrestricted,
            grantedLabel = "Không giới hạn",
            actionLabel = "Mở",
            onAction = {
                context.startActivity(
                    android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                )
            },
        )
        Text(
            text = "Không bắt buộc cấp quyền để xem trước. Mỗi tính năng sẽ hỏi lại khi cần truy cập.",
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
    grantedLabel: String = "Đã cho phép",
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
            text = "Hoàn tất thiết lập",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Không gian làm việc đã sẵn sàng. Bắt đầu với một dự án hoặc nhờ tác nhân thiết lập giúp bạn.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        // First checkpoint (14.13): auto-checkpoints are always on before
        // agent tasks, so "Bật" is the real state, not a setting.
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
                    Text("Điểm lưu đầu tiên", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text("Tự động lưu đang bật", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PocketGreen,
                ) {
                    Text(
                        "Bật",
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
