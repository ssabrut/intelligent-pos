package com.intelligentpos.app.feature.brand.data

import androidx.room.withTransaction
import com.intelligentpos.app.core.database.PosDatabase
import com.intelligentpos.app.core.validation.ValidationError
import com.intelligentpos.app.core.validation.ValidationResult
import com.intelligentpos.app.core.validation.archivedName
import com.intelligentpos.app.feature.brand.domain.Brand
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class BrandRepository @Inject constructor(private val db: PosDatabase) {
    private val dao = db.brandDao()

    fun observeActive(): Flow<List<Brand>> =
        dao.observeActive().map { list -> list.map { Brand(it.id, it.name) } }

    suspend fun save(brand: Brand): ValidationResult = db.withTransaction {
        val name = brand.name.trim()
        val errors = buildList {
            if (name.isEmpty()) add(ValidationError.NAME_BLANK)
            if (brand.id.isNotEmpty() && dao.findById(brand.id)?.archived != false) {
                add(ValidationError.ITEM_UNAVAILABLE)
            }
            val sameName = dao.findByName(name)
            if (sameName != null && sameName.id != brand.id) add(ValidationError.NAME_TAKEN)
        }
        if (errors.isNotEmpty()) return@withTransaction ValidationResult.Invalid(errors)

        val id = brand.id.ifEmpty { UUID.randomUUID().toString() }
        val entity = BrandEntity(id, name)
        if (brand.id.isEmpty()) dao.insert(entity) else dao.update(entity)
        ValidationResult.Valid(id)
    }

    suspend fun archive(id: String) = db.withTransaction {
        val brand = dao.findById(id)
        if (brand != null && !brand.archived) {
            dao.update(brand.copy(name = archivedName(brand.name, id), archived = true))
        }
    }
}
