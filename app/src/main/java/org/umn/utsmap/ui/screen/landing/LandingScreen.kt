package org.umn.utsmap.ui.screen.landing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.EarthyBrownDark
import org.umn.utsmap.ui.theme.MutedGreen

@Composable
fun LandingScreen(
    viewModel: LandingViewModel = viewModel(),
    onTenantClick: () -> Unit,
    onOwnerClick: () -> Unit,
    onLoginClick: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 28.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(modifier = Modifier.height(24.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Canvas(modifier = Modifier.size(64.dp)) {
                        val w = size.width
                        val h = size.height
                        val stroke = Stroke(
                            width = 5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                        val roofPath = Path().apply {
                            moveTo(w * 0.14f, h * 0.44f)
                            lineTo(w * 0.50f, h * 0.16f)
                            lineTo(w * 0.86f, h * 0.44f)
                            lineTo(w * 0.86f, h * 0.84f)
                            lineTo(w * 0.14f, h * 0.84f)
                            close()
                        }
                        drawPath(
                            path = roofPath,
                            color = EarthyBrownDark,
                            style = stroke
                        )
                        drawRoundRect(
                            color = MutedGreen,
                            topLeft = Offset(w * 0.42f, h * 0.56f),
                            size = Size(w * 0.16f, h * 0.28f),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }

                    Text(
                        text = "Kostelle",
                        color = EarthyBrownDark,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1).sp
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.selectTenantRole()
                            onTenantClick()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("btn_role_tenant"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EarthyBrown)
                    ) {
                        Text(
                            text = "Cari Kos",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.selectOwnerRole()
                            onOwnerClick()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("btn_role_owner"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, EarthyBrown),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EarthyBrown)
                    ) {
                        Text(
                            text = "Daftar sebagai Pemilik Kos",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = EarthyBrown
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sudah punya akun?",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = onLoginClick,
                            modifier = Modifier.testTag("btn_landing_login")
                        ) {
                            Text(
                                text = "Masuk di sini",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = EarthyBrown
                            )
                        }
                    }
                }
            }
        }
    }
}
