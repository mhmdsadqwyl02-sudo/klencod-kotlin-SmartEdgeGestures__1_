package com.smartedge.gestures.ui

import android.content.Intent
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.smartedge.gestures.GestureAccessibilityService
import com.smartedge.gestures.SettingsViewModel

private val Glass = Color(0x24FFFFFF)
private val GlassBorder = Brush.linearGradient(listOf(Color(0x99FFFFFF), Color(0x1AFFFFFF), Color(0x66E8B849)))

@Composable
fun HomeScreen(vm: SettingsViewModel, go: (String) -> Unit) {
    val ctx = LocalContext.current
    val s = vm.s
    var running by remember { mutableStateOf(GestureAccessibilityService.isEnabled(ctx)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { running = GestureAccessibilityService.isEnabled(ctx) }
    val openAccessibility = {
        ctx.startActivity(Intent(AndroidSettings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    Screen(title = "", onBack = null) {
        // ---- header
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier.size(64.dp).background(Glass, RoundedCornerShape(20.dp)).border(1.dp, GlassBorder, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.PhoneAndroid, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(34.dp)) }
            Column(Modifier.weight(1f)) {
                Text(tr("التحكم الذكي بالإيماءات", "Smart gesture control"), fontWeight = FontWeight.ExtraBold, fontSize = 21.sp)
                Text("Smart Edge Gestures", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Muted(tr("تحكم بيد واحدة ... بكل سهولة واحتراف", "One-handed control, simple and professional"))
            }
        }

        // ---- service status
        Card(
            colors = CardDefaults.cardColors(containerColor = Glass),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.2.dp, GlassBorder),
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).background(if (running) Color(0xFF22C55E) else Color(0xFFEF4444), CircleShape))
                    Text(if (running) tr("الخدمة مفعّلة", "Service is on") else tr("الخدمة متوقفة", "Service is off"),
                        Modifier.weight(1f).padding(horizontal = 10.dp), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Switch(checked = running, onCheckedChange = { openAccessibility() })
                }
                if (!running) Muted(tr("اضغط المفتاح وفعّل Smart Edge Gestures من إعدادات إمكانية الوصول.",
                    "Flip the switch and enable Smart Edge Gestures in Accessibility settings."))
            }
        }

        // ---- big tiles (visual order is the same in both languages: left handle on the left)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BigTile(Icons.AutoMirrored.Filled.ArrowBack, MaterialTheme.colorScheme.primary, tr("القبضة\nاليسرى", "Left\nhandle"), Modifier.weight(1f)) { go("left") }
                    BigTile(Icons.AutoMirrored.Filled.ArrowForward, MaterialTheme.colorScheme.primary, tr("القبضة\nاليمنى", "Right\nhandle"), Modifier.weight(1f)) { go("right") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BigTile(Icons.Filled.GridView, Color.White, tr("المشغّل\nالسريع", "Quick\nlauncher"), Modifier.weight(1f)) { go("launcher") }
                    BigTile(Icons.Filled.FiberManualRecord, Color(0xFFEF4444), tr("مسجّل\nالشاشة", "Screen\nrecorder"), Modifier.weight(1f)) { go("recorder") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BigTile(Icons.Filled.CloudUpload, Color.White, tr("النسخ\nالاحتياطي", "Backup"), Modifier.weight(1f)) { go("backup") }
                    BigTile(Icons.Filled.Settings, Color.White, tr("الإعدادات", "Settings"), Modifier.weight(1f)) { go("general") }
                }
            }
        }

        Card(
            Modifier.fillMaxWidth().clickable { go("help") },
            colors = CardDefaults.cardColors(containerColor = Glass),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, GlassBorder),
        ) {
            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Text(tr("المساعدة", "Help"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Icon(Icons.AutoMirrored.Filled.HelpOutline, null, Modifier.padding(horizontal = 8.dp))
            }
        }
        Row(Modifier.fillMaxWidth().clickable { go("permissions") }.padding(8.dp), horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Security, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
            Text(tr("  الأذونات والأمان", "  Permissions & privacy"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
    }
}

@Composable
private fun BigTile(icon: ImageVector, tint: Color, label: String, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier.height(128.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Glass),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, GlassBorder),
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(40.dp))
            Text(label, Modifier.padding(top = 8.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}
