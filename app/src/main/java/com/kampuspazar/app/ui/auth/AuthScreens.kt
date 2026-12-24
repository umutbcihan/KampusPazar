package com.kampuspazar.app.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kampuspazar.app.AppConfig
import com.kampuspazar.app.R
import com.kampuspazar.app.ui.AppViewModelProvider
import com.kampuspazar.app.ui.components.AppTextField
import com.kampuspazar.app.ui.components.Banner
import com.kampuspazar.app.ui.components.LightStatusBarIcons
import com.kampuspazar.app.ui.components.Pill
import com.kampuspazar.app.ui.components.PrimaryButton
import com.kampuspazar.app.ui.components.SecondaryButton
import com.kampuspazar.app.ui.theme.Palette

/**
 * Üstte marka gradyanı, altında yukarı kavisli beyaz form yüzeyi.
 */
@Composable
private fun AuthScaffold(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onBack: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    LightStatusBarIcons()
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .imePadding()
            .verticalScroll(rememberScrollState()),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(Palette.BrandGradient)
                .drawBehind {
                    drawCircle(Color.White.copy(alpha = 0.10f), radius = size.width * 0.45f, center = Offset(size.width, 0f))
                    drawCircle(Color.White.copy(alpha = 0.07f), radius = size.width * 0.3f, center = Offset(0f, size.height * 0.9f))
                }
                .statusBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 56.dp),
        ) {
            Column {
                if (onBack != null) {
                    Surface(onClick = onBack, shape = CircleShape, color = Color.White.copy(alpha = 0.18f), contentColor = Color.White) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri", Modifier.padding(10.dp))
                    }
                    Spacer(Modifier.height(20.dp))
                } else {
                    Spacer(Modifier.height(28.dp))
                }
                Surface(shape = RoundedCornerShape(20.dp), color = Color.White, contentColor = Palette.Emerald) {
                    Image(
                        painterResource(R.drawable.kampuspazar_mark),
                        contentDescription = "KampüsPazar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.padding(6.dp).size(52.dp).clip(RoundedCornerShape(14.dp)),
                    )
                }
                Spacer(Modifier.height(20.dp))
                Text(title, style = MaterialTheme.typography.headlineLarge, color = Color.White)
                Spacer(Modifier.height(6.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.85f))
            }
        }
        Column(
            Modifier
                .offset(y = (-28).dp)
                .background(
                    MaterialTheme.colorScheme.surfaceContainerLowest,
                    RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                )
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) { content() }
    }
}

@Composable
fun LoginScreen(onRegisterClick: () -> Unit, vm: LoginViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val s = vm.state
    AuthScaffold(
        icon = Icons.Outlined.Storefront,
        title = "KampüsPazar",
        subtitle = "Kampüsündeki öğrencilerle güvenle al, sat, takas et.",
    ) {
        Text("Tekrar hoş geldin 👋", style = MaterialTheme.typography.titleLarge)
        AppTextField(
            s.email, vm::onEmailChange, "Öğrenci e-postası",
            leadingIcon = Icons.Outlined.Email,
            placeholder = "ad.soyad@ogr.universite${AppConfig.ALLOWED_EMAIL_SUFFIX}",
            keyboardType = KeyboardType.Email,
        )
        AppTextField(
            s.password, vm::onPasswordChange, "Şifre",
            leadingIcon = Icons.Outlined.Lock,
            keyboardType = KeyboardType.Password, imeAction = ImeAction.Done, onDone = vm::login,
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            TextButton(onClick = vm::forgotPassword, enabled = !s.loading) { Text("Şifremi unuttum") }
        }
        s.error?.let { Banner(it, isError = true) }
        s.info?.let { Banner(it, isError = false) }
        PrimaryButton("Giriş yap", vm::login, Modifier.fillMaxWidth(), loading = s.loading)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("Hesabın yok mu?", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onRegisterClick) { Text("Kayıt ol", fontWeight = FontWeight.Bold) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Pill(
                "Sadece ${AppConfig.ALLOWED_EMAIL_SUFFIX} öğrenci hesapları",
                icon = Icons.Outlined.Shield,
                container = MaterialTheme.colorScheme.primaryContainer,
                content = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
fun RegisterScreen(onLoginClick: () -> Unit, vm: RegisterViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val s = vm.state
    AuthScaffold(
        icon = Icons.Outlined.School,
        title = "Hesap oluştur",
        subtitle = "Üniversite e-postanla kaydol, kampüsündeki pazara katıl.",
        onBack = onLoginClick,
    ) {
        AppTextField(s.name, vm::onNameChange, "Ad soyad", leadingIcon = Icons.Outlined.Badge,
            placeholder = "Ayşe Yılmaz", error = s.nameError)
        AppTextField(s.department, vm::onDepartmentChange, "Bölüm (isteğe bağlı)", leadingIcon = Icons.Outlined.School,
            placeholder = "Bilgisayar Mühendisliği")
        AppTextField(
            s.email, vm::onEmailChange, "Öğrenci e-postası",
            leadingIcon = Icons.Outlined.Email,
            placeholder = "ad.soyad@ogr.universite${AppConfig.ALLOWED_EMAIL_SUFFIX}",
            error = s.emailError,
            supporting = s.detectedCampus?.let { "✓ Kampüs: ${it.uppercase()}" },
            keyboardType = KeyboardType.Email,
        )
        AppTextField(s.password, vm::onPasswordChange, "Şifre", leadingIcon = Icons.Outlined.Lock,
            error = s.passwordError, supporting = "En az ${AppConfig.MIN_PASSWORD_LENGTH} karakter",
            keyboardType = KeyboardType.Password)
        AppTextField(s.confirm, vm::onConfirmChange, "Şifre (tekrar)", leadingIcon = Icons.Outlined.Lock,
            error = s.confirmError, keyboardType = KeyboardType.Password, imeAction = ImeAction.Done, onDone = vm::register)
        s.error?.let { Banner(it, isError = true) }
        PrimaryButton("Kayıt ol", vm::register, Modifier.fillMaxWidth(), loading = s.loading)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("Zaten hesabın var mı?", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onLoginClick) { Text("Giriş yap", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun VerifyEmailScreen(vm: VerifyEmailViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .widthIn(max = 480.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier
                    .size(120.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(80.dp).background(Palette.BrandGradient, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.MarkEmailUnread, null, Modifier.size(38.dp), tint = Color.White)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("E-postanı doğrula", style = MaterialTheme.typography.headlineMedium)
            Text(
                buildAnnotatedString {
                    append("Doğrulama bağlantısını ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) { append(vm.email) }
                    append(" adresine gönderdik. Bağlantıya tıkladığında bu ekran kendiliğinden açılır.")
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            vm.message?.let { Banner(it, isError = false) }
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Doğruladım, devam et", vm::check, Modifier.fillMaxWidth(), loading = vm.checking)
            SecondaryButton(
                if (vm.resendCooldown > 0) "Tekrar gönder (${vm.resendCooldown} sn)" else "E-postayı tekrar gönder",
                vm::resend,
                Modifier.fillMaxWidth(),
                enabled = vm.resendCooldown == 0,
                icon = Icons.Outlined.Verified,
            )
            TextButton(onClick = vm::logout) { Text("Farklı hesapla giriş yap") }
        }
    }
}
