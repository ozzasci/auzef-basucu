package com.auzef.basucu.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auzef.basucu.alarm.AlarmSlotConfig
import com.auzef.basucu.data.PaketEntity
import com.auzef.basucu.data.SavedQuizSession
import com.auzef.basucu.data.SoruEntity
import com.auzef.basucu.data.TestGecmisiEntity
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

@Composable
fun HomeScreen(
    toplamSoru: Int,
    seciliSoruLimiti: Int,
    onSoruLimitiDegistir: (Int) -> Unit,
    sinavAdi: String,
    sinavKalanGun: Long?,
    vizeSayisi: Int,
    finalSayisi: Int,
    denemeSayisi: Int,
    yanlisSayisi: Int,
    yildizSayisi: Int,
    savedSession: SavedQuizSession?,
    onResumeSession: () -> Unit,
    onDiscardSession: () -> Unit,
    paketler: List<PaketEntity>,
    onStartKategori: (String) -> Unit,
    onStartPaket: (PaketEntity) -> Unit,
    onStartYanlislar: () -> Unit,
    onStartYildizlar: () -> Unit,
    onSearchQuestions: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale("tr")) }
    val dateFormat = remember { SimpleDateFormat("dd MMMM yyyy, EEEE", Locale("tr")) }
    var currentTime by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("AUZEF Tarih Asistanı", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "${timeFormat.format(Date(currentTime))}  •  ${dateFormat.format(Date(currentTime))}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text("Toplam yüklü soru: $toplamSoru", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)

            if (sinavKalanGun != null) {
                Spacer(Modifier.height(10.dp))
                val mesaj = when {
                    sinavKalanGun > 0 -> "$sinavAdi sınavına $sinavKalanGun gün kaldı"
                    sinavKalanGun == 0L -> "$sinavAdi sınavı bugün! Başarılar."
                    else -> "$sinavAdi sınavı geçti (${-sinavKalanGun} gün önce)"
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.DateRange, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            mesaj,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (savedSession != null) {
                Spacer(Modifier.height(10.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF00897B).copy(alpha = 0.16f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Yarım Kalan Test: ${savedSession.baslik}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Soru ${savedSession.index + 1} / ${savedSession.soruIds.size} • D:${savedSession.dogruSayisi} Y:${savedSession.yanlisSayisi}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onResumeSession) { Text("Devam Et") }
                            TextButton(onClick = onDiscardSession) { Text("Sil") }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Soru içinde ara (ör. Lozan, Kırım)") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = {
                        if (searchQuery.isNotBlank()) onSearchQuestions(searchQuery.trim())
                    }) {
                        Icon(Icons.Default.Search, contentDescription = "Ara")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))
            Text("Test Soru Sayısı", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(10 to "10", 20 to "20", 30 to "30", 50 to "50", 0 to "Tümü").forEach { (limit, etiket) ->
                    FilterChip(
                        selected = seciliSoruLimiti == limit,
                        onClick = { onSoruLimitiDegistir(limit) },
                        label = { Text(etiket) }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        item { KategoriKart("Vize Soruları", "$vizeSayisi soru hazır", Color(0xFF1565C0)) { onStartKategori("vize") } }
        item { KategoriKart("Final Soruları", "$finalSayisi soru hazır", Color(0xFF2E7D32)) { onStartKategori("final") } }
        item { KategoriKart("Deneme Soruları", "$denemeSayisi soru hazır", Color(0xFFEF6C00)) { onStartKategori("deneme") } }
        item { KategoriKart("Yanlışlarım Havuzu", "$yanlisSayisi soru tekrar bekliyor", Color(0xFFC62828)) { onStartYanlislar() } }
        item { KategoriKart("Yıldızlı Sorularım", "$yildizSayisi favori soru", Color(0xFFF9A825)) { onStartYildizlar() } }

        if (paketler.isNotEmpty()) {
            item {
                Spacer(Modifier.height(8.dp))
                Text("Ders Bazlı Testler (${paketler.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(paketler, key = { it.id }) { paket ->
                Card(
                    onClick = { onStartPaket(paket) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(paket.ders, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("${paket.kategori.uppercase()} • ${paket.soruSayisi} soru", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        Icon(Icons.Default.PlayArrow, contentDescription = "Başlat", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun KategoriKart(baslik: String, altBilgi: String, renk: Color, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = renk.copy(alpha = 0.14f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(baslik, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = renk)
                Text(altBilgi, style = MaterialTheme.typography.bodyMedium)
            }
            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = renk)
        }
    }
}

@Composable
fun JsonManagerScreen(
    paketler: List<PaketEntity>,
    onPickJson: (String) -> Unit,
    onDeletePaket: (Long) -> Unit
) {
    var seciliKategori by remember { mutableStateOf("vize") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("JSON Soru Yönetimi", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("vize" to "Vize", "final" to "Final", "deneme" to "Deneme").forEach { (key, label) ->
                FilterChip(
                    selected = seciliKategori == key,
                    onClick = { seciliKategori = key },
                    label = { Text(label) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { onPickJson(seciliKategori) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Seçili Kategoriye JSON Yükle")
        }

        Spacer(Modifier.height(16.dp))
        Text("Yüklü Paketler (${paketler.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(paketler, key = { it.id }) { paket ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${paket.ders} (${paket.kategori.uppercase()})", fontWeight = FontWeight.Bold)
                            Text("Dönem: ${paket.donem} • ${paket.soruSayisi} soru", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onDeletePaket(paket.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Sil", tint = Color(0xFFC62828))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatsScreen(gecmis: List<TestGecmisiEntity>, yanlisSayisi: Int, yildizSayisi: Int, onClearHistory: () -> Unit, onClearWrong: () -> Unit, onClearStars: () -> Unit) {
    val toplamDogru = gecmis.sumOf { it.dogruSayisi }
    val toplamYanlis = gecmis.sumOf { it.yanlisSayisi }
    val toplamCozulen = toplamDogru + toplamYanlis
    val basari = if (toplamCozulen > 0) (toplamDogru * 100) / toplamCozulen else 0
    val sdf = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    val dersBazli = remember(gecmis) {
        gecmis.groupBy { it.ders }.map { (ders, list) ->
            val d = list.sumOf { it.dogruSayisi }
            val t = list.sumOf { it.toplamSoru }
            val yuzde = if (t > 0) (d * 100) / t else 0
            Triple(ders, d to t, yuzde)
        }.sortedByDescending { it.third }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            var showClearDialog by remember { mutableStateOf(false) }
            if (showClearDialog) {
                AlertDialog(
                    onDismissRequest = { showClearDialog = false },
                    title = { Text("Geçmişi Sıfırla") },
                    text = { Text("Tüm test geçmişiniz silinecektir. Emin misiniz?") },
                    confirmButton = {
                        TextButton(onClick = {
                            onClearHistory()
                            showClearDialog = false
                        }) { Text("Evet, Sıfırla", color = Color(0xFFC62828)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showClearDialog = false }) { Text("ptal") }
                    }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Detaylı statistikler", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (gecmis.isNotEmpty()) {
                    TextButton(onClick = { showClearDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFFC62828))
                        Spacer(Modifier.width(4.dp))
                        Text("Sıfırla", color = Color(0xFFC62828))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Genel Başarı: %$basari", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(
                        progress = { (basari / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    )
                    Text("Toplam Çözülen: $toplamCozulen  |  Doğru: $toplamDogru  |  Yanlış: $toplamYanlis")
                    var showClearWrongDialog by remember { mutableStateOf(false) }
                    if (showClearWrongDialog) {
                        AlertDialog(
                            onDismissRequest = { showClearWrongDialog = false },
                            title = { Text("Yanlışları Temizle") },
                            text = { Text("Yanlışlarım havuzundaki tüm sorular temizlenecektir. Emin misiniz?") },
                            confirmButton = {
                                TextButton(onClick = {
                                    onClearWrong()
                                    showClearWrongDialog = false
                                }) { Text("Evet, Temizle", color = Color(0xFFC62828)) }
                            },
                            dismissButton = {
                                TextButton(onClick = { showClearWrongDialog = false }) { Text("ptal") }
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tekrar Bekleyen Yanlışlar: $yanlisSayisi", color = Color(0xFFC62828))
                        if (yanlisSayisi > 0) {
                            TextButton(
                                onClick = { showClearWrongDialog = true },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Text("Temizle", color = Color(0xFFC62828))
                            }
                        }
                    }
                    var showClearStarsDialog by remember { mutableStateOf(false) }
                    if (showClearStarsDialog) {
                        AlertDialog(
                            onDismissRequest = { showClearStarsDialog = false },
                            title = { Text("Yıldızlıları Temizle") },
                            text = { Text("Tüm yıldızlı favori sorularınız temizlenecektir. Emin misiniz?") },
                            confirmButton = {
                                TextButton(onClick = {
                                    onClearStars()
                                    showClearStarsDialog = false
                                }) { Text("Evet, Temizle", color = Color(0xFFC62828)) }
                            },
                            dismissButton = {
                                TextButton(onClick = { showClearStarsDialog = false }) { Text("ptal") }
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Yıldızlı Favori Sorular: $yildizSayisi", color = Color(0xFFF9A825))
                        if (yildizSayisi > 0) {
                            TextButton(
                                onClick = { showClearStarsDialog = true },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Text("Temizle", color = Color(0xFFC62828))
                            }
                        }
                    }
                }
            }
        }

        if (dersBazli.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text("Ders Bazlı Başarı Barları", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(dersBazli) { (ders, dt, yuzde) ->
                val barColor = when {
                    yuzde >= 75 -> Color(0xFF2E7D32)
                    yuzde >= 50 -> Color(0xFFEF6C00)
                    else -> Color(0xFFC62828)
                }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(ders, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text("%$yuzde (${dt.first}/${dt.second})", fontWeight = FontWeight.Bold, color = barColor)
                        }
                        LinearProgressIndicator(
                            progress = { (yuzde / 100f).coerceIn(0f, 1f) },
                            color = barColor,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("Test Geçmişi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        items(gecmis, key = { it.id }) { item ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${item.kategori.uppercase()} • ${item.ders}", fontWeight = FontWeight.Bold)
                    Text("Doğru: ${item.dogruSayisi} / ${item.toplamSoru}  •  Yanlış: ${item.yanlisSayisi}")
                    Text(sdf.format(Date(item.tarih)), style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    themeMode: String,
    onThemeChange: (String) -> Unit,
    fontScale: String,
    onFontScaleChange: (String) -> Unit,
    soundEnabled: Boolean,
    onSoundChange: (Boolean) -> Unit,
    hapticEnabled: Boolean,
    onHapticChange: (Boolean) -> Unit,
    initialExamName: String,
    initialExamDay: Int,
    initialExamMonth: Int,
    initialExamYear: Int,
    onSaveExamDate: (String, Int, Int, Int) -> Unit,
    initialSlots: List<AlarmSlotConfig>,
    initialCount: Int,
    currentVersion: String,
    onSaveAlarms: (List<AlarmSlotConfig>, Int) -> Unit,
    onCheckUpdate: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    var examName by remember { mutableStateOf(initialExamName) }
    var examDay by remember { mutableStateOf(initialExamDay) }
    var examMonth by remember { mutableStateOf(initialExamMonth) }
    var examYear by remember { mutableStateOf(initialExamYear) }

    var slots by remember { mutableStateOf(initialSlots) }
    var count by remember { mutableStateOf(initialCount) }

    val ctx = LocalContext.current
    fun openUrl(url: String) {
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {}
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Ayarlar", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        // 1. TEMA, YAZI BOYUTU, SES VE TTREŞM
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Görünüm, Yazı & Geri Bildirim", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Tema", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("system" to "Sistem", "light" to "Açık", "dark" to "Koyu").forEach { (key, label) ->
                        FilterChip(selected = themeMode == key, onClick = { onThemeChange(key) }, label = { Text(label) })
                    }
                }
                Text("Soru Yazı Boyutu", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("small" to "Küçük", "normal" to "Normal", "large" to "Büyük").forEach { (key, label) ->
                        FilterChip(selected = fontScale == key, onClick = { onFontScaleChange(key) }, label = { Text(label) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Ses Efektleri", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = soundEnabled, onCheckedChange = onSoundChange)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Hafif Titreşim (Haptic)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = hapticEnabled, onCheckedChange = onHapticChange)
                }
            }
        }

        // 2. SINAV GER SAYIM SAYACI
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sınav Geri Sayım Sayacı", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = examName,
                    onValueChange = { examName = it },
                    label = { Text("Sınav Adı (ör. AUZEF Final)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Seçili Tarih: %02d.%02d.%d".format(examDay, examMonth, examYear),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { examDay = if (examDay >= 31) 1 else examDay + 1 }) { Text("Gün +1") }
                    OutlinedButton(onClick = { examMonth = if (examMonth >= 12) 1 else examMonth + 1 }) { Text("Ay +1") }
                    OutlinedButton(onClick = { examYear = if (examYear >= 2030) 2026 else examYear + 1 }) { Text("Yıl +1") }
                }
                Button(
                    onClick = { onSaveExamDate(examName.ifBlank { "AUZEF Sınavı" }, examDay, examMonth, examYear) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sınav Tarihini Kaydet")
                }
            }
        }

        // 3. SABAH / ÖLE / AKŞAM BLDRMLER
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Günlük Test Bildirimleri (Sabah / Öğle / Akşam)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                slots.forEachIndexed { i, slot ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${slot.label}: %02d:%02d".format(slot.hour, slot.minute), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Switch(
                                checked = slot.enabled,
                                onCheckedChange = { checked ->
                                    slots = slots.toMutableList().also { it[i] = slot.copy(enabled = checked) }
                                }
                            )
                        }
                        if (slot.enabled) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    slots = slots.toMutableList().also { it[i] = slot.copy(hour = (slot.hour + 1) % 24) }
                                }) { Text("Saat +1") }
                                OutlinedButton(onClick = {
                                    slots = slots.toMutableList().also { it[i] = slot.copy(minute = (slot.minute + 15) % 60) }
                                }) { Text("Dakika +15") }
                            }
                        }
                    }
                    if (i < slots.lastIndex) HorizontalDivider()
                }

                Text("Bildirimde Sorulacak Soru Sayısı: $count", style = MaterialTheme.typography.bodyLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 20).forEach { n ->
                        FilterChip(selected = count == n, onClick = { count = n }, label = { Text("$n Soru") })
                    }
                }

                Button(
                    onClick = { onSaveAlarms(slots, count) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tüm Bildirim Saatlerini Kaydet")
                }
            }
        }

        // 4. SÜRÜM & GÜNCELLEME
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Uygulama Hakkında", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Mevcut Sürüm: v$currentVersion", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                OutlinedButton(
                    onClick = onCheckUpdate,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Güncellemeleri Denetle")
                }
            }
        }

                // 4.5 YEDEKLEME & GER YÜKLEME
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Yedekleme & Geri Yükleme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "statistikleri, yıldızlı soruları ve tüm ayarları JSON olarak yedekleyip geri yükleyebilirsiniz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Button(
                    onClick = onExportBackup,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Yedek Dışa Aktar (JSON)")
                }
                OutlinedButton(
                    onClick = onImportBackup,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Yedekten Geri Yükle")
                }
            }
        }

        // 5. LETŞM & WHATSAPP
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("letişim", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(
                    onClick = { openUrl("https://wa.me/905309082276") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color.White)
                ) {
                    Icon(Icons.Default.Phone, contentDescription = "WhatsApp")
                    Spacer(Modifier.width(8.dp))
                    Text("WhatsApp: 0530 908 22 76")
                }
            }
        }

        // 6. SOSYAL MEDYA
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sosyal Medya", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { openUrl("https://wa.me/905309082276") }, modifier = Modifier.weight(1f)) { Text("WhatsApp") }
                    OutlinedButton(onClick = { openUrl("https://t.me/") }, modifier = Modifier.weight(1f)) { Text("Telegram") }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { openUrl("https://www.instagram.com/") }, modifier = Modifier.weight(1f)) { Text("Instagram") }
                    OutlinedButton(onClick = { openUrl("https://www.threads.net/") }, modifier = Modifier.weight(1f)) { Text("Threads") }
                }
            }
        }

        // 7. AUZEF VE FAYDALI LNKLER
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("AUZEF ve Faydalı Linkler", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                Text("AUZEF", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                LinkRow("AUZEF Ana Sayfa", "https://auzef.istanbul.edu.tr", ::openUrl)
                LinkRow("AKSS Giriş", "https://aksis.istanbul.edu.tr", ::openUrl)
                LinkRow("AUZEF Çözüm Merkezi", "https://auzefcozum.istanbul.edu.tr", ::openUrl)

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Devlet", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                LinkRow("e-Devlet Kapısı", "https://www.turkiye.gov.tr", ::openUrl)
                LinkRow("CMER", "https://www.cimer.gov.tr", ::openUrl)
                LinkRow("Resmî Gazete", "https://www.resmigazete.gov.tr", ::openUrl)

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Sağlık", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                LinkRow("MHRS (Randevu)", "https://www.mhrs.gov.tr", ::openUrl)
                LinkRow("e-Nabız", "https://enabiz.gov.tr", ::openUrl)
                LinkRow("T.C. Sağlık Bakanlığı", "https://www.saglik.gov.tr", ::openUrl)

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Medya", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                LinkRow("TRT Haber", "https://www.trthaber.com", ::openUrl)
                LinkRow("Anadolu Ajansı", "https://www.aa.com.tr", ::openUrl)

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Tarih", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                LinkRow("TDV slam Ansiklopedisi", "https://islamansiklopedisi.org.tr", ::openUrl)
                LinkRow("Türk Tarih Kurumu", "https://www.ttk.gov.tr", ::openUrl)
                LinkRow("Devlet Arşivleri Başkanlığı", "https://www.devletarsivleri.gov.tr", ::openUrl)
            }
        }

        // 8. TELF HAKKI
        Text(
            "© 2026 AUZEF Tarih Asistanı • Tüm hakları saklıdır.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp)
        )
    }
}

@Composable
fun QuizScreen(
    baslik: String,
    sorular: List<SoruEntity>,
    initialIndex: Int = 0,
    initialDogru: Int = 0,
    initialYanlis: Int = 0,
    fontScale: String = "normal",
    starredIds: Set<Long>,
    onToggleStar: (Long) -> Unit,
    onProgressSave: (index: Int, dogru: Int, yanlis: Int) -> Unit,
    onAnswer: (SoruEntity, Boolean) -> Unit,
    onFinish: (dogru: Int, yanlis: Int) -> Unit,
    onExit: () -> Unit
) {
    var index by remember { mutableStateOf(initialIndex.coerceIn(0, (sorular.size - 1).coerceAtLeast(0))) }
    var secilen by remember { mutableStateOf<String?>(null) }
    var dogruSayisi by remember { mutableStateOf(initialDogru) }
    var yanlisSayisi by remember { mutableStateOf(initialYanlis) }

    val soru = sorular.getOrNull(index) ?: return
    val scrollState = rememberScrollState()
    val isStarred = soru.id in starredIds

    val qFontSize = when (fontScale) {
        "small" -> 15.sp
        "large" -> 21.sp
        else -> 18.sp
    }
    val oFontSize = when (fontScale) {
        "small" -> 13.sp
        "large" -> 18.sp
        else -> 15.sp
    }

    LaunchedEffect(index) {
        scrollState.scrollTo(0)
        onProgressSave(index, dogruSayisi, yanlisSayisi)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "$baslik (${index + 1}/${sorular.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { onToggleStar(soru.id) }) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Yıldızla",
                    tint = if (isStarred) Color(0xFFF9A825) else MaterialTheme.colorScheme.outline
                )
            }
            TextButton(onClick = onExit) { Text("Çık") }
        }

        LinearProgressIndicator(
            progress = { (index + 1).toFloat() / sorular.size.toFloat() },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
        ) {
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "${soru.ders} • ${soru.donem}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        soru.soruMetni,
                        fontSize = qFontSize,
                        lineHeight = (qFontSize.value + 6).sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            val secenekler = listOf(
                "A" to soru.secenekA,
                "B" to soru.secenekB,
                "C" to soru.secenekC,
                "D" to soru.secenekD,
                "E" to soru.secenekE
            ).filter { it.second.isNotBlank() }

            secenekler.forEach { (harf, metin) ->
                val renk = when {
                    secilen == null -> MaterialTheme.colorScheme.surfaceVariant
                    harf == soru.dogruCevap -> Color(0xFF4CAF50).copy(alpha = 0.28f)
                    harf == secilen -> Color(0xFFF44336).copy(alpha = 0.28f)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                Card(
                    onClick = {
                        if (secilen == null) {
                            secilen = harf
                            val dogruMu = harf == soru.dogruCevap
                            if (dogruMu) dogruSayisi++ else yanlisSayisi++
                            onAnswer(soru, dogruMu)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = renk)
                ) {
                    Text(
                        "$harf) $metin",
                        fontSize = oFontSize,
                        lineHeight = (oFontSize.value + 5).sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (secilen != null && soru.aciklama.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Not: ${soru.aciklama}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
        }

        if (secilen != null) {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (index + 1 < sorular.size) {
                        index++
                        secilen = null
                    } else {
                        onFinish(dogruSayisi, yanlisSayisi)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (index + 1 < sorular.size) "Sonraki Soru" else "Testi Bitir")
            }
        }
    }
}

@Composable
private fun LinkRow(title: String, url: String, onOpen: (String) -> Unit) {
    TextButton(
        onClick = { onOpen(url) },
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
        }
    }
}

fun hesaplaKalanGun(gun: Int, ay: Int, yil: Int): Long {
    val bugun = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val hedef = Calendar.getInstance().apply {
        set(Calendar.YEAR, yil)
        set(Calendar.MONTH, (ay - 1).coerceIn(0, 11))
        set(Calendar.DAY_OF_MONTH, gun.coerceIn(1, 31))
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val diff = hedef.timeInMillis - bugun.timeInMillis
    return TimeUnit.MILLISECONDS.toDays(diff)
}