package com.codeair.mhe.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * The published Conzyx privacy policy (the URL registered in Play
 * Console). Verified live: the page is the Conzyx Privacy Policy,
 * effective October 3, 2026, published by Codeair Software Solutions.
 *
 * No data-deletion URL exists anywhere in the repo (PRIVACY.md and the
 * published policy both say account deletion happens inside the app),
 * so no deletion link is shown here — none is invented.
 */
const val CONZYX_PRIVACY_POLICY_URL = "https://telegra.ph/Conzyx-Privacy-Policy-10-23"

const val PRIVACY_POLICY_MARKDOWN = """# Chính sách bảo mật Conzyx

**Ngày có hiệu lực:** 3 tháng 10, 2026

Conzyx là không gian phát triển Android ưu tiên lưu trữ cục bộ (local-first) giúp xây dựng và quản lý dự án phần mềm ngay trên thiết bị Android. Chính sách này giải thích những thông tin ứng dụng xử lý, nơi lưu trữ và khi nào thông tin rời khỏi thiết bị.

## Thông tin ứng dụng xử lý

Conzyx có thể xử lý thông tin bạn chủ động cung cấp hoặc tạo ra khi sử dụng ứng dụng, bao gồm:

- API Key của nhà cung cấp AI, thông tin xác thực, lựa chọn mô hình và cài đặt kết nối
- Câu lệnh (prompt), phản hồi AI, lịch sử trò chuyện và ngữ cảnh tác vụ của tác nhân
- Tệp dự án, mã nguồn, tệp ZIP đã nhập, dữ liệu kho Git/GitHub, tài liệu, hình ảnh, âm thanh và các tệp đính kèm bạn cung cấp
- Lệnh Terminal, kết quả đầu ra lệnh, thư mục làm việc, thay đổi tệp, diff, điểm lưu và thông tin chẩn đoán
- Thông tin bản dựng và môi trường cần thiết để vận hành môi trường phát triển cục bộ, như phiên bản Android, kiến trúc vi xử lý, bộ nhớ, dung lượng lưu trữ và phiên bản runtime/tác nhân đã cài
- Thông tin cần thiết để tải xuống, cài đặt, cập nhật và xác minh các thành phần môi trường và bản cập nhật ứng dụng

## Lưu trữ cục bộ

Dự án, cuộc trò chuyện, tệp đính kèm, kho đã nhập, nội dung trình soạn thảo, lịch sử Terminal, điểm lưu, tệp môi trường và chẩn đoán đều được lưu trong bộ nhớ riêng của ứng dụng trên thiết bị, trừ khi bạn chủ động dùng tính năng gửi dữ liệu ra ngoài.

API Key của nhà cung cấp AI được bảo vệ bằng mã hóa dựa trên Android Keystore trước khi lưu. Token OAuth của các công cụ dòng lệnh tích hợp (GitHub, Antigravity) được lưu trong môi trường Linux cục bộ riêng của ứng dụng.

Conzyx không tích hợp SDK quảng cáo và không vận hành hệ thống tài khoản người dùng bên thứ nhất. Ứng dụng có sử dụng Firebase Crashlytics để báo cáo sự cố, được mô tả bên dưới.

## Mã nguồn, dự án và yêu cầu AI

Ứng dụng cung cấp các tính năng gồm quản lý dự án cục bộ, nhập từ Git/GitHub, nhập tệp ZIP, Terminal tích hợp, chỉnh sửa tệp, tìm và thay thế, điều hướng mã nguồn, tác nhân lập trình AI, diff/điểm lưu, xem trước web và quy trình build/cài đặt Android.

Khi bạn dùng tính năng AI, nội dung cần thiết để thực hiện tác vụ có thể được gửi tới nhà cung cấp AI bạn đã cấu hình. Tùy tác vụ, nội dung có thể gồm prompt, ngữ cảnh hội thoại, mã nguồn liên quan, đường dẫn tệp, nội dung tệp, kết quả công cụ và tệp đính kèm.

Conzyx không gửi nội dung dự án cho nhà phát triển khi bạn sử dụng dự án cục bộ thông thường. Thông tin chỉ rời khỏi thiết bị khi bạn chủ động dùng dịch vụ bên ngoài như nhà cung cấp AI, thao tác Git/GitHub, nhập kho mã, tải runtime/gói, kiểm tra cập nhật, tài nguyên web hoặc tính năng cần mạng khác.

## Dịch vụ mạng và tải xuống

Ứng dụng có thể kết nối tới dịch vụ bên ngoài để:

- Giao tiếp với nhà cung cấp AI bạn đã chọn
- Truy cập kho Git/GitHub và siêu dữ liệu kho khi bạn yêu cầu thao tác kho
- Tải các thành phần Linux/runtime, bộ công cụ phát triển, gói phụ thuộc và tài nguyên tác nhân theo cấu hình bạn chọn
- Kiểm tra bản cập nhật ứng dụng Conzyx và tải thông tin phát hành
- Gửi báo cáo sự cố và chẩn đoán tới Firebase Crashlytics
- Tải bản xem trước web hoặc tài nguyên mạng khác khi bạn chủ động mở

Báo cáo sự cố có thể chứa stack trace, thông tin thiết bị (như phiên bản Android và dòng máy) và đường dẫn tệp trong bộ nhớ riêng của ứng dụng. Báo cáo sự cố luôn bật; hiện chưa có tùy chọn tắt trong ứng dụng.

Các dịch vụ đó có thể nhận thông tin mạng tiêu chuẩn như địa chỉ IP, thời gian yêu cầu, tài nguyên được yêu cầu và user-agent. Chính sách bảo mật và điều khoản riêng của bên thứ ba sẽ điều chỉnh thông tin họ nhận được.

Conzyx không bán thông tin cá nhân.

## Quyền truy cập

Ứng dụng có thể yêu cầu các quyền hoặc khả năng Android cần thiết cho tính năng bạn chọn:

- **Internet và trạng thái mạng:** Giao tiếp với nhà cung cấp AI đã chọn, Git/GitHub, nguồn runtime/gói, dịch vụ cập nhật và tài nguyên web.
- **Thông báo:** Báo cáo quá trình thiết lập, bản dựng, tác vụ tác nhân, lượt tải và các công việc tiền cảnh/nền do bạn khởi chạy.
- **Dịch vụ tiền cảnh và wake lock:** Giữ tác vụ do bạn khởi chạy hoạt động đủ lâu để hoàn tất và tránh bị gián đoạn khi đang chạy.
- **Quyền truy cập trình chọn tài liệu:** Chỉ nhập các tệp và thư mục bạn chủ động chọn qua trình chọn hệ thống Android.
- **Camera/micrô hoặc phương tiện:** Chỉ khi một tính năng yêu cầu rõ phương tiện hoặc đầu vào thiết bị do bạn chọn và Android cấp quyền tương ứng.
- **Cài đặt gói (APK):** Chuyển tệp APK Android được build từ dự án bạn chọn sang trình cài đặt hệ thống Android. Android yêu cầu người dùng xác nhận; Conzyx không thể tự cài đặt âm thầm.

Quyền thông báo và miễn tối ưu hóa pin có thể được yêu cầu theo ngữ cảnh và bạn có thể từ chối. Một số tính năng nền có thể kém ổn định hơn nếu không cấp quyền.

## Lưu giữ và xoá dữ liệu

Dự án cục bộ, cuộc trò chuyện, lịch sử Terminal, dữ liệu trình soạn thảo, tệp đính kèm, điểm lưu, tệp môi trường và chẩn đoán được giữ trên thiết bị cho tới khi bạn xoá dữ liệu liên quan, dọn trong ứng dụng hoặc gỡ cài đặt Conzyx. Gỡ cài đặt ứng dụng sẽ xoá toàn bộ dữ liệu cục bộ riêng theo cơ chế của Android.

Thông tin đã gửi tới nhà cung cấp AI, Git/GitHub, máy chủ gói/runtime hoặc bên thứ ba khác tuân theo chính sách lưu giữ và xoá của dịch vụ đó. Vui lòng liên hệ trực tiếp nhà cung cấp tương ứng nếu có yêu cầu liên quan tới dữ liệu do họ lưu giữ.

## Bảo mật

Conzyx sử dụng bộ nhớ riêng của ứng dụng Android, mã hóa thông tin xác thực bằng Android Keystore, HTTPS ở các dịch vụ ngoài có hỗ trợ và kiểm tra checksum cho các bản tải runtime được hỗ trợ. Lệnh Linux cục bộ và mã dự án chạy với quyền được cấp cho môi trường ứng dụng/runtime. Không hệ thống nào đảm bảo an toàn tuyệt đối; chỉ chạy mã và cài phụ thuộc mà bạn tin tưởng.

## Trẻ em

Conzyx là công cụ dành cho nhà phát triển và không hướng tới trẻ em dưới 13 tuổi. Ứng dụng không cố ý thu thập thông tin cá nhân từ trẻ em.

## Thay đổi chính sách này

Chính sách này có thể được cập nhật khi Conzyx thay đổi. Các thay đổi quan trọng sẽ được phản ánh bằng việc cập nhật ngày hiệu lực và đăng bản sửa đổi tại kho công khai này.

## Liên hệ

Nếu có câu hỏi hoặc yêu cầu về quyền riêng tư, hãy mở issue tại kho GitHub của Conzyx:
https://github.com/sunmughan/Conzyx/issues
"""

const val TERMS_OF_USE_MARKDOWN = """# Điều khoản sử dụng Conzyx

**Ngày có hiệu lực:** 10 tháng 12, 2026

## Conzyx là gì

Conzyx là không gian phát triển Android ưu tiên lưu trữ cục bộ. Bạn sử dụng ứng dụng để xây dựng và quản lý các dự án phần mềm của riêng mình ngay trên thiết bị.

## Mã nguồn luôn thuộc về bạn

Dự án, tệp tin, câu lệnh (prompt) và điểm lưu bạn tạo trong Conzyx thuộc quyền sở hữu của bạn. Conzyx không nhận quyền sở hữu đối với sản phẩm của bạn.

## Những điều bạn đồng ý

- Chỉ sử dụng Conzyx cho công việc bạn có quyền thực hiện: dự án của riêng bạn hoặc dự án bạn được phép chỉnh sửa.
- Không sử dụng Conzyx để xâm nhập hệ thống, tài khoản hoặc thiết bị bạn không sở hữu hoặc không được phép kiểm thử.
- Chỉ chạy mã và cài các gói phụ thuộc bạn tin tưởng. Lệnh và lượt chạy tác nhân tác động trực tiếp lên thiết bị theo quyền bạn cấp.

## Nhà cung cấp AI và dịch vụ khác

Khi bạn kết nối nhà cung cấp AI, GitHub hoặc dịch vụ ngoài khác, điều khoản của dịch vụ đó sẽ điều chỉnh cách họ xử lý nội dung bạn gửi. Conzyx không kiểm soát các dịch vụ đó.

## Không bảo đảm

Conzyx được cung cấp theo hiện trạng (as-is), không kèm bất kỳ bảo đảm nào. Lượt chạy tác nhân, lệnh Terminal và bản dựng có thể thay đổi hoặc xoá tệp trong dự án; điểm lưu giúp bạn hoàn tác, nhưng bạn vẫn có trách nhiệm tự sao lưu những công việc quan trọng.

## Thay đổi

Các điều khoản này có thể thay đổi khi Conzyx phát triển. Những thay đổi quan trọng sẽ được cập nhật ở ngày hiệu lực phía trên.
"""

@Composable
private fun PrivacyShortLine(title: String, body: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(text = body, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun PrivacyChevronRow(title: String, subtitle: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            subtitle?.let {
                Text(text = it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    showTerms: Boolean = false,
    onOpenDrawer: () -> Unit = {},
) {
    BackHandler(onBack = onBack)
    // "Terms of use" row (SE-22) opens the terms inside this screen; the
    // back button still leaves the screen entirely.
    var showTermsScreen by rememberSaveable { mutableStateOf(false) }
    // Back from the in-screen terms returns to the privacy lines first.
    BackHandler(enabled = showTermsScreen) { showTermsScreen = false }
    val termsShown = showTerms || showTermsScreen

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            ConzyxHeader(
                onMenuClick = onOpenDrawer,
                menuItems = emptyList(),
                onBack = onBack,
            )
        },
    ) { padding ->
        val scrollState = rememberScrollState()
        val uriHandler = LocalUriHandler.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            // The design's short lines (10.35), above the full text.
            Text(
                text = if (termsShown) "Tóm tắt ngắn gọn điều khoản của Conzyx."
                else "Cách Conzyx xử lý dữ liệu của bạn, tóm tắt ngắn gọn.",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (termsShown) {
                PrivacyShortLine(
                    title = "Mã nguồn của bạn",
                    body = "Dự án, tệp tin và điểm lưu thuộc quyền sở hữu của bạn.",
                )
                PrivacyShortLine(
                    title = "Sử dụng hợp pháp",
                    body = "Chỉ làm việc trên dự án của bạn hoặc dự án bạn được phép sửa.",
                )
                PrivacyShortLine(
                    title = "Không bảo đảm",
                    body = "Conzyx được cung cấp theo hiện trạng; hãy tự sao lưu công việc quan trọng.",
                )
            } else {
                PrivacyShortLine(
                    title = "Mã nguồn của bạn",
                    body = "Tệp dự án chỉ được dùng để chạy các tác vụ do bạn khởi chạy.",
                )
                PrivacyShortLine(
                    title = "Thông tin mật",
                    body = "API Key và token được mã hóa và không bao giờ hiển thị trong kết quả.",
                )
                PrivacyShortLine(
                    title = "Điểm lưu",
                    body = "Được lưu cho dự án của bạn và xoá khi dự án bị xoá.",
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (!termsShown) {
                // Full policy + Terms rows (SE-22), after the three short
                // lines: the full policy opens the published page, Terms
                // opens the terms inside this screen.
                PrivacyChevronRow(
                    title = "Chính sách đầy đủ",
                    subtitle = "Mở trang chính sách hoàn chỉnh",
                    onClick = { uriHandler.openUri(CONZYX_PRIVACY_POLICY_URL) },
                )
                PrivacyChevronRow(
                    title = "Điều khoản sử dụng",
                    subtitle = null,
                    onClick = { showTermsScreen = true },
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            if (!termsShown) {
                // Real links, above the static text: the published policy
                // opens in the browser. Account deletion is in-app (see the
                // policy's Retention section); there is no deletion URL.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Chính sách đã đăng:",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = { uriHandler.openUri(CONZYX_PRIVACY_POLICY_URL) }) {
                        Text(text = "telegra.ph/Conzyx-Privacy-Policy-10-23")
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
            MarkdownText(
                markdown = if (termsShown) TERMS_OF_USE_MARKDOWN.trimIndent() else PRIVACY_POLICY_MARKDOWN.trimIndent(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
