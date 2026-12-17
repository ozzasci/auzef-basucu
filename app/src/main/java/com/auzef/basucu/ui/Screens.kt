package com.auzef.basucu.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.auzef.basucu.data.PaketEntity
import com.auzef.basucu.data.SoruEntity
import com.auzef.basucu.data.TestGecmisiEntity
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HomeScreen(
    toplamSoru: Int,
    vizeSayisi: Int,
    finalSayisi: Int,
    denemeSayisi: Int,
    yanlisSayisi: Int,
    onStartKategori: (String) -> Unit,
    onStartYanlislar: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("AUZEF Başucu", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Toplam yüklü soru: $toplamSoru", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(8.dp))
        }

        item {
            KategoriKart("Vize Soruları", "$vizeSayisi soru hazır", Color(0xFF1565C0)) { onStartKategori("vize") }
        }
        item {
            KategoriKart("Final Soruları", "$finalSayisi soru hazır", Color(0xFF2E7D32)) { onStartKategori("final") }
        }
        item {
            KategoriKart("Deneme Soruları", "$denemeSayisi soru hazır", Color(0xFFEF6C00)) { onStartKategori("deneme") }
        }
        item {
            KategoriKart("Yanlışlarım Havuzu", "$yanlisSayisi soru tekrar bekliyor", Color(0xFFC62828)) { onStartYanlislar() }
        }
    }
}

@Composable
fun KategoriKart(baslik: String, altBilgi: String, renk: Color, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = renk.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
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
            Icon(Icons.Default.UploadFile, contentDescription = null)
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
                            Text("Dönem: ${paket.donem} •${paket.soruSayisi} soru", style = MaterialTheme.typography.bodySmall)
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
fun StatsScreen(gecmis: List<TestGecmisiEntity>, yanlisSayisi: Int) {
    val toplamDogru = gecmis.sumOf { it.dogruSayisi }
    val toplamYanlis = gecmis.sumOf { it.yanlisSayisi }
    val toplamCozulen = toplamDogru + toplamYanlis
    val basari = if (toplamCozulen > 0) (toplamDogru * 100) / toplamCozulen else 0
    val sdf = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Detaylı statistikler", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Genel Başarı: %$basari", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Toplam Çözülen: $toplamCozulen  |  Doğru: $toplamDogru  \vert{}  Yanlış: $toplamYanlis")
                Text("Tekrar Bekleyen Yanlışlar: $yanlisSayisi", color = Color(0xFFC62828))
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Test Geçmişi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(gecmis, key = { it.id }) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${item.kategori.uppercase()} •${item.ders}", fontWeight = FontWeight.Bold)
                        Text("Doğru: ${item.dogruSayisi} / ${item.toplamSoru}  •  Yanlış: ${item.yanlisSayisi}")
                        Text(sdf.format(Date(item.tarih)), style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
fun AlarmSettingsScreen(
    initialEnabled: Boolean,
    initialHour: Int,
    initialMinute: Int,
    initialCount: Int,
    onSave: (Boolean, Int, Int, Int) -> Unit
) {
    var enabled by remember { mutableStateOf(initialEnabled) }
    var hour by remember { mutableStateOf(initialHour) }
    var minute by remember { mutableStateOf(initialMinute) }
    var count by remember { mutableStateOf(initialCount) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Zaman Ayarlı Bildirimler", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Günlük Test Bildirimi", style = MaterialTheme.typography.titleMedium)
            Switch(checked = enabled, onCheckedChange = { enabled = it })
        }

        Text("Bildirim Saati: %02d:%02d".format(hour, minute), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { hour = (hour + 1) % 24 }) { Text("Saat +1") }
            Button(onClick = { minute = (minute + 15) % 60 }) { Text("Dakika +15") }
        }

        Text("Testte Sorulacak Soru Sayısı: $count", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 10, 15, 20).forEach { n ->
                FilterChip(selected = count == n, onClick = { count = n }, label = { Text("$n Soru") })
            }
        }

        Button(
            onClick = { onSave(enabled, hour, minute, count) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Ayarları Kaydet")
        }
    }
}

@Composable
fun QuizScreen(
    baslik: String,
    sorular: List<SoruEntity>,
    onAnswer: (SoruEntity, Boolean) -> Unit,
    onFinish: (dogru: Int, yanlis: Int) -> Unit,
    onExit: () -> Unit
) {
    var index by remember { mutableStateOf(0) }
    var secilen by remember { mutableStateOf<String?>(null) }
    var dogruSayisi by remember { mutableStateOf(0) }
    var yanlisSayisi by remember { mutableStateOf(0) }

    val soru = sorular.getOrNull(index) ?: return

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("$baslik (${index + 1}/${sorular.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            TextButton(onClick = onExit) { Text("Çık") }
        }

        LinearProgressIndicator(
            progress = { (index + 1).toFloat() / sorular.size.toFloat() },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        )

        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("${soru.ders} •${soru.donem}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Text(soru.soruMetni, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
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
                harf == soru.dogruCevap -> Color(0xFF4CAF50).copy(alpha = 0.25f)
                harf == secilen -> Color(0xFFF44336).copy(alpha = 0.25f)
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
                Text("$harf)$metin", modifier = Modifier.padding(14.dp))
            }
        }

        if (secilen != null) {
            if (soru.aciklama.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text("Not: ${soru.aciklama}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
            Spacer(Modifier.height(12.dp))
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
