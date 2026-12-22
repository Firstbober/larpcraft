package com.firstbober.larpcraft

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.DataInputStream
import java.io.File

/** Fails when a module's binary assets and its assets.provenance.json disagree. Wired into `check`. */
abstract class CheckAssetProvenanceTask : DefaultTask() {
    @get:Input
    abstract val modId: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val manifest: RegularFileProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val binaryAssets: ConfigurableFileCollection

    @TaskAction
    fun check() {
        val problems = Provenance.validate(manifest.get().asFile, binaryAssets.files)
        if (problems.isNotEmpty()) {
            throw GradleException(
                "Asset provenance problems in ${modId.get()} (see docs/plan.md §8.3):\n" +
                    problems.joinToString("\n") { "  - $it" },
            )
        }
    }
}

/** Lists every placeholder asset across modules: the repaint worklist handed to the artist. */
abstract class AssetWorklistTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val manifests: ConfigurableFileCollection

    @get:Optional
    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun run() {
        val out = StringBuilder("# Asset worklist\n\n")
            .append("Placeholder assets shipped from Mojang's build of the reference version, awaiting repaint.\n")
            .append("Repaint the file in place, then set its `status` to `final` in `assets.provenance.json`.\n\n")
        var total = 0
        manifests.files.sortedBy { it.path }.forEach { manifest ->
            val moduleDir = manifest.parentFile
            val placeholders = Provenance.read(manifest).filter { it.status == Provenance.Status.PLACEHOLDER }
            out.append("## ${moduleDir.name}: ${placeholders.size}\n\n")
            placeholders.forEach { entry ->
                val size = pngSize(entry.file(moduleDir))?.let { "${it.first}x${it.second}" } ?: "not a PNG"
                out.append("- `").append(entry.path).append("` (").append(size).append(") from `")
                    .append(entry.source ?: "?").append("`\n")
            }
            out.append('\n')
            total += placeholders.size
        }
        val text = out.toString()
        if (report.isPresent) {
            val file = report.get().asFile
            file.parentFile.mkdirs()
            file.writeText(text)
            logger.lifecycle("Asset worklist: $total placeholder asset(s). Written to ${file.path}")
        } else {
            logger.lifecycle(text.trimEnd())
        }
    }

    private fun pngSize(file: File): Pair<Int, Int>? {
        if (!file.isFile) return null
        DataInputStream(file.inputStream().buffered()).use { input ->
            val signature = ByteArray(8)
            input.readFully(signature)
            if (signature.contentEquals(byteArrayOf(-119, 80, 78, 71, 13, 10, 26, 10))) {
                input.readInt() // IHDR length
                val type = ByteArray(4)
                input.readFully(type)
                if (String(type, Charsets.US_ASCII) == "IHDR") return input.readInt() to input.readInt()
            }
        }
        return null
    }
}
