@Dao
interface AmiiboDao {

    // =============================
    // LISTA
    // =============================

    @Query("SELECT * FROM amiibos ORDER BY name ASC")
    fun getAllAmiibos(): Flow<List<AmiiboEntity>>

    @Query("SELECT * FROM amiibos ORDER BY name ASC LIMIT :limit OFFSET :offset")
    suspend fun getAmiibosPage(
        limit: Int,
        offset: Int
    ): List<AmiiboEntity>

    @Query("SELECT COUNT(*) FROM amiibos")
    suspend fun getTotalCount(): Int

    @Query("SELECT COUNT(*) FROM amiibos")
    fun getCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(amiibos: List<AmiiboEntity>)

    @Query("DELETE FROM amiibos")
    suspend fun clear()

    @Transaction
    suspend fun replaceAll(amiibos: List<AmiiboEntity>) {
        clear()
        insertAll(amiibos)
    }

    // =============================
    // DETAIL
    // =============================

    @Query("SELECT * FROM amiibo_detail WHERE name = :name LIMIT 1")
    suspend fun getDetailByName(name: String): AmiiboDetailEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDetail(detail: AmiiboDetailEntity)
}
