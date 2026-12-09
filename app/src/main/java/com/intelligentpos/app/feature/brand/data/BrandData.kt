package com.intelligentpos.app.feature.brand.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "brand", indices = [Index("name", unique = true)])
data class BrandEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val archived: Boolean = false,
)

@Dao
interface BrandDao {
    @Query("SELECT * FROM brand WHERE archived = 0 ORDER BY name")
    fun observeActive(): Flow<List<BrandEntity>>

    @Query("SELECT * FROM brand WHERE id = :id")
    suspend fun findById(id: String): BrandEntity?

    @Query("SELECT * FROM brand WHERE name = :name")
    suspend fun findByName(name: String): BrandEntity?

    @Insert
    suspend fun insert(brand: BrandEntity)

    @Update
    suspend fun update(brand: BrandEntity)
}
