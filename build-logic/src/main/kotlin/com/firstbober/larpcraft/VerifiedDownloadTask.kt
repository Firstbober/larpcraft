package com.firstbober.larpcraft

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.net.URI
import java.security.MessageDigest

/** Downloads a file once and verifies its SHA-256; re-downloads only when the cached copy is missing or corrupt. */
abstract class VerifiedDownloadTask : DefaultTask() {
    @get:Input
    abstract val url: Property<String>

    @get:Input
    abstract val sha256: Property<String>

    @get:OutputFile
    abstract val output: RegularFileProperty

    @TaskAction
    fun download() {
        val target = output.get().asFile
        val expected = sha256.get().lowercase()
        if (target.isFile && target.sha256() == expected) return

        target.parentFile.mkdirs()
        val part = File(target.parentFile, target.name + ".part")
        logger.lifecycle("Downloading ${url.get()}")
        try {
            val connection = URI(url.get()).toURL().openConnection()
            connection.connectTimeout = 30_000
            connection.readTimeout = 60_000
            connection.getInputStream().use { input -> part.outputStream().use { input.copyTo(it) } }
            val actual = part.sha256()
            if (actual != expected) {
                throw GradleException("Checksum mismatch for ${url.get()}: expected $expected, got $actual")
            }
            if (!part.renameTo(target)) throw GradleException("Could not move ${part.path} to ${target.path}")
        } finally {
            part.delete()
        }
    }

    private fun File.sha256(): String =
        MessageDigest.getInstance("SHA-256").digest(readBytes()).joinToString("") { "%02x".format(it) }
}
