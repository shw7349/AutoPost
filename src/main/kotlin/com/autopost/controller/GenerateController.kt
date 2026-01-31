package com.autopost.controller

import com.autopost.service.ai.AiClientFactory
import com.autopost.service.pipeline.ContentPipelineService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/generate")
class GenerateController(
    private val pipelineService: ContentPipelineService,
    private val aiClientFactory: AiClientFactory
) {

    @GetMapping("/providers")
    fun getAvailableProviders(): ResponseEntity<ProvidersResponse> {
        val providers = aiClientFactory.getAvailableProviders()
        return ResponseEntity.ok(ProvidersResponse(providers))
    }

    @PostMapping
    fun generatePost(@RequestBody request: GenerateRequest): ResponseEntity<GenerateResponse> {
        return try {
            val post = pipelineService.generateFromKeyword(
                keyword = request.keyword,
                provider = request.provider,
                targetAudience = request.targetAudience ?: "일반 독자",
                postType = request.postType ?: "guide"
            )

            ResponseEntity.ok(
                GenerateResponse(
                    success = true,
                    postId = post.id!!,
                    title = post.title,
                    state = post.state.name,
                    message = "글 생성이 완료되었습니다."
                )
            )
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(
                GenerateResponse(
                    success = false,
                    postId = null,
                    title = null,
                    state = "FAILED",
                    message = "생성 실패: ${e.message}"
                )
            )
        }
    }

    data class GenerateRequest(
        val keyword: String,
        val provider: String? = null,
        val targetAudience: String? = null,
        val postType: String? = null
    )

    data class GenerateResponse(
        val success: Boolean,
        val postId: Long?,
        val title: String?,
        val state: String,
        val message: String
    )

    data class ProvidersResponse(
        val providers: List<String>
    )
}
