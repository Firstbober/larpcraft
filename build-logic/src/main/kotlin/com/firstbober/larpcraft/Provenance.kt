package com.firstbober.larpcraft

import groovy.json.JsonSlurper
import java.io.File

/**
 * Reads and validates a module's `assets.provenance.json`.
 *
 * Every binary asset under `src/main/resources/assets/` must be declared so the artist always has a
 * complete list of Mojang-derived placeholders. Only Mojang-derived assets may be placeholders.
 */
object Provenance {
    const val FILE_NAME = "assets.provenance.json"

    enum class Origin(val id: String) { MOJANG("mojang"), ORIGINAL("original") }
    enum class Status(val id: String) { PLACEHOLDER("placeholder"), FINAL("final") }

    data class Entry(val path: String, val origin: Origin, val status: Status, val source: String?) {
        /** Where the repainted or original file must live: src/main/resources/<path>. */
        fun file(moduleDir: File): File = moduleDir.resolve("src/main/resources").resolve(path)
    }

    fun read(manifest: File): List<Entry> {
        if (!manifest.isFile) {
            throw IllegalArgumentException("Missing $FILE_NAME in ${manifest.parentFile}")
        }
        val root = JsonSlurper().parse(manifest) as? Map<*, *> ?: throw IllegalArgumentException("$manifest is not a JSON object")
        if (root["schema"] != 1) throw IllegalArgumentException("$manifest: unsupported schema ${root["schema"]} (expected 1)")
        val assets = root["assets"] as? List<*> ?: throw IllegalArgumentException("$manifest: \"assets\" must be an array")
        return assets.mapIndexed { index, raw ->
            val map = raw as? Map<*, *> ?: throw IllegalArgumentException("$manifest: assets[$index] is not an object")
            Entry(
                path = map["path"] as? String ?: throw IllegalArgumentException("$manifest: assets[$index] missing \"path\""),
                origin = Origin.entries.firstOrNull { it.id == map["origin"] }
                    ?: throw IllegalArgumentException("$manifest: assets[$index] origin must be mojang|original"),
                status = Status.entries.firstOrNull { it.id == map["status"] }
                    ?: throw IllegalArgumentException("$manifest: assets[$index] status must be placeholder|final"),
                source = map["source"] as? String,
            )
        }
    }

    /**
     * @param binaryAssets files under src/main/resources/assets that are not authored text (json, lang, mcmeta, txt)
     * @return human-readable problems, empty when the manifest is consistent
     */
    fun validate(manifest: File, binaryAssets: Set<File>): List<String> {
        val problems = mutableListOf<String>()
        val entries = try {
            read(manifest)
        } catch (e: IllegalArgumentException) {
            return listOf(e.message!!)
        }
        val resourcesDir = manifest.parentFile.resolve("src/main/resources")
        val byPath = entries.groupBy { it.path }
        byPath.filterValues { it.size > 1 }.keys.forEach { problems += "$it is declared more than once" }

        binaryAssets.forEach { file ->
            val rel = file.relativeTo(resourcesDir).invariantSeparatorsPath
            if (rel !in byPath) problems += "$rel is not declared in $FILE_NAME"
        }

        entries.forEach { entry ->
            val file = entry.file(manifest.parentFile)
            if (!file.isFile) {
                problems += "${entry.path} is declared but does not exist"
                return@forEach
            }
            if (entry.origin == Origin.MOJANG && entry.source.isNullOrBlank()) {
                problems += "${entry.path}: Mojang-derived assets need a \"source\" (version:path in the reference jar)"
            }
            if (entry.status == Status.PLACEHOLDER && entry.origin != Origin.MOJANG) {
                problems += "${entry.path}: only Mojang-derived assets may be placeholders"
            }
        }
        return problems.sorted()
    }
}
