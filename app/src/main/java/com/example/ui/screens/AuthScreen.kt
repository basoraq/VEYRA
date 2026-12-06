package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.onGoogleSignInClicked
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.VeyraBackground
import com.example.ui.theme.VeyraError
import com.example.ui.theme.VeyraOutline
import com.example.ui.theme.VeyraPrimary
import com.example.ui.theme.VeyraSurface
import com.example.ui.theme.VeyraText
import com.example.ui.theme.VeyraTextMuted
import com.google.firebase.auth.FirebaseUser

@Composable
fun AuthScreen(
    onAuthSuccess: (FirebaseUser?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingSilent by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { user ->
                isCheckingSilent = false
                onAuthSuccess(user)
            },
            onUnauthenticated = {
                isCheckingSilent = false
            },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VeyraBackground)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_veyra_cinema_bg),
            contentDescription = "VEYRA Sinema Atmosferi",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to VeyraBackground.copy(alpha = 0.55f),
                        0.45f to VeyraBackground.copy(alpha = 0.85f),
                        0.8f to VeyraBackground.copy(alpha = 0.98f),
                        1.0f to VeyraBackground
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 24.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.veyra_icon_art),
                    contentDescription = "VEYRA İkonu",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "VEYRA",
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 34.sp,
                    letterSpacing = 7.sp,
                    color = VeyraText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "YOUR PERSONAL ENTERTAINMENT INTELLIGENCE",
                    style = MaterialTheme.typography.labelSmall,
                    color = VeyraPrimary,
                    letterSpacing = 1.2.sp,
                    textAlign = TextAlign.Center
                )
            }

            Surface(
                shape = RoundedCornerShape(26.dp),
                color = VeyraSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, VeyraOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Kişisel Sinema Zekâna Giriş Yap",
                        style = MaterialTheme.typography.headlineMedium,
                        color = VeyraText
                    )
                    Text(
                        text = "Zevk profilin, izleme geçmişin, puanların ve VEYRA AI sohbetlerin yalnızca kendi hesabına özel olarak güvenle saklanır.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VeyraTextMuted
                    )

                    AuthFeatureRow(
                        icon = Icons.Rounded.AutoAwesome,
                        text = "Gemini destekli yapay zekâ ve görsel afiş tanıma"
                    )
                    AuthFeatureRow(
                        icon = Icons.Rounded.MovieFilter,
                        text = "Doğrulanmış izleme ve resmî platform bağlantıları"
                    )
                    AuthFeatureRow(
                        icon = Icons.Rounded.CloudDone,
                        text = "Oturumunu hatırlar ve cihazlar arası senkronize kalır"
                    )
                    AuthFeatureRow(
                        icon = Icons.Rounded.Lock,
                        text = "Kullanıcı UID izolasyonu ile tam veri gizliliği"
                    )

                    if (errorMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VeyraError.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, VeyraError.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = VeyraError,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = { user ->
                                    isLoading = false
                                    onAuthSuccess(user)
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading && !isCheckingSilent,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VeyraPrimary,
                            contentColor = VeyraBackground
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading || isCheckingSilent) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = VeyraBackground
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(if (isCheckingSilent) "Oturum kontrol ediliyor..." else "Giriş yapılıyor...")
                        } else {
                            Text(
                                text = "Google ile Giriş Yap / Hesap Oluştur",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = VeyraPrimary.copy(alpha = 0.14f),
            modifier = Modifier.size(32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = VeyraPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = VeyraText
        )
    }
}
