package com.auzef.basucu.ui

import android.content.ComponentName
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
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.URL

data class SesliDers(
    val id: String,
    val ders: String,
    val baslik: String,
    val boyut: String,
    val url: String
)

@Composable
fun SesliDerslerScreen(
    jsonUrl: String = "https://raw.githubusercontent.com/ozzasci/auzef-basucu/main/sesli_dersler.json"
) {
    val context = LocalContext.current
    var dersListesi by remember { mutableStateOf<List<SesliDers>>(emptyList()) }
    var yukleniyor by remember { mutableStateOf(true) }
    var hataMesaji by remember { mutableStateOf<String?>(null) }

    var aktifDers by remember { mutableStateOf<SesliDers?>(null) }
    var caliyorMu by remember { mutableStateOf(false) }
    var suankiKonum by remember { mutableLongStateOf(0L) }
    var toplamSure by remember { mutableLongStateOf(0L) }
    var hiz by remember { mutableFloatStateOf(1.0f) }

    var controller by remember { mutableStateOf<MediaController?>(null) }

    DisposableEffect(context) {
        val token = SessionToken(context, ComponentName(context, SesliDersService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            val mc = future.get()
            mc.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    caliyorMu = isPlaying
                }
            })
            controller = mc
            caliyorMu = mc.isPlaying
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            MediaController.releaseFuture(future)
            controller = null
        }
    }

    LaunchedEffect(controller, aktifDers, caliyorMu) {
        while (controller != null) {
            suankiKonum = controller?.currentPosition?.coerceAtLeast(0L) ?: 0L
            toplamSure = controller?.duration?.coerceAtLeast(0L) ?: 0L
            delay(1000L)
        }
    }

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
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Headphones, contentDescription = null)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = dersAdi,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${kayitlar.size} Sesli Kayıt",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Icon(
                                            imageVector = if (acik) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null
                                        )
                                    }
                                }
                            }

                            if (acik) {
                                items(kayitlar, key = { it.id }) { kayit ->
                                    val secili = aktifDers?.id == kayit.id
                                    ListItem(
                                        headlineContent = {
                                            Text(
                                                text = kayit.baslik,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = if (secili) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        supportingContent = { Text(kayit.boyut) },
                                        leadingContent = {
                                            Icon(
                                                imageVector = if (secili && caliyorMu) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                                                contentDescription = "Oynat",
                                                tint = if (secili) MaterialTheme.colorScheme.primary else LocalContentColor.current
                                            )
                                        },
                                        modifier = Modifier.clickable {
                                            val mc = controller ?: return@clickable
                                            if (aktifDers?.id == kayit.id) {
                                                if (mc.isPlaying) mc.pause() else mc.play()
                                            } else {
                                                aktifDers = kayit
                                                val mediaItem = MediaItem.Builder()
                                                    .setMediaId(kayit.id)
                                                    .setUri(kayit.url)
                                                    .setMediaMetadata(
                                                        MediaMetadata.Builder()
                                                            .setTitle(kayit.baslik)
                                                            .setArtist(kayit.ders)
                                                            .build()
                                                    )
                                                    .build()
                                                mc.setMediaItem(mediaItem)
                                                mc.playbackParameters = PlaybackParameters(hiz)
                                                mc.prepare()
                                                mc.play()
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
                    }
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
    onPlayPause: () -> Unit,
    onGeri15: () -> Unit,
    onIleri15: () -> Unit,
    onSeek: (Long) -> Unit,
    onHizDegistir: (Float) -> Unit
) {
    val hizSecenekleri = listOf(1.0f, 1.25f, 1.5f, 2.0f)

    Surface(tonalElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(
                text = ders.baslik,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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