package com.hackathon.parentalcontrols.data.evidence

import android.content.Context
import com.hackathon.parentalcontrols.domain.evidence.Catalog
import com.hackathon.parentalcontrols.domain.evidence.CuratedEvidenceProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Loads bundled catalogs. Real and demo evidence live in separate files; demo entries carry isDemo=true. */
class AssetCuratedEvidenceProvider(private val context: Context) : CuratedEvidenceProvider {
    private val files = listOf("catalog/real_catalog.json", "catalog/demo_catalog.json")
    private var cached: Catalog? = null

    override suspend fun catalog(): Catalog = cached ?: withContext(Dispatchers.IO) {
        val parts = files.map { f -> CatalogParser.parse(context.assets.open(f).bufferedReader().use { it.readText() }) }
        Catalog(parts.joinToString("+") { it.revision }, parts.flatMap { it.apps })
    }.also { cached = it }
}

object CatalogParser {
    private val json = Json { ignoreUnknownKeys = false }
    fun parse(text: String): Catalog = json.decodeFromString(Catalog.serializer(), text)
}
