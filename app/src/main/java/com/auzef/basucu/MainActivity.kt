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
import androidx.compose.foundation.isSystemInDarkTheme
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
    private var notifTrigger = mutableStateOf(0)
    private var notifCountState = mutableStateOf(5)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(AlarmHelper.EXTRA_FROM_NOTIFICATION, false)) {
            notifCountState.value = intent.getIntExtra(AlarmHelper.EXTRA_QUESTION_COUNT, 5)
            notifTrigger.value++
        }
    }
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

        val prefs = getSharedPreferences(AlarmHelper.PREFS_NAME, Context.MODE_PRIVATE)

        setContent {
            var themeMode by remember { mutableStateOf(prefs.getString("theme_mode", "system") ?: "system") }
            val isDark = when (themeMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            MaterialTheme(
                colorScheme = if (isDark) darkColorScheme() else lightColorScheme()
            ) {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()

                var aktifSekme by remember { mutableStateOf(0) }
                var bekleyenKategori by remember { mutableStateOf("vize") }
                var seciliSoruLimiti by remember { mutableStateOf(20) }

                var examName by remember { mutableStateOf(prefs.getString("exam_name", "AUZEF Final") ?: "AUZEF Final") }
                var examDay by remember { mutableStateOf(prefs.getInt("exam_day", 10)) }
                var examMonth by remember { mutableStateOf(prefs.getInt("exam_month", 1)) }
                var examYear by remember { mutableStateOf(prefs.getInt("exam_year", 2027)) }
                var examSet by remember { mutableStateOf(prefs.getBoolean("exam_set", false)) }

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

                LaunchedEffect(notifTrigger.value) {
                    if (notifTrigger.value > 0) {
                        val liste = dao.getRandomSorular(notifCountState.value)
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

                Surface(color = MaterialTheme.colorScheme.background) {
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
                                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                        label = { Text("Ayarlar") }
                                    )
                                }
                            }
                        ) { padding ->
                            Box(modifier = Modifier.padding(padding)) {
                                when (aktifSekme) {
                                    0 -> HomeScreen(
                                        toplamSoru = toplamSoru,
                                        seciliSoruLimiti = seciliSoruLimiti,
                                        onSoruLimitiDegistir = { seciliSoruLimiti = it },
                                        sinavAdi = examName,
                                        sinavKalanGun = if (examSet) hesaplaKalanGun(examDay, examMonth, examYear) else null,
                                        vizeSayisi = vizeSayisi,
                                        finalSayisi = finalSayisi,
                                        denemeSayisi = denemeSayisi,
                                        yanlisSayisi = yanlisSorular.size,
                                        paketler = paketler,
                                        onStartKategori = { kat ->
                                            scope.launch {
                                                val liste = dao.getSorularByKategori(kat).let { if (seciliSoruLimiti > 0) it.shuffled().take(seciliSoruLimiti) else it }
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
                                                val liste = dao.getSorularByPaket(paket.id).let { if (seciliSoruLimiti > 0) it.shuffled().take(seciliSoruLimiti) else it }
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
                                                val liste = dao.getYanlisSorular().let { if (seciliSoruLimiti > 0) it.shuffled().take(seciliSoruLimiti) else it }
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
                                    3 -> SettingsScreen(
                                        themeMode = themeMode,
                                        onThemeChange = { newMode ->
                                            themeMode = newMode
                                            prefs.edit().putString("theme_mode", newMode).apply()
                                        },
                                        initialExamName = examName,
                                        initialExamDay = examDay,
                                        initialExamMonth = examMonth,
                                        initialExamYear = examYear,
                                        onSaveExamDate = { name, d, m, y ->
                                            examName = name
                                            examDay = d
                                            examMonth = m
                                            examYear = y
                                            examSet = true
                                            prefs.edit()
                                                .putString("exam_name", name)
                                                .putInt("exam_day", d)
                                                .putInt("exam_month", m)
                                                .putInt("exam_year", y)
                                                .putBoolean("exam_set", true)
                                                .apply()
                                            Toast.makeText(context, "Sınav sayacı kaydedildi!", Toast.LENGTH_SHORT).show()
                                        },
                                        initialEnabled = prefs.getBoolean("alarm_enabled", false),
                                        initialHour = prefs.getInt("alarm_hour", 9),
                                        initialMinute = prefs.getInt("alarm_minute", 0),
                                        initialCount = prefs.getInt("alarm_q_count", 5),
                                        currentVersion = currentVersion,
                                        onSaveAlarm = { en, h, m, c ->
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