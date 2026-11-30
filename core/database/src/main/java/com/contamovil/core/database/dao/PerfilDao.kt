package com.contamovil.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.contamovil.core.database.entity.PerfilEntidadEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PerfilDao {
    @Query("SELECT * FROM perfil_entidad WHERE id = 1")
    fun observar(): Flow<PerfilEntidadEntity?>

    @Query("SELECT * FROM perfil_entidad WHERE id = 1")
    suspend fun obtener(): PerfilEntidadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(perfil: PerfilEntidadEntity)

    @Query("SELECT COUNT(*) FROM comprobantes")
    suspend fun contarComprobantes(): Int

    @Query("SELECT COUNT(*) FROM asientos")
    suspend fun contarAsientos(): Int
}
