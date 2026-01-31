package com.autopost.service.pipeline

import com.autopost.domain.Post
import com.autopost.domain.PostState
import com.autopost.service.PostService
import com.autopost.service.ai.AiClient
import com.autopost.service.ai.AiClientFactory
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

@Service
class ContentPipelineService(
    private val aiClientFactory: AiClientFactory,
    private val postService: PostService,
    private val objectMapper: ObjectMapper
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun generateFromKeyword(
        keyword: String,
        provider: String? = null,
        targetAudience: String = "일반 독자",
        postType: String = "guide"
    ): Post {
        val aiClient = aiClientFactory.getClient(provider)
        logger.info("Starting pipeline for keyword: $keyword using ${aiClient.getProviderName()}")

        // Create initial post
        var post = Post(
            executionDate = LocalDate.now(),
            mainKeyword = keyword,
            postType = postType,
            state = PostState.PENDING_KEYWORD
        )
        post = postService.save(post)

        try {
            // Step 1: Generate outline
            post = generateOutline(post, aiClient, targetAudience)

            // Step 2: Generate draft
            post = generateDraft(post, aiClient)

            // Step 3: Fact check & verify
            post = factCheck(post, aiClient)

            // Step 4: Edit & polish
            post = editContent(post, aiClient)

            // Step 5: Generate SEO metadata
            post = generateSeo(post, aiClient)

            logger.info("Pipeline completed successfully for keyword: $keyword")
            return post

        } catch (e: Exception) {
            logger.error("Pipeline failed for keyword: $keyword", e)
            post.state = PostState.FAILED
            return postService.save(post)
        }
    }

    private fun generateOutline(post: Post, aiClient: AiClient, targetAudience: String): Post {
        logger.info("Step 1: Generating outline for ${post.mainKeyword}")

        val systemPrompt = """
            당신은 SEO 최적화된 블로그 글의 기획서를 작성하는 전문가입니다.
            JSON 형식으로 응답해주세요.
        """.trimIndent()

        val prompt = """
            다음 키워드에 대한 블로그 글 기획서를 작성해주세요.

            메인 키워드: ${post.mainKeyword}
            타겟 독자: $targetAudience
            글 유형: ${post.postType}

            다음 JSON 형식으로 응답해주세요:
            {
                "title_candidates": ["제목 후보 1", "제목 후보 2", "제목 후보 3"],
                "selected_title": "선택된 최종 제목",
                "support_keywords": ["보조 키워드1", "보조 키워드2", "보조 키워드3"],
                "outline": [
                    {
                        "h2": "섹션 제목",
                        "summary_line": "섹션 요약",
                        "bullets": ["포인트1", "포인트2", "포인트3"]
                    }
                ],
                "faq_questions": ["자주 묻는 질문 1", "자주 묻는 질문 2", "자주 묻는 질문 3"]
            }

            5-7개의 H2 섹션을 포함해주세요.
        """.trimIndent()

        val response = aiClient.chat(prompt, systemPrompt)
        val outlineJson = extractJson(response)

        val json = objectMapper.readTree(outlineJson)
        post.title = json.path("selected_title").asText()
        post.supportKeywords = json.path("support_keywords").toString()
        post.outline = outlineJson
        post.state = PostState.OUTLINE_DONE

        return postService.save(post)
    }

    private fun generateDraft(post: Post, aiClient: AiClient): Post {
        logger.info("Step 2: Generating draft for ${post.mainKeyword}")

        val systemPrompt = """
            당신은 한국어 블로그 글을 작성하는 전문 작가입니다.
            자연스럽고 읽기 쉬운 문체로 작성해주세요.
            마크다운 형식으로 응답해주세요.
        """.trimIndent()

        val prompt = """
            다음 기획서를 바탕으로 블로그 글 본문을 작성해주세요.

            제목: ${post.title}
            키워드: ${post.mainKeyword}

            기획서:
            ${post.outline}

            요구사항:
            - 마크다운 형식으로 작성
            - 각 섹션은 ## (H2)로 시작
            - 자연스러운 한국어 문체
            - 구체적인 예시와 실용적인 팁 포함
            - 2000자 이상 작성
            - 이미지 위치는 [[IMG: id | 설명 | 비율]] 형식으로 표시
        """.trimIndent()

        val response = aiClient.chat(prompt, systemPrompt)

        post.draft = response
        post.state = PostState.DRAFT_DONE

        return postService.save(post)
    }

    private fun factCheck(post: Post, aiClient: AiClient): Post {
        logger.info("Step 3: Fact checking for ${post.mainKeyword}")

        val systemPrompt = """
            당신은 팩트체커입니다. 글에서 검증이 필요한 주장을 찾고 평가해주세요.
            JSON 형식으로만 응답해주세요.
        """.trimIndent()

        val prompt = """
            다음 글에서 사실 확인이 필요한 주장들을 검토해주세요.
            주요 주장 5개 이하만 검토하세요.

            ${post.draft?.take(3000) ?: ""}

            다음 JSON 형식으로 응답해주세요:
            {
                "claims": [
                    {"text": "검토한 문장", "risk": "low", "action": "keep", "reason": "이유"}
                ],
                "overall_assessment": "전체 평가 (1-2문장)"
            }
        """.trimIndent()

        return try {
            val response = aiClient.chat(prompt, systemPrompt)
            val json = extractJson(response)
            objectMapper.readTree(json) // Validate JSON
            post.claimReport = json
            post.content = post.draft // Use draft as base content
            post.state = PostState.FACT_CHECK_DONE
            postService.save(post)
        } catch (e: Exception) {
            logger.warn("Fact check parsing failed, skipping: ${e.message}")
            post.claimReport = """{"claims":[],"overall_assessment":"자동 검증 건너뜀"}"""
            post.content = post.draft
            post.state = PostState.FACT_CHECK_DONE
            postService.save(post)
        }
    }

    private fun editContent(post: Post, aiClient: AiClient): Post {
        logger.info("Step 4: Editing content for ${post.mainKeyword}")

        val systemPrompt = """
            당신은 전문 에디터입니다. 글을 더 읽기 쉽고 매력적으로 다듬어주세요.
        """.trimIndent()

        val prompt = """
            다음 글을 편집해주세요.

            ${post.content ?: post.draft}

            편집 기준:
            - 중복 표현 제거
            - 문장 간결하게
            - 두괄식 구조 (결론 먼저)
            - AI가 쓴 티 제거 (과도한 수식어, 반복적 패턴)
            - 톤 일관성 유지
            - 클릭 유도형 소제목 (과장 금지)

            마크다운 형식으로 전체 편집본을 반환해주세요.
        """.trimIndent()

        val response = aiClient.chat(prompt, systemPrompt)

        post.content = response
        post.state = PostState.EDIT_DONE

        return postService.save(post)
    }

    private fun generateSeo(post: Post, aiClient: AiClient): Post {
        logger.info("Step 5: Generating SEO for ${post.mainKeyword}")

        val systemPrompt = """
            당신은 SEO 전문가입니다. 검색 최적화를 위한 메타데이터를 생성해주세요.
            JSON 형식으로만 응답해주세요.
        """.trimIndent()

        val prompt = """
            다음 글에 대한 SEO 메타데이터를 생성해주세요.

            제목: ${post.title}
            키워드: ${post.mainKeyword}
            본문 일부: ${post.content?.take(500)}

            다음 JSON 형식으로 응답 (FAQ는 3개만):
            {"meta_title":"60자 이내","meta_description":"155자 이내","slug":"url-slug","tags":["태그1","태그2"],"categories":["카테고리"],"faq":[{"q":"질문","a":"답변"}]}
        """.trimIndent()

        return try {
            val response = aiClient.chat(prompt, systemPrompt)
            val seoJson = extractJson(response)
            objectMapper.readTree(seoJson) // Validate JSON
            post.seoMeta = seoJson
            post.state = PostState.SEO_DONE
            post.contentHtml = convertMarkdownToHtml(post.content ?: "")
            postService.save(post)
        } catch (e: Exception) {
            logger.warn("SEO generation failed, using defaults: ${e.message}")
            val defaultSeo = """{"meta_title":"${post.title?.take(60)}","meta_description":"${post.mainKeyword}에 대한 가이드","slug":"${post.mainKeyword?.replace(" ", "-")}","tags":["${post.mainKeyword}"],"categories":["일반"],"faq":[]}"""
            post.seoMeta = defaultSeo
            post.state = PostState.SEO_DONE
            post.contentHtml = convertMarkdownToHtml(post.content ?: "")
            postService.save(post)
        }
    }

    private fun extractJson(text: String): String {
        // Try to extract JSON from markdown code blocks or raw text
        val jsonPattern = Regex("""```(?:json)?\s*([\s\S]*?)```""")
        val match = jsonPattern.find(text)

        return if (match != null) {
            match.groupValues[1].trim()
        } else {
            // Try to find JSON directly
            val startIdx = text.indexOf('{')
            val endIdx = text.lastIndexOf('}')
            if (startIdx >= 0 && endIdx > startIdx) {
                text.substring(startIdx, endIdx + 1)
            } else {
                text
            }
        }
    }

    private fun convertMarkdownToHtml(markdown: String): String {
        val parser = org.commonmark.parser.Parser.builder().build()
        val renderer = org.commonmark.renderer.html.HtmlRenderer.builder().build()
        val document = parser.parse(markdown)
        return renderer.render(document)
    }
}
