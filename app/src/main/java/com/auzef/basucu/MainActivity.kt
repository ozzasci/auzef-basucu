package com.auzef.basucu

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.auzef.basucu.alarm.AlarmHelper
import com.auzef.basucu.data.*
import com.auzef.basucu.ui.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AlarmHelper.createNotificationChannel(this)

        val db = AppDatabase.getInstance(this)
        val dao = db.dao()

        val fromNotif = intent?.getBooleanExtra(AlarmHelper.EXTRA_FROM_NOTIFICATION, false) ?: false
        val notifQCount = intent?.getIntExtra(AlarmHelper.EXTRA_QUESTION_COUNT, 5) ?: 5

        val currentVersion = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0.1"
        } catch (_: Exception) {
            "1.0.1"
        }

        setContent {
            MaterialTheme {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()

                var aktifSekme by remember { mutableStateOf(0) }
                var bekleyenKategori by remember { mutableStateOf("vize") }

                var aktifQuizBaslik by remember { mutableStateOf<String?>(null) }
                var aktifQuizSorular by remember { mutableStateOf<List<SoruEntity>>(emptyList()) }
                var aktifQuizKategori by remember { mutableStateOf("deneme") }

                val toplamSoru by dao.observeToplamSoruSayisi().collectAsState(initial = 0)
                val vizeSayisi by dao.observeKategoriSoruSayisi("vize").collectAsState(initial = 0)
                val finalSayisi by dao.observeKategoriSoruSayisi("final").collectAsState(initial = 0)
                val denemeSayisi by dao.observeKategoriSoruSayisi("deneme").collectAsState(initial = 0)
                val yanlisSorular by dao.observeYanlisSorular().collectAsState(initial = emptyList())
                val paketler by dao.getAllPaketler().collectAsState(initial = emptyList())
                val gecmis by dao.observeTestGecmisi().collectAsState(initial = emptyList())

                val notifPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) {}

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    if (fromNotif) {
                        val liste = dao.getRandomSorular(notifQCount)
                        if (liste.isNotEmpty()) {
                            aktifQuizBaslik = "Günlük Mini Test"
                            aktifQuizKategori = "bildirim"
                            aktifQuizSorular = liste
                        }
                    }
                }

                val jsonPicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri ->
                    uri?.let {
                        scope.launch {
                            try {
                                val text = context.contentResolver.openInputStream(it)?.bufferedReader()?.use { r -> r.readText() } ?: ""
                                val sonuc = JsonImporter.importFromJson(dao, text, bekleyenKategori)
                                sonuc.onSuccess { adet ->
                                    Toast.makeText(context, "$adet soru eksiksiz yüklendi!", Toast.LENGTH_LONG).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, "Hata: ${err.message}", Toast.LENGTH_LONG).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Dosya okunamadı: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }

                if (aktifQuizSorular.isNotEmpty() && aktifQuizBaslik != null) {
                    QuizScreen(
                        baslik = aktifQuizBaslik!!,
                        sorular = aktifQuizSorular,
                        onAnswer = { soru, dogruMu ->
                            scope.launch {
                                if (dogruMu) dao.isaretleDogru(soru.id) else dao.isaretleYanlis(soru.id)
                            }
                        },
                        onFinish = { dogru, yanlis ->
                            scope.launch {
                                dao.insertTestGecmisi(
                                    TestGecmisiEntity(
                                        kategori = aktifQuizKategori,
                                        ders = aktifQuizBaslik ?: "Karışık",
                                        toplamSoru = dogru + yanlis,
                                        dogruSayisi = dogru,
                                        yanlisSayisi = yanlis
                                    )
                                )
                                Toast.makeText(context, "Test bitti! Doğru: $dogru, Yanlış: $yanlis", Toast.LENGTH_LONG).show()
                                aktifQuizSorular = emptyList()
                                aktifQuizBaslik = null
                                aktifSekme = 2
                            }
                        },
                        onExit = {
                            aktifQuizSorular = emptyList()
                            aktifQuizBaslik = null
                        }
                    )
                } else {
                    Scaffold(
                        bottomBar = {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = aktifSekme == 0,
                                    onClick = { aktifSekme = 0 },
                                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                                    label = { Text("Ana Sayfa") }
                                )
                                NavigationBarItem(
                                    selected = aktifSekme == 1,
                                    onClick = { aktifSekme = 1 },
                                    icon = { Icon(Icons.Default.UploadFile, contentDescription = null) },
                                    label = { Text("JSON") }
                                )
                                NavigationBarItem(
                                    selected = aktifSekme == 2,
                                    onClick = { aktifSekme = 2 },
                                    icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                                    label = { Text("statistik") }
                                )
                                NavigationBarItem(
                                    selected = aktifSekme == 3,
                                    onClick = { aktifSekme = 3 },
                                    icon = { Icon(Icons.Default.Notifications, contentDescription = null) },
                                    label = { Text("Bildirim") }
                                )
                            }
                        }
                    ) { padding ->
                        Box(modifier = Modifier.padding(padding)) {
                            when (aktifSekme) {
                                0 -> HomeScreen(
                                    toplamSoru = toplamSoru,
                                    vizeSayisi = vizeSayisi,
                                    finalSayisi = finalSayisi,
                                    denemeSayisi = denemeSayisi,
                                    yanlisSayisi = yanlisSorular.size,
                                    paketler = paketler,
                                    onStartKategori = { kat ->
                                        scope.launch {
                                            val liste = dao.getSorularByKategori(kat)
                                            if (liste.isEmpty()) {
                                                Toast.makeText(context, "Bu kategoride henüz soru yok.", Toast.LENGTH_SHORT).show()
                                            } else {
                                                aktifQuizBaslik = "${kat.uppercase()} Testi"
                                                aktifQuizKategori = kat
                                                aktifQuizSorular = liste
                                            }
                                        }
                                    },
                                    onStartPaket = { paket ->
                                        scope.launch {
                                            val liste = dao.getSorularByPaket(paket.id)
                                            if (liste.isEmpty()) {
                                                Toast.makeText(context, "Bu pakette soru bulunamadı.", Toast.LENGTH_SHORT).show()
                                            } else {
                                                aktifQuizBaslik = paket.ders
                                                aktifQuizKategori = paket.kategori
                                                aktifQuizSorular = liste
                                            }
                                        }
                                    },
                                    onStartYanlislar = {
                                        scope.launch {
                                            val liste = dao.getYanlisSorular()
                                            if (liste.isEmpty()) {
                                                Toast.makeText(context, "Tekrar bekleyen yanlış soru yok.", Toast.LENGTH_SHORT).show()
                                            } else {
                                                aktifQuizBaslik = "Yanlışlarım"
                                                aktifQuizKategori = "yanlislar"
                                                aktifQuizSorular = liste
                                            }
                                        }
                                    }
                                )
                                1 -> JsonManagerScreen(
                                    paketler = paketler,
                                    onPickJson = { kat ->
                                        bekleyenKategori = kat
                                        jsonPicker.launch(arrayOf("application/json", "*/*"))
                                    },
                                    onDeletePaket = { id ->
                                        scope.launch {
                                            dao.deleteSorularByPaket(id)
                                            dao.deletePaket(id)
                                            Toast.makeText(context, "Paket silindi.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                                2 -> StatsScreen(gecmis = gecmis, yanlisSayisi = yanlisSorular.size)
                                3 -> {
                                    val prefs = context.getSharedPreferences(AlarmHelper.PREFS_NAME, Context.MODE_PRIVATE)
                                    AlarmSettingsScreen(
                                        initialEnabled = prefs.getBoolean("alarm_enabled", false),
                                        initialHour = prefs.getInt("alarm_hour", 9),
                                        initialMinute = prefs.getInt("alarm_minute", 0),
                                        initialCount = prefs.getInt("alarm_q_count", 5),
                                        currentVersion = currentVersion,
                                        onSave = { en, h, m, c ->
                                            AlarmHelper.saveAndScheduleAlarm(context, en, h, m, c)
                                            Toast.makeText(context, "Bildirim ayarları kaydedildi!", Toast.LENGTH_SHORT).show()
                                        },
                                        onCheckUpdate = {
                                            val url = "https://github.com/ozzasci/auzef-basucu/releases/latest"
                                            try {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            } catch (e: Exception) {
                                                Toast.makeText(context, "Bağlantı açılamadı: ${e.message}", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}