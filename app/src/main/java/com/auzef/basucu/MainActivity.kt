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
import androidx.compose.ui.text.font.FontWeight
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

    @OptIn(ExperimentalMaterial3Api::class)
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
            var fontScale by remember { mutableStateOf(prefs.getString("font_scale", "normal") ?: "normal") }
            var soundEnabled by remember { mutableStateOf(prefs.getBoolean("sound_enabled", true)) }
            var hapticEnabled by remember { mutableStateOf(prefs.getBoolean("haptic_enabled", true)) }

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
                var sinavModuAktif by remember { mutableStateOf(false) }

                var examName by remember { mutableStateOf(prefs.getString("exam_name", "AUZEF Final") ?: "AUZEF Final") }
                var examDay by remember { mutableStateOf(prefs.getInt("exam_day", 10)) }
                var examMonth by remember { mutableStateOf(prefs.getInt("exam_month", 1)) }
                var examYear by remember { mutableStateOf(prefs.getInt("exam_year", 2027)) }
                var examSet by remember { mutableStateOf(prefs.getBoolean("exam_set", false)) }

                var starredIds by remember { mutableStateOf(StudyStateHelper.getStarredIds(context)) }
                var savedSession by remember { mutableStateOf(StudyStateHelper.loadSession(context)) }
                var dailyGoal by remember { mutableStateOf(DailyGoalHelper.getState(context)) }

                var aktifQuizBaslik by remember { mutableStateOf<String?>(null) }
                var aktifQuizSorular by remember { mutableStateOf<List<SoruEntity>>(emptyList()) }
                var aktifQuizKategori by remember { mutableStateOf("deneme") }
                var aktifQuizStartIndex by remember { mutableStateOf(0) }
                var aktifQuizStartDogru by remember { mutableStateOf(0) }
                var aktifQuizStartYanlis by remember { mutableStateOf(0) }
                var showResultScreen by remember { mutableStateOf(false) }
                var resultBaslik by remember { mutableStateOf("") }
                var resultToplam by remember { mutableStateOf(0) }
                var resultDogru by remember { mutableStateOf(0) }
                var resultYanlis by remember { mutableStateOf(0) }
                var resultYanlisList by remember { mutableStateOf<List<Pair<SoruEntity, String>>>(emptyList()) }

                val toplamSoru by dao.observeToplamSoruSayisi().collectAsState(initial = 0)
                val vizeSayisi by dao.observeKategoriSoruSayisi("vize").collectAsState(initial = 0)
                val finalSayisi by dao.observeKategoriSoruSayisi("final").collectAsState(initial = 0)
                val denemeSayisi by dao.observeKategoriSoruSayisi("deneme").collectAsState(initial = 0)
                val yanlisSorular by dao.observeYanlisSorular().collectAsState(initial = emptyList())
                val paketler by dao.getAllPaketler().collectAsState(initial = emptyList())
                val gecmis by dao.observeTestGecmisi().collectAsState(initial = emptyList())
                val manuelSorular by dao.observeManuelSorular().collectAsState(initial = emptyList())

                val notifPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) {}

                fun startQuiz(baslik: String, kategori: String, liste: List<SoruEntity>, startIndex: Int = 0, startD: Int = 0, startY: Int = 0) {
                    aktifQuizBaslik = baslik
                    aktifQuizKategori = kategori
                    aktifQuizSorular = liste
                    aktifQuizStartIndex = startIndex
                    aktifQuizStartDogru = startD
                    aktifQuizStartYanlis = startY
                }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    if (fromNotif) {
                        val liste = dao.getRandomSorular(notifQCount)
                        if (liste.isNotEmpty()) {
                            startQuiz("Günlük Mini Test", "bildirim", liste)
                        }
                    }
                }

                LaunchedEffect(notifTrigger.value) {
                    if (notifTrigger.value > 0) {
                        val liste = dao.getRandomSorular(notifCountState.value)
                        if (liste.isNotEmpty()) {
                            startQuiz("Günlük Mini Test", "bildirim", liste)
                        }
                    }
                }

                                val exportBackupLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    uri?.let {
                        scope.launch {
                            try {
                                val json = BackupHelper.createBackupJson(context, dao)
                                context.contentResolver.openOutputStream(it)?.bufferedWriter()?.use { w -> w.write(json) }
                                Toast.makeText(context, "Yedek başarıyla dışa aktarıldı!", Toast.LENGTH_LONG).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, "Yedekleme hatası: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }

                val importBackupLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri ->
                    uri?.let {
                        scope.launch {
                            try {
                                val json = context.contentResolver.openInputStream(it)?.bufferedReader()?.use { r -> r.readText() } ?: ""
                                val res = BackupHelper.restoreFromBackupJson(context, dao, json)
                                res.onSuccess { restored ->
                                    themeMode = restored.themeMode
                                    fontScale = restored.fontScale
                                    soundEnabled = restored.soundEnabled
                                    hapticEnabled = restored.hapticEnabled
                                    examName = restored.examName
                                    examDay = restored.examDay
                                    examMonth = restored.examMonth
                                    examYear = restored.examYear
                                    examSet = restored.examSet
                                    starredIds = restored.starredIds.toSet()
                                    Toast.makeText(context, "Yedek başarıyla geri yüklendi!", Toast.LENGTH_LONG).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, "Geri yükleme hatası: ${err.message}", Toast.LENGTH_LONG).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Dosya okunamadı: ${e.message}", Toast.LENGTH_LONG).show()
                            }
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
                    if (showResultScreen) {
                        QuizResultScreen(
                            baslik = resultBaslik,
                            toplamSoru = resultToplam,
                            dogru = resultDogru,
                            yanlis = resultYanlis,
                            yanlisListesi = resultYanlisList,
                            onRetryWrongs = {
                                val retryList = resultYanlisList.map { it.first }
                                showResultScreen = false
                                if (retryList.isNotEmpty()) {
                                    startQuiz("Yanlış Tekrarı", "yanlislar", retryList)
                                }
                            },
                            onGoStats = {
                                showResultScreen = false
                                aktifSekme = 2
                            },
                            onGoHome = {
                                showResultScreen = false
                                aktifSekme = 0
                            }
                        )
                    } else if (aktifQuizSorular.isNotEmpty() && aktifQuizBaslik != null) {
                        QuizScreen(
                            baslik = aktifQuizBaslik!!,
                            sorular = aktifQuizSorular,
                            initialIndex = aktifQuizStartIndex,
                            initialDogru = aktifQuizStartDogru,
                            initialYanlis = aktifQuizStartYanlis,
                            fontScale = fontScale,
                            timeLimitSeconds = if (sinavModuAktif) aktifQuizSorular.size * 90 else 0,
                            starredIds = starredIds,
                            onToggleStar = { id ->
                                starredIds = StudyStateHelper.toggleStar(context, id)
                            },
                            onProgressSave = { idx, d, y ->
                                val session = SavedQuizSession(
                                    baslik = aktifQuizBaslik ?: "Test",
                                    kategori = aktifQuizKategori,
                                    index = idx,
                                    dogruSayisi = d,
                                    yanlisSayisi = y,
                                    soruIds = aktifQuizSorular.map { it.id }
                                )
                                StudyStateHelper.saveSession(context, session)
                                savedSession = session
                            },
                            onAnswer = { soru, dogruMu ->
                                dailyGoal = DailyGoalHelper.recordQuestionAnswered(context)
                                scope.launch {
                                    if (dogruMu) {
                                        SoundHelper.playCorrect(context, soundEnabled, hapticEnabled)
                                        dao.isaretleDogru(soru.id)
                                    } else {
                                        SoundHelper.playWrong(context, soundEnabled, hapticEnabled)
                                        dao.isaretleYanlis(soru.id)
                                    }
                                }
                            },
                                                        onFinish = { dogru, yanlis, yanlisListesi ->
                                scope.launch {
                                    StudyStateHelper.clearSession(context)
                                    savedSession = null
                                    SoundHelper.playFinish(context, soundEnabled, hapticEnabled)
                                    dao.insertTestGecmisi(
                                        TestGecmisiEntity(
                                            kategori = aktifQuizKategori,
                                            ders = aktifQuizBaslik ?: "Karışık",
                                            toplamSoru = dogru + yanlis,
                                            dogruSayisi = dogru,
                                            yanlisSayisi = yanlis
                                        )
                                    )
                                    resultBaslik = aktifQuizBaslik ?: "Test"
                                    resultToplam = aktifQuizSorular.size
                                    resultDogru = dogru
                                    resultYanlis = yanlis
                                    resultYanlisList = yanlisListesi
                                    aktifQuizSorular = emptyList()
                                    aktifQuizBaslik = null
                                    showResultScreen = true
                                }
                            },
                            onExit = {
                                aktifQuizSorular = emptyList()
                                aktifQuizBaslik = null
                            }
                        )
                    } else {
                                                Scaffold(
                            topBar = {
                                TopAppBar(
                                    title = { Text("AUZEF Tarih Asistanı", fontWeight = FontWeight.Bold) },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            },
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
                                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                                        label = { Text("JSON") }
                                    )
                                    NavigationBarItem(
                                        selected = aktifSekme == 2,
                                        onClick = { aktifSekme = 2 },
                                        icon = { Icon(Icons.Default.List, contentDescription = null) },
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
                                        sinavModuAktif = sinavModuAktif,
                                        onSinavModuDegistir = { sinavModuAktif = it },
                                        sinavAdi = examName,
                                        sinavKalanGun = if (examSet) hesaplaKalanGun(examDay, examMonth, examYear) else null,
                                        vizeSayisi = vizeSayisi,
                                        finalSayisi = finalSayisi,
                                        denemeSayisi = denemeSayisi,
                                        yanlisSayisi = yanlisSorular.size,
                                        yildizSayisi = starredIds.size,
                                        savedSession = savedSession,
                                        onResumeSession = {
                                            val s = savedSession ?: return@HomeScreen
                                            scope.launch {
                                                val allMap = (dao.getSorularByKategori("vize") + dao.getSorularByKategori("final") + dao.getSorularByKategori("deneme")).associateBy { it.id }
                                                val restored = s.soruIds.mapNotNull { allMap[it] }
                                                if (restored.isNotEmpty()) {
                                                    startQuiz(s.baslik, s.kategori, restored, s.index, s.dogruSayisi, s.yanlisSayisi)
                                                } else {
                                                    StudyStateHelper.clearSession(context)
                                                    savedSession = null
                                                    Toast.makeText(context, "Kayıtlı sorular artık mevcut değil.", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        onDiscardSession = {
                                            StudyStateHelper.clearSession(context)
                                            savedSession = null
                                        },
                                        paketler = paketler,
                                        onStartKategori = { kat ->
                                            scope.launch {
                                                val liste = dao.getSorularByKategori(kat).let { if (seciliSoruLimiti > 0) it.shuffled().take(seciliSoruLimiti) else it }
                                                if (liste.isEmpty()) Toast.makeText(context, "Bu kategoride henüz soru yok.", Toast.LENGTH_SHORT).show()
                                                else startQuiz("${kat.uppercase()} Testi", kat, liste)
                                            }
                                        },
                                        onStartPaket = { paket ->
                                            scope.launch {
                                                val liste = dao.getSorularByPaket(paket.id).let { if (seciliSoruLimiti > 0) it.shuffled().take(seciliSoruLimiti) else it }
                                                if (liste.isEmpty()) Toast.makeText(context, "Bu pakette soru bulunamadı.", Toast.LENGTH_SHORT).show()
                                                else startQuiz(paket.ders, paket.kategori, liste)
                                            }
                                        },
                                        onStartYanlislar = {
                                            scope.launch {
                                                val liste = dao.getYanlisSorular().let { if (seciliSoruLimiti > 0) it.shuffled().take(seciliSoruLimiti) else it }
                                                if (liste.isEmpty()) Toast.makeText(context, "Tekrar bekleyen yanlış soru yok.", Toast.LENGTH_SHORT).show()
                                                else startQuiz("Yanlışlarım", "yanlislar", liste)
                                            }
                                        },
                                        onStartYildizlar = {
                                            scope.launch {
                                                val ids = starredIds
                                                if (ids.isEmpty()) {
                                                    Toast.makeText(context, "Henüz yıldızlı soru eklemedin.", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    val all = dao.getSorularByKategori("vize") + dao.getSorularByKategori("final") + dao.getSorularByKategori("deneme")
                                                    val liste = all.filter { it.id in ids }.let { if (seciliSoruLimiti > 0) it.shuffled().take(seciliSoruLimiti) else it }
                                                    if (liste.isEmpty()) Toast.makeText(context, "Yıldızlı sorular bulunamadı.", Toast.LENGTH_SHORT).show()
                                                    else startQuiz("Yıldızlı Sorularım", "yildizlar", liste)
                                                }
                                            }
                                        },
                                        dailyGoal = dailyGoal,
                                        onChangeDailyTarget = { newTarget ->
                                            dailyGoal = DailyGoalHelper.setTarget(context, newTarget)
                                        },
                                        onSearchQuestions = { q ->
                                            scope.launch {
                                                val lower = q.lowercase()
                                                val all = dao.getSorularByKategori("vize") + dao.getSorularByKategori("final") + dao.getSorularByKategori("deneme")
                                                val liste = all.filter {
                                                    it.soruMetni.lowercase().contains(lower) || it.ders.lowercase().contains(lower)
                                                }.let { if (seciliSoruLimiti > 0) it.take(seciliSoruLimiti) else it }
                                                if (liste.isEmpty()) Toast.makeText(context, "\"$q\" için soru bulunamadı.", Toast.LENGTH_SHORT).show()
                                                else startQuiz("Arama: $q", "arama", liste)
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
                                        },
                                        manuelSorular = manuelSorular,
                                        onUpdateManualQuestion = { guncelSoru ->
                                            scope.launch {
                                                dao.updateSoru(guncelSoru)
                                                Toast.makeText(context, "Soru güncellendi!", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onDeleteManualQuestion = { soruId ->
                                            scope.launch {
                                                dao.deleteSoruById(soruId)
                                                Toast.makeText(context, "Soru silindi.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onAddManualQuestion = { kat, ders, donem, soru, a, b, c, d, e, dogru, aciklama ->
                                            scope.launch {
                                                val res = ManualQuestionHelper.addManualQuestion(
                                                    dao = dao,
                                                    kategori = kat,
                                                    ders = ders,
                                                    donem = donem,
                                                    soruMetni = soru,
                                                    secenekA = a,
                                                    secenekB = b,
                                                    secenekC = c,
                                                    secenekD = d,
                                                    secenekE = e,
                                                    dogruCevap = dogru,
                                                    aciklama = aciklama
                                                )
                                                res.onSuccess {
                                                    Toast.makeText(context, "Soru havuza eklendi!", Toast.LENGTH_SHORT).show()
                                                }.onFailure { err ->
                                                    Toast.makeText(context, "Eklenemedi: ${err.message}", Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        }
                                    )
                                    2 -> StatsScreen(
                                        gecmis = gecmis,
                                        yanlisSayisi = yanlisSorular.size,
                                        yildizSayisi = starredIds.size,
                                        onClearHistory = {
                                            scope.launch {
                                                dao.clearTestGecmisi()
                                                Toast.makeText(context, "Test geçmişi sıfırlandı.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onClearWrong = {
                                            scope.launch {
                                                dao.clearYanlislar()
                                                Toast.makeText(context, "Yanlışlarım havuzu temizlendi.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onClearStars = {
                                            StudyStateHelper.clearAllStars(context)
                                            starredIds = emptySet()
                                            Toast.makeText(context, "Yıldızlı sorular temizlendi.", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                    3 -> SettingsScreen(
                                        themeMode = themeMode,
                                        onThemeChange = { newMode ->
                                            themeMode = newMode
                                            prefs.edit().putString("theme_mode", newMode).apply()
                                        },
                                        fontScale = fontScale,
                            timeLimitSeconds = if (sinavModuAktif) aktifQuizSorular.size * 90 else 0,
                                        onFontScaleChange = { newScale ->
                                            fontScale = newScale
                                            prefs.edit().putString("font_scale", newScale).apply()
                                        },
                                        soundEnabled = soundEnabled,
                                        onSoundChange = { newVal ->
                                            soundEnabled = newVal
                                            prefs.edit().putBoolean("sound_enabled", newVal).apply()
                                        },
                                        hapticEnabled = hapticEnabled,
                                        onHapticChange = { newVal ->
                                            hapticEnabled = newVal
                                            prefs.edit().putBoolean("haptic_enabled", newVal).apply()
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
                                        initialSlots = AlarmHelper.getSlotConfigs(context),
                                        initialCount = prefs.getInt("alarm_q_count", 5),
                                        currentVersion = currentVersion,
                                        onSaveAlarms = { slots, c ->
                                            AlarmHelper.saveAndScheduleAll(context, slots, c)
                                            Toast.makeText(context, "Sabah / Öğle / Akşam bildirimleri kaydedildi!", Toast.LENGTH_SHORT).show()
                                        },
                                        onCheckUpdate = {
                                            val url = "https://github.com/ozzasci/auzef-basucu/releases/latest"
                                            try {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            } catch (e: Exception) {
                                                Toast.makeText(context, "Bağlantı açılamadı: ${e.message}", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onExportBackup = {
                                            exportBackupLauncher.launch("auzef_yedek.json")
                                        },
                                        onImportBackup = {
                                            importBackupLauncher.launch(arrayOf("application/json", "*/*"))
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