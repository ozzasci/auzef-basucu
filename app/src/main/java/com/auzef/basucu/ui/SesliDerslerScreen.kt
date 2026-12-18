package com.auzef.basucu.ui

import android.content.ComponentName
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.auzef.basucu.audio.SesliDersService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.net.URL

data class SesliDers(
    val id: String,
    val ders: String,
    val baslik: String,
    val boyut: String,
    val url: String
)

private object SesliDersPrefs {
    private const val PREF_NAME = "sesli_ders_prefs"

    fun getPosition(context: Context, id: String): Long =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getLong("pos_$id", 0L)

    fun savePosition(context: Context, id: String, pos: Long) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putLong("pos_$id", pos.coerceAtLeast(0L)).apply()
    }

    fun getCompletedIds(context: Context): Set<String> =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getStringSet("completed_ids", emptySet())?.toSet() ?: emptySet()

    fun toggleCompleted(context: Context, id: String, completed: Boolean): Set<String> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet("completed_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
        if (completed) current.add(id) else current.remove(id)
        prefs.edit().putStringSet("completed_ids", current).apply()
        return current.toSet()
    }
}

private fun getLocalAudioFile(context: Context, id: String): File {
    val dir = File(context.filesDir, "sesli_dersler")
    if (!dir.exists()) dir.mkdirs()
    return File(dir, "$id.mp3")
}

@Composable
fun SesliDerslerScreen(
    jsonUrl: String = "https://raw.githubusercontent.com/ozzasci/auzef-basucu/main/sesli_dersler.json"
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var dersListesi by remember { mutableStateOf<List<SesliDers>>(emptyList()) }
    var yukleniyor by remember { mutableStateOf(true) }
    var hataMesaji by remember { mutableStateOf<String?>(null) }

    var aktifDers by remember { mutableStateOf<SesliDers?>(null) }
    var caliyorMu by remember { mutableStateOf(false) }
    var suankiKonum by remember { mutableLongStateOf(0L) }
    var toplamSure by remember { mutableLongStateOf(0L) }
    var hiz by remember { mutableFloatStateOf(1.0f) }

    // Tamamlananlar ve ndirilenler durumu
    var tamamlananIds by remember { mutableStateOf(SesliDersPrefs.getCompletedIds(context)) }
    var indirilenIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var indiriliyorId by remember { mutableStateOf<String?>(null) }

    // Uyku zamanlayicisi (kalan dakika ve kalan saniye)
    var uykuDakika by remember { mutableStateOf(0) }
    var uykuKalanSn by remember { mutableLongStateOf(0L) }
    var showSleepDialog by remember { mutableStateOf(false) }

    var controller by remember { mutableStateOf<MediaController?>(null) }

    // Baslangicta yerel olarak indirilmis dosyalari tara
    LaunchedEffect(dersListesi) {
        if (dersListesi.isNotEmpty()) {
            indirilenIds = dersListesi.filter {
                val f = getLocalAudioFile(context, it.id)
                f.exists() && f.length() > 10_000L
            }.map { it.id }.toSet()
        }
    }

    // Dersi baslatan yardimci fonksiyon (Kaldigi yerden devam + cevrimdisi dosya destegi)
    fun oynatDers(ders: SesliDers, mc: MediaController, bastan: Boolean = false) {
        aktifDers = ders
        val localFile = getLocalAudioFile(context, ders.id)
        val uri = if (localFile.exists() && localFile.length() > 10_000L) {
            localFile.toURI().toString()
        } else {
            ders.url
        }
        val mediaItem = MediaItem.Builder()
            .setMediaId(ders.id)
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(ders.baslik)
                    .setArtist(ders.ders)
                    .build()
            )
            .build()

        val savedPos = if (bastan) 0L else SesliDersPrefs.getPosition(context, ders.id)
        mc.setMediaItem(mediaItem, savedPos)
        mc.playbackParameters = PlaybackParameters(hiz)
        mc.prepare()
        mc.play()
    }

    // Bir sonraki dersi otomatik baslat
    fun sonrakiDersiBaslat(mevcut: SesliDers, mc: MediaController) {
        val ayniDers = dersListesi.filter { it.ders == mevcut.ders }
        val idx = ayniDers.indexOfFirst { it.id == mevcut.id }
        if (idx >= 0 && idx + 1 < ayniDers.size) {
            val sonraki = ayniDers[idx + 1]
            Toast.makeText(context, "Sıradaki ders başlatılıyor: ${sonraki.baslik}", Toast.LENGTH_SHORT).show()
            oynatDers(sonraki, mc, bastan = true)
        }
    }

    DisposableEffect(context) {
        val token = SessionToken(context, ComponentName(context, SesliDersService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            val mc = future.get()
            mc.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    caliyorMu = isPlaying
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        val current = aktifDers ?: return
                        // Dersi tamamlandi isaretle ve konumu sifirla
                        tamamlananIds = SesliDersPrefs.toggleCompleted(context, current.id, true)
                        SesliDersPrefs.savePosition(context, current.id, 0L)
                        // Otomatik sonraki derse gec
                        sonrakiDersiBaslat(current, mc)
                    }
                }
            })
            controller = mc
            caliyorMu = mc.isPlaying
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            aktifDers?.let { d ->
                controller?.currentPosition?.let { pos ->
                    if (pos > 3_000L) SesliDersPrefs.savePosition(context, d.id, pos)
                }
            }
            MediaController.releaseFuture(future)
            controller = null
        }
    }

    // Konum guncelleme + hafizaya kaydetme + %95 bitince tamamlandi isaretleme
    LaunchedEffect(controller, aktifDers, caliyorMu) {
        var sayac = 0
        while (controller != null) {
            val mc = controller!!
            val pos = mc.currentPosition.coerceAtLeast(0L)
            val dur = mc.duration.coerceAtLeast(0L)
            suankiKonum = pos
            toplamSure = dur

            aktifDers?.let { d ->
                sayac++
                if (caliyorMu && sayac % 3 == 0 && pos > 2_000L) {
                    SesliDersPrefs.savePosition(context, d.id, pos)
                }
                if (dur > 10_000L && pos >= (dur * 0.95).toLong() && !tamamlananIds.contains(d.id)) {
                    tamamlananIds = SesliDersPrefs.toggleCompleted(context, d.id, true)
                }
            }
            delay(1000L)
        }
    }

    // Uyku zamanlayicisi geri sayimi
    LaunchedEffect(uykuDakika) {
        if (uykuDakika > 0) {
            uykuKalanSn = uykuDakika * 60L
            while (uykuKalanSn > 0) {
                delay(1000L)
                uykuKalanSn--
            }
            controller?.pause()
            uykuDakika = 0
            Toast.makeText(context, "Uyku zamanlayıcısı doldu, oynatma duraklatıldı.", Toast.LENGTH_SHORT).show()
        } else {
            uykuKalanSn = 0L
        }
    }

    // JSON listesini cek
    LaunchedEffect(jsonUrl) {
        yukleniyor = true
        hataMesaji = null
        try {
            val jsonText = withContext(Dispatchers.IO) {
                URL(jsonUrl).readText(Charsets.UTF_8)
            }
            val arr = JSONArray(jsonText)
            dersListesi = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        SesliDers(
                            id = obj.optString("id"),
                            ders = obj.optString("ders", "Genel Dersler"),
                            baslik = obj.optString("baslik"),
                            boyut = obj.optString("boyut"),
                            url = obj.optString("url")
                        )
                    )
                }
            }
        } catch (e: Exception) {
            hataMesaji = "Sesli dersler yüklenemedi: ${e.localizedMessage}"
        } finally {
            yukleniyor = false
        }
    }

    val grupluDersler = remember(dersListesi) { dersListesi.groupBy { it.ders } }
    var acikDersler by remember { mutableStateOf<Set<String>>(emptySet()) }

    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text("Uyku Zamanlayıcısı") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Kapalı", 15 to "15 dakika", 30 to "30 dakika", 45 to "45 dakika", 60 to "60 dakika").forEach { (dk, etiket) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    uykuDakika = dk
                                    showSleepDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = uykuDakika == dk, onClick = {
                                uykuDakika = dk
                                showSleepDialog = false
                            })
                            Spacer(Modifier.width(8.dp))
                            Text(etiket)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepDialog = false }) { Text("Kapat") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                yukleniyor -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                hataMesaji != null -> Text(
                    text = hataMesaji ?: "",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center).padding(16.dp)
                )
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        grupluDersler.forEach { (dersAdi, kayitlar) ->
                            val acik = acikDersler.contains(dersAdi)
                            val bitenSayisi = kayitlar.count { tamamlananIds.contains(it.id) }

                            item(key = "header_$dersAdi") {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            acikDersler = if (acik) acikDersler - dersAdi else acikDersler + dersAdi
                                        },
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Headphones, contentDescription = null)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = dersAdi,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${kayitlar.size} Kayıt • $bitenSayisi/${kayitlar.size} tamamlandı",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                            Icon(
                                                imageVector = if (acik) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = null
                                            )
                                        }
                                        if (kayitlar.isNotEmpty()) {
                                            Spacer(Modifier.height(8.dp))
                                            LinearProgressIndicator(
                                                progress = { bitenSayisi.toFloat() / kayitlar.size.toFloat() },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }

                            if (acik) {
                                items(kayitlar, key = { it.id }) { kayit ->
                                    val secili = aktifDers?.id == kayit.id
                                    val tamamlandi = tamamlananIds.contains(kayit.id)
                                    val indirildi = indirilenIds.contains(kayit.id)
                                    val indiriliyor = indiriliyorId == kayit.id
                                    val kayitliKonum = if (!secili) SesliDersPrefs.getPosition(context, kayit.id) else 0L

                                    ListItem(
                                        headlineContent = {
                                            Text(
                                                text = kayit.baslik,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = if (secili) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        supportingContent = {
                                            val altBilgi = buildString {
                                                append(kayit.boyut)
                                                if (indirildi) append(" • Çevrimdışı")
                                                if (kayitliKonum > 5_000L && !tamamlandi) {
                                                    append(" • Kaldığın yer: ${formatSure(kayitliKonum)}")
                                                }
                                            }
                                            Text(altBilgi)
                                        },
                                        leadingContent = {
                                            Icon(
                                                imageVector = when {
                                                    secili && caliyorMu -> Icons.Default.PauseCircle
                                                    else -> Icons.Default.PlayCircle
                                                },
                                                contentDescription = "Oynat",
                                                tint = if (secili) MaterialTheme.colorScheme.primary else LocalContentColor.current
                                            )
                                        },
                                        trailingContent = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                // Tamamlandi isareti (tikla-degistir)
                                                IconButton(onClick = {
                                                    tamamlananIds = SesliDersPrefs.toggleCompleted(context, kayit.id, !tamamlandi)
                                                }) {
                                                    Icon(
                                                        imageVector = if (tamamlandi) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                                        contentDescription = "Tamamlandı",
                                                        tint = if (tamamlandi) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                // Indir / Sil butonu
                                                if (indiriliyor) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(22.dp),
                                                        strokeWidth = 2.dp
                                                    )
                                                } else {
                                                    IconButton(onClick = {
                                                        val f = getLocalAudioFile(context, kayit.id)
                                                        if (indirildi) {
                                                            if (f.exists()) f.delete()
                                                            indirilenIds = indirilenIds - kayit.id
                                                            Toast.makeText(context, "ndirilen dosya silindi.", Toast.LENGTH_SHORT).show()
                                                        } else {
                                                            indiriliyorId = kayit.id
                                                            scope.launch {
                                                                try {
                                                                    withContext(Dispatchers.IO) {
                                                                        URL(kayit.url).openStream().use { input ->
                                                                            FileOutputStream(f).use { output ->
                                                                                input.copyTo(output)
                                                                            }
                                                                        }
                                                                    }
                                                                    indirilenIds = indirilenIds + kayit.id
                                                                    Toast.makeText(context, "Çevrimdışı dinlemek için indirildi!", Toast.LENGTH_SHORT).show()
                                                                } catch (e: Exception) {
                                                                    if (f.exists()) f.delete()
                                                                    Toast.makeText(context, "ndirme hatası: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                                                                } finally {
                                                                    indiriliyorId = null
                                                                }
                                                            }
                                                        }
                                                    }) {
                                                        Icon(
                                                            imageVector = if (indirildi) Icons.Default.DownloadDone else Icons.Default.Download,
                                                            contentDescription = if (indirildi) "Sil" else "ndir",
                                                            tint = if (indirildi) MaterialTheme.colorScheme.primary else LocalContentColor.current
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier.clickable {
                                            val mc = controller ?: return@clickable
                                            if (aktifDers?.id == kayit.id) {
                                                if (mc.isPlaying) mc.pause() else mc.play()
                                            } else {
                                                oynatDers(kayit, mc)
                                            }
                                        }
                                    )
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = aktifDers != null) {
            aktifDers?.let { ders ->
                MiniOynatici(
                    ders = ders,
                    caliyorMu = caliyorMu,
                    konumMs = suankiKonum,
                    sureMs = toplamSure,
                    hiz = hiz,
                    uykuKalanSn = uykuKalanSn,
                    onPlayPause = {
                        val mc = controller ?: return@MiniOynatici
                        if (mc.isPlaying) mc.pause() else mc.play()
                    },
                    onGeri15 = {
                        val mc = controller ?: return@MiniOynatici
                        mc.seekTo((mc.currentPosition - 15_000L).coerceAtLeast(0L))
                    },
                    onIleri15 = {
                        val mc = controller ?: return@MiniOynatici
                        val hedef = mc.currentPosition + 15_000L
                        mc.seekTo(if (toplamSure > 0) hedef.coerceAtMost(toplamSure) else hedef)
                    },
                    onSeek = { yeniKonum -> controller?.seekTo(yeniKonum) },
                    onHizDegistir = { yeniHiz ->
                        hiz = yeniHiz
                        controller?.playbackParameters = PlaybackParameters(yeniHiz)
                    },
                    onSleepClick = { showSleepDialog = true }
                )
            }
        }
    }
}

@Composable
private fun MiniOynatici(
    ders: SesliDers,
    caliyorMu: Boolean,
    konumMs: Long,
    sureMs: Long,
    hiz: Float,
    uykuKalanSn: Long,
    onPlayPause: () -> Unit,
    onGeri15: () -> Unit,
    onIleri15: () -> Unit,
    onSeek: (Long) -> Unit,
    onHizDegistir: (Float) -> Unit,
    onSleepClick: () -> Unit
) {
    val hizSecenekleri = listOf(1.0f, 1.25f, 1.5f, 2.0f)

    Surface(tonalElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = ders.baslik,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onSleepClick) {
                    Icon(Icons.Default.Bedtime, contentDescription = "Uyku zamanlayıcısı", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (uykuKalanSn > 0) "${(uykuKalanSn + 59) / 60} dk" else "Uyku",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            Slider(
                value = if (sureMs > 0) konumMs.toFloat() / sureMs.toFloat() else 0f,
                onValueChange = { oran -> if (sureMs > 0) onSeek((oran * sureMs).toLong()) },
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(formatSure(konumMs), style = MaterialTheme.typography.labelSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onGeri15) {
                        Icon(Icons.Default.Replay10, contentDescription = "15 sn geri")
                    }
                    IconButton(onClick = onPlayPause) {
                        Icon(
                            imageVector = if (caliyorMu) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Oynat / Duraklat",
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    IconButton(onClick = onIleri15) {
                        Icon(Icons.Default.Forward10, contentDescription = "15 sn ileri")
                    }
                }
                TextButton(onClick = {
                    val idx = hizSecenekleri.indexOf(hiz)
                    onHizDegistir(hizSecenekleri[(idx + 1) % hizSecenekleri.size])
                }) {
                    Text("${hiz}x", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun formatSure(ms: Long): String {
    val toplamSn = (ms / 1000).coerceAtLeast(0L)
    return "%02d:%02d".format(toplamSn / 60, toplamSn % 60)
}