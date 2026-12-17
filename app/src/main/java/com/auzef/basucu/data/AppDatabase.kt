package com.auzef.basucu.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AuzefDao {
    // Paket işlemleri
    @Insert
    suspend fun insertPaket(paket: PaketEntity): Long

    @Query("SELECT * FROM paketler ORDER BY yuklenmeTarihi DESC")
    fun getAllPaketler(): Flow<List<PaketEntity>>

    @Query("DELETE FROM sorular WHERE paketId = :paketId")
    suspend fun deleteSorularByPaket(paketId: Long)

    @Query("DELETE FROM paketler WHERE id = :paketId")
    suspend fun deletePaket(paketId: Long)

    // Soru işlemleri
    @Insert
    suspend fun insertSorular(sorular: List<SoruEntity>)

    @Query("SELECT * FROM sorular WHERE kategori = :kategori ORDER BY id ASC")
    suspend fun getSorularByKategori(kategori: String): List<SoruEntity>

    @Query("SELECT * FROM sorular WHERE paketId = :paketId ORDER BY id ASC")
    suspend fun getSorularByPaket(paketId: Long): List<SoruEntity>

    @Query("SELECT * FROM sorular ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomSorular(limit: Int): List<SoruEntity>

    @Query("SELECT * FROM sorular WHERE sonSonucYanlisMi = 1 ORDER BY id ASC")
    suspend fun getYanlisSorular(): List<SoruEntity>

    @Query("SELECT * FROM sorular WHERE sonSonucYanlisMi = 1")
    fun observeYanlisSorular(): Flow<List<SoruEntity>>

    @Query("SELECT COUNT(*) FROM sorular")
    fun observeToplamSoruSayisi(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sorular WHERE kategori = :kategori")
    fun observeKategoriSoruSayisi(kategori: String): Flow<Int>

    @Query("UPDATE sorular SET dogruSayisi = dogruSayisi + 1, sonSonucYanlisMi = 0 WHERE id = :soruId")
    suspend fun isaretleDogru(soruId: Long)

    @Query("UPDATE sorular SET yanlisSayisi = yanlisSayisi + 1, sonSonucYanlisMi = 1 WHERE id = :soruId")
    suspend fun isaretleYanlis(soruId: Long)

    // statistik / Test geçmişi
    @Insert
    suspend fun insertTestGecmisi(gecmis: TestGecmisiEntity)

    @Query("SELECT * FROM test_gecmisi ORDER BY tarih DESC")
    fun observeTestGecmisi(): Flow<List<TestGecmisiEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSoru(soru: SoruEntity): Long

    @Query("SELECT * FROM sorular WHERE donem = 'Manuel' ORDER BY id DESC")
    fun observeManuelSorular(): kotlinx.coroutines.flow.Flow<List<SoruEntity>>

    @Update
    suspend fun updateSoru(soru: SoruEntity)

    @Query("DELETE FROM sorular WHERE id = :id")
    suspend fun deleteSoruById(id: Long)

    @Query("DELETE FROM test_gecmisi")
    suspend fun clearTestGecmisi()

    @Query("UPDATE sorular SET yanlisSayisi = 0, sonYanlisMi = 0")
    suspend fun clearYanlislar()

    @Query("SELECT * FROM test_gecmisi ORDER BY tarih DESC")
    suspend fun getAllTestGecmisiList(): List<TestGecmisiEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllTestGecmisi(list: List<TestGecmisiEntity>)

}

@Database(
    entities = [PaketEntity::class, SoruEntity::class, TestGecmisiEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AuzefDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "auzef_basucu.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
