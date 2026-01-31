package com.autopost.controller

import com.autopost.domain.Post
import com.autopost.domain.PostState
import com.autopost.service.ArtifactImportService
import com.autopost.service.PostService
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/posts")
class PostApiController(
    private val postService: PostService,
    private val artifactImportService: ArtifactImportService
) {

    @GetMapping
    fun getAllPosts(): ResponseEntity<List<PostSummaryDto>> {
        val posts = postService.findAll()
        return ResponseEntity.ok(posts.map { it.toSummaryDto() })
    }

    @GetMapping("/{id}")
    fun getPost(@PathVariable id: Long): ResponseEntity<PostDetailDto> {
        val post = postService.findById(id) ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(post.toDetailDto())
    }

    @PostMapping("/import/{date}")
    fun importArtifacts(@PathVariable date: String): ResponseEntity<ImportResultDto> {
        return when (val result = artifactImportService.importArtifacts(date)) {
            is ArtifactImportService.ImportResult.Success ->
                ResponseEntity.status(HttpStatus.CREATED)
                    .body(ImportResultDto("created", "Successfully imported artifacts", result.post.id))

            is ArtifactImportService.ImportResult.AlreadyExists ->
                ResponseEntity.ok(ImportResultDto("exists", "Artifacts already imported", result.post.id))

            is ArtifactImportService.ImportResult.Failure ->
                ResponseEntity.badRequest()
                    .body(ImportResultDto("error", result.message, null))
        }
    }

    @PutMapping("/{id}/state")
    fun updateState(
        @PathVariable id: Long,
        @RequestBody request: StateUpdateRequest
    ): ResponseEntity<PostSummaryDto> {
        return try {
            val state = PostState.valueOf(request.state)
            val post = postService.updateState(id, state)
            ResponseEntity.ok(post.toSummaryDto())
        } catch (e: IllegalArgumentException) {
            ResponseEntity.badRequest().build()
        } catch (e: IllegalStateException) {
            ResponseEntity.status(HttpStatus.CONFLICT).build()
        }
    }

    @GetMapping("/pending")
    fun getPendingPosts(): ResponseEntity<List<PostSummaryDto>> {
        val posts = postService.findPendingPosts()
        return ResponseEntity.ok(posts.map { it.toSummaryDto() })
    }

    // DTOs
    data class PostSummaryDto(
        val id: Long,
        val executionDate: String,
        val state: String,
        val stateDescription: String,
        val mainKeyword: String,
        val title: String?,
        val postType: String?,
        val createdAt: String,
        val updatedAt: String
    )

    data class PostDetailDto(
        val id: Long,
        val executionDate: String,
        val state: String,
        val stateDescription: String,
        val mainKeyword: String,
        val supportKeywords: String?,
        val postType: String?,
        val title: String?,
        val content: String?,
        val contentHtml: String?,
        val outline: String?,
        val seoMeta: String?,
        val imagePlan: String?,
        val wpPayload: String?,
        val createdAt: String,
        val updatedAt: String,
        val publishedAt: String?
    )

    data class StateUpdateRequest(val state: String)

    data class ImportResultDto(
        val status: String,
        val message: String,
        val postId: Long?
    )

    // Extension functions
    private fun Post.toSummaryDto() = PostSummaryDto(
        id = id!!,
        executionDate = executionDate.toString(),
        state = state.name,
        stateDescription = state.description,
        mainKeyword = mainKeyword,
        title = title,
        postType = postType,
        createdAt = createdAt.toString(),
        updatedAt = updatedAt.toString()
    )

    private fun Post.toDetailDto() = PostDetailDto(
        id = id!!,
        executionDate = executionDate.toString(),
        state = state.name,
        stateDescription = state.description,
        mainKeyword = mainKeyword,
        supportKeywords = supportKeywords,
        postType = postType,
        title = title,
        content = content,
        contentHtml = contentHtml,
        outline = outline,
        seoMeta = seoMeta,
        imagePlan = imagePlan,
        wpPayload = wpPayload,
        createdAt = createdAt.toString(),
        updatedAt = updatedAt.toString(),
        publishedAt = publishedAt?.toString()
    )
}
