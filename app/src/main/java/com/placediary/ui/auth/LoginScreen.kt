package com.placediary.ui.auth

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.placediary.R
import com.placediary.data.repository.AuthRepository
import com.placediary.data.toUserMessage
import com.placediary.ui.appViewModel
import com.placediary.ui.components.PdButton
import com.placediary.ui.components.PdIcon
import com.placediary.ui.components.PhotoThumb
import com.placediary.ui.components.ScreenColumn
import com.placediary.ui.theme.BrandPrimary
import com.placediary.ui.theme.BrandPrimaryDark
import com.placediary.ui.theme.BrandPrimarySoft
import com.placediary.ui.theme.PdText
import com.placediary.ui.theme.StatusDanger
import com.placediary.ui.theme.TextSecondary
import kotlinx.coroutines.launch

class LoginViewModel(private val auth: AuthRepository) : ViewModel() {
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun signIn(activity: Activity) {
        if (loading) return
        loading = true
        error = null
        viewModelScope.launch {
            when (val result = requestGoogleToken(activity)) {
                is GoogleSignInResult.Success -> {
                    auth.signInWithGoogle(result.token.idToken, result.token.rawNonce)
                        .onFailure {
                            // Kèm chi tiết kỹ thuật để dễ tìm nguyên nhân khi cấu hình Supabase/Google chưa đúng
                            val detail = it.message?.lineSequence()?.firstOrNull()?.take(160) ?: it::class.simpleName
                            error = "${it.toUserMessage()}\n($detail)"
                        }
                }
                // Google cũng trả về "hủy" khi package/SHA-1 của client Android chưa khớp, nên không im lặng
                is GoogleSignInResult.Cancelled -> {
                    val detail = result.detail?.take(140) ?: "đã hủy"
                    error = "Đăng nhập chưa hoàn tất. Nếu bạn đã chọn tài khoản mà vẫn quay lại đây, " +
                        "hãy kiểm tra client Android trên Google Cloud (package và SHA-1).\n($detail)"
                }
                is GoogleSignInResult.Failure -> error = result.message
            }
            loading = false
        }
    }
}

@Composable
fun LoginScreen() {
    val vm = appViewModel { LoginViewModel(it.authRepository) }
    val activity = LocalContext.current as Activity

    ScreenColumn {
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(40.dp))
            Box(
                Modifier.size(76.dp).clip(RoundedCornerShape(22.dp)).background(BrandPrimary),
                contentAlignment = Alignment.Center,
            ) { PdIcon(R.drawable.ic_map_pin, tint = androidx.compose.ui.graphics.Color.White, size = 36.dp) }
            Text("PlaceDiary", style = PdText.H1, modifier = Modifier.padding(top = 20.dp))
            Text(
                "Lưu giữ mọi nơi bạn đã đi qua — một mình hay cùng nhóm bạn.",
                style = PdText.Body.copy(color = TextSecondary),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
            Row(
                Modifier.padding(top = 28.dp).fillMaxWidth().height(112.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                PhotoThumb(null, Modifier.weight(1f).height(84.dp), tintIndex = 0, radius = 16.dp)
                PhotoThumb(null, Modifier.weight(1.1f).height(112.dp), tintIndex = 1, radius = 16.dp)
                PhotoThumb(null, Modifier.weight(1f).height(84.dp), tintIndex = 2, radius = 16.dp)
            }
            Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FeatureRow(R.drawable.ic_camera, "Check-in kèm ảnh, đánh giá và chi phí")
                FeatureRow(R.drawable.ic_users, "Nhật ký chung cùng nhóm bạn")
            }
        }
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            vm.error?.let {
                Text(
                    it,
                    style = PdText.Caption.copy(color = StatusDanger),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            PdButton("Tiếp tục với Google", { vm.signIn(activity) }, Modifier.fillMaxWidth(), loading = vm.loading)
            Text(
                "Bằng việc tiếp tục, bạn đồng ý với Điều khoản sử dụng và Chính sách quyền riêng tư.",
                style = PdText.Caption.copy(color = TextSecondary),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Composable
private fun FeatureRow(iconRes: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(BrandPrimarySoft), contentAlignment = Alignment.Center) {
            PdIcon(iconRes, tint = BrandPrimaryDark, size = 18.dp)
        }
        Text(text, style = PdText.BodyMedium)
    }
}
