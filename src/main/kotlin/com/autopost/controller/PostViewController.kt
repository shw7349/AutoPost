package com.autopost.controller

import com.autopost.domain.PostState
import com.autopost.service.PostService
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable

@Controller
class PostViewController(
    private val postService: PostService,
    private val objectMapper: ObjectMapper
) {

    @GetMapping("/")
    fun listPosts(model: Model): String {
        val posts = postService.findAll()
        model.addAttribute("posts", posts)
        model.addAttribute("states", PostState.values())
        return "posts/list"
    }

    @GetMapping("/generate")
    fun generatePage(): String {
        return "generate"
    }

    @GetMapping("/posts/{id}")
    fun viewPost(@PathVariable id: Long, model: Model): String {
        val postWithHtml = postService.getPostWithRenderedContent(id)
            ?: return "redirect:/"

        model.addAttribute("post", postWithHtml.post)
        model.addAttribute("renderedContent", postWithHtml.renderedHtml)
        model.addAttribute("states", PostState.values())
        return "posts/detail"
    }

    @GetMapping("/posts/{id}/wp")
    fun wpPreview(@PathVariable id: Long, model: Model): String {
        val post = postService.findById(id) ?: return "redirect:/"

        model.addAttribute("post", post)

        // Parse WP payload to extract structured data
        post.wpPayload?.let { payload ->
            try {
                val json = objectMapper.readTree(payload)
                val body = json.get("body")
                model.addAttribute("wpTitle", body?.get("title")?.asText() ?: post.title)
                model.addAttribute("wpContent", body?.get("content")?.asText() ?: "")
                model.addAttribute("wpExcerpt", body?.get("excerpt")?.asText() ?: "")
                model.addAttribute("wpSlug", body?.get("slug")?.asText() ?: "")
                model.addAttribute("wpStatus", body?.get("status")?.asText() ?: "draft")
            } catch (e: Exception) {
                model.addAttribute("wpContent", post.contentHtml ?: "")
            }
        } ?: run {
            model.addAttribute("wpContent", post.contentHtml ?: "")
        }

        return "posts/wp-preview"
    }

    @GetMapping("/posts/{id}/seo")
    fun seoPreview(@PathVariable id: Long, model: Model): String {
        val post = postService.findById(id) ?: return "redirect:/"

        model.addAttribute("post", post)

        // Parse SEO metadata
        post.seoMeta?.let { seoJson ->
            try {
                val seo = objectMapper.readTree(seoJson)
                model.addAttribute("metaTitle", seo.get("meta_title")?.asText() ?: "")
                model.addAttribute("metaDescription", seo.get("meta_description")?.asText() ?: "")
                model.addAttribute("slug", seo.get("slug")?.asText() ?: "")

                // Tags
                val tags = seo.get("tags")?.map { it.asText() } ?: emptyList<String>()
                model.addAttribute("tags", tags)

                // Categories
                val categories = seo.get("categories")?.map { it.asText() } ?: emptyList<String>()
                model.addAttribute("categories", categories)

                // FAQ
                val faqList = seo.get("faq")?.map { faq ->
                    mapOf(
                        "question" to (faq.get("q")?.asText() ?: ""),
                        "answer" to (faq.get("a")?.asText() ?: "")
                    )
                } ?: emptyList()
                model.addAttribute("faqList", faqList)

                // Image alts
                val imageAlts = seo.get("image_alts")?.map { alt ->
                    mapOf(
                        "id" to (alt.get("placeholder_id")?.asText() ?: ""),
                        "alt" to (alt.get("alt")?.asText() ?: "")
                    )
                } ?: emptyList()
                model.addAttribute("imageAlts", imageAlts)

                // Structured data (pretty print)
                seo.get("structured_data")?.let { sd ->
                    model.addAttribute("structuredData", objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(sd))
                }
            } catch (e: Exception) {
                model.addAttribute("seoError", "Failed to parse SEO data: ${e.message}")
            }
        }

        return "posts/seo"
    }

    @GetMapping("/posts/{id}/outline")
    fun outlinePreview(@PathVariable id: Long, model: Model): String {
        val post = postService.findById(id) ?: return "redirect:/"

        model.addAttribute("post", post)

        // Parse outline
        post.outline?.let { outlineJson ->
            try {
                val outline = objectMapper.readTree(outlineJson)
                model.addAttribute("titleCandidates", outline.get("title_candidates")?.map { it.asText() } ?: emptyList<String>())
                model.addAttribute("selectedTitle", outline.get("selected_title")?.asText() ?: "")

                // Sections
                val sections = outline.get("outline")?.map { section ->
                    mapOf<String, Any>(
                        "h2" to (section.get("h2")?.asText() ?: ""),
                        "summary" to (section.get("summary_line")?.asText() ?: ""),
                        "bullets" to (section.get("bullets")?.map { it.asText() } ?: emptyList<String>()),
                        "placeholders" to (section.get("placeholders")?.map { p ->
                            mapOf<String, String>(
                                "id" to (p.get("id")?.asText() ?: ""),
                                "type" to (p.get("type")?.asText() ?: ""),
                                "ratio" to (p.get("ratio")?.asText() ?: ""),
                                "desc" to (p.get("desc")?.asText() ?: "")
                            )
                        } ?: emptyList<Map<String, String>>())
                    )
                } ?: emptyList<Map<String, Any>>()
                model.addAttribute("sections", sections)

                // FAQ questions
                val faqQuestions = outline.get("faq_questions")?.map { it.asText() } ?: emptyList<String>()
                model.addAttribute("faqQuestions", faqQuestions)

            } catch (e: Exception) {
                model.addAttribute("outlineError", "Failed to parse outline: ${e.message}")
            }
        }

        return "posts/outline"
    }
}
