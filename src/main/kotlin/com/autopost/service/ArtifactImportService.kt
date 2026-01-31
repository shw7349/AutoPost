package com.autopost.service

import com.autopost.domain.Post
import com.autopost.domain.PostState
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Service
class ArtifactImportService(
    private val postService: PostService,
    private val objectMapper: ObjectMapper
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Value("\${autopost.artifacts.base-path:./artifacts}")
    private lateinit var artifactsBasePath: String

    fun importArtifacts(dateStr: String): ImportResult {
        val date = LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE)
        val artifactsDir = Paths.get(artifactsBasePath, dateStr)

        if (!Files.exists(artifactsDir)) {
            return ImportResult.failure("Artifacts directory not found: $artifactsDir")
        }

        // Check if already imported
        if (postService.existsByExecutionDate(date)) {
            val existing = postService.findByExecutionDate(date)
            return ImportResult.alreadyExists(existing!!)
        }

        return try {
            val post = buildPostFromArtifacts(date, artifactsDir)
            val savedPost = postService.save(post)
            ImportResult.success(savedPost)
        } catch (e: Exception) {
            logger.error("Failed to import artifacts for $dateStr", e)
            ImportResult.failure("Import failed: ${e.message}")
        }
    }

    private fun buildPostFromArtifacts(date: LocalDate, dir: Path): Post {
        // Read keyword selection
        val keywordJson = readJsonFile(dir, "01-selected-keyword.json")
        val mainKeyword = keywordJson?.get("main_keyword")?.asText() ?: "Unknown"
        val supportKeywords = keywordJson?.get("support_keywords")?.toString()
        val postType = keywordJson?.get("post_type")?.asText()

        // Read outline
        val outlineJson = readJsonFile(dir, "02-outline.json")
        val title = outlineJson?.get("selected_title")?.asText()

        // Read draft
        val draft = readTextFile(dir, "03-draft.md")

        // Read claim report
        val claimReport = readJsonFileAsString(dir, "04-claim-report.json")

        // Read plagiarism changes
        val plagiarismChanges = readJsonFileAsString(dir, "05-changes.json")

        // Read final edited content
        val content = readTextFile(dir, "06-edited.md")

        // Read SEO meta
        val seoMeta = readJsonFileAsString(dir, "07-seo.json")

        // Read image plan
        val imagePlan = readJsonFileAsString(dir, "08-image-plan.json")

        // Read media map (if exists)
        val mediaMap = readJsonFileAsString(dir, "09-media-map.json")

        // Read WP payload
        val wpPayloadJson = readJsonFile(dir, "09-wp-payload.json")
        val wpPayload = wpPayloadJson?.toString()
        val contentHtml = wpPayloadJson?.get("body")?.get("content")?.asText()

        // Determine state from pipeline summary
        val pipelineSummary = readJsonFile(dir, "pipeline-summary.json")
        val stateStr = pipelineSummary?.get("status")?.asText() ?: "SEO_DONE"
        val state = PostState.fromPipelineStatus(stateStr)

        return Post(
            executionDate = date,
            state = state,
            mainKeyword = mainKeyword,
            supportKeywords = supportKeywords,
            postType = postType,
            title = title,
            content = content,
            contentHtml = contentHtml,
            outline = outlineJson?.toString(),
            draft = draft,
            claimReport = claimReport,
            plagiarismChanges = plagiarismChanges,
            seoMeta = seoMeta,
            imagePlan = imagePlan,
            mediaMap = mediaMap,
            wpPayload = wpPayload
        )
    }

    private fun readJsonFile(dir: Path, filename: String): JsonNode? {
        val file = dir.resolve(filename)
        return if (Files.exists(file)) {
            try {
                objectMapper.readTree(Files.readString(file))
            } catch (e: Exception) {
                logger.warn("Failed to parse JSON file: $file", e)
                null
            }
        } else {
            logger.debug("File not found: $file")
            null
        }
    }

    private fun readJsonFileAsString(dir: Path, filename: String): String? {
        val file = dir.resolve(filename)
        return if (Files.exists(file)) {
            try {
                Files.readString(file)
            } catch (e: Exception) {
                logger.warn("Failed to read file: $file", e)
                null
            }
        } else {
            null
        }
    }

    private fun readTextFile(dir: Path, filename: String): String? {
        val file = dir.resolve(filename)
        return if (Files.exists(file)) {
            try {
                Files.readString(file)
            } catch (e: Exception) {
                logger.warn("Failed to read file: $file", e)
                null
            }
        } else {
            null
        }
    }

    sealed class ImportResult {
        data class Success(val post: Post) : ImportResult()
        data class AlreadyExists(val post: Post) : ImportResult()
        data class Failure(val message: String) : ImportResult()

        companion object {
            fun success(post: Post) = Success(post)
            fun alreadyExists(post: Post) = AlreadyExists(post)
            fun failure(message: String) = Failure(message)
        }
    }
}
