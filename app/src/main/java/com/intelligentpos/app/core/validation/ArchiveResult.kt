package com.intelligentpos.app.core.validation

sealed interface ArchiveResult {
    data object Archived : ArchiveResult
    data class InUse(val usedBy: List<String>) : ArchiveResult
}

/** Renaming on archive frees the original name while keeping the record for history. */
fun archivedName(name: String, id: String): String = "$name (arsip ${id.take(8)})"
