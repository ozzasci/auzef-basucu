package com.auzef.basucu.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "paketler")
data class PaketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ders: String,
    val kategori: String, // "vize", "final", "deneme"
    val donem: String,
    val soruSayisi: Int,
    val yuklenmeTarihi: Long = System.currentTimeMillis()
)

@Entity(tableName = "sorular")
data class SoruEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val paketId: Long,
    val ders: String,
    val kategori: String, // "vize", "final", "deneme"
    val donem: String,
    val soruMetni: String,
    val secenekA: String,
    val secenekB: String,
    val secenekC: String,
    val secenekD: String,
    val secenekE: String,
    val dogruCevap: String, // "A", "B", "C", "D", "E"
    val aciklama: String = "",
    val dogruSayisi: Int = 0,
    val yanlisSayisi: Int = 0,
    val sonSonucYanlisMi: Boolean = false
)

@Entity(tableName = "test_gecmisi")
data class TestGecmisiEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kategori: String,
    val ders: String,
    val toplamSoru: Int,
    val dogruSayisi: Int,
    val yanlisSayisi: Int,
    val tarih: Long = System.currentTimeMillis()
)
