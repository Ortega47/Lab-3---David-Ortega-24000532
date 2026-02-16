package com.curso.android.module3.amiibo.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.curso.android.module3.amiibo.data.local.entity.AmiiboEntity
import kotlinx.coroutines.flow.Flow

/**
 * ============================================================================
 * AMIIBO DAO - Data Access Object
 * ============================================================================
 *
 * El DAO define todas las operaciones de base de datos.
 * Room genera la implementación automáticamente en tiempo de compilación.
 *
 * RESPONSABILIDADES:
 * - Consultar datos (SELECT)
 * - Insertar datos (INSERT)
 * - Actualizar datos (UPDATE)
 * - Eliminar datos (DELETE)
 *
 * IMPORTANTE:
 * La UI NUNCA debe acceder directamente al DAO.
 * Siempre debe hacerlo a través del Repository.
 * ============================================================================
 */
@Dao
interface AmiiboDao {

    /**
     * Obtiene todos los Amiibos ordenados por nombre.
     *
     * Retorna Flow para soportar programación reactiva.
     * Cada vez que la tabla cambie, la UI se actualiza automáticamente.
     *
     * Offline-First:
     * La UI siempre observa esta tabla.
     */
    @Query("SELECT * FROM amiibos ORDER BY name ASC")
    fun getAllAmiibos(): Flow<List<AmiiboEntity>>

    /**
     * Inserta una lista de Amiibos.
     *
     * OnConflictStrategy.REPLACE:
     * - Si el ID ya existe, lo reemplaza.
     * - Ideal para sincronización desde la API.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(amiibos: List<AmiiboEntity>)

    /**
     * Borra todos los registros.
     *
     * Se usa antes de insertar datos nuevos
     * cuando hacemos refresh completo.
     */
    @Query("DELETE FROM amiibos")
    suspend fun clear()
}
