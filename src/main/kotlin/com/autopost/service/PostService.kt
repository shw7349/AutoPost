package com.autopost.service

import com.autopost.domain.Post
import com.autopost.domain.PostState
import com.autopost.repository.PostRepository
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

@Service
@Transactional
class PostService(
    private val postRepository: PostRepository
) {
    private val markdownParser = Parser.builder().build()
    private val htmlRenderer = HtmlRenderer.builder().build()

    fun findAll(): List<Post> = postRepository.findAllByOrderByExecutionDateDesc()

    fun findById(id: Long): Post? = postRepository.findById(id).orElse(null)

    fun findByExecutionDate(date: LocalDate): Post? = postRepository.findByExecutionDate(date)

    fun findPendingPosts(): List<Post> = postRepository.findPendingPosts()

    fun save(post: Post): Post = postRepository.save(post)

    fun updateState(id: Long, newState: PostState): Post {
        val post = findById(id) ?: throw IllegalArgumentException("Post not found: $id")
        post.updateState(newState)
        return postRepository.save(post)
    }

    fun existsByExecutionDate(date: LocalDate): Boolean = postRepository.existsByExecutionDate(date)

    fun renderMarkdownToHtml(markdown: String?): String {
        if (markdown.isNullOrBlank()) return ""
        val document = markdownParser.parse(markdown)
        return htmlRenderer.render(document)
    }

    fun getPostWithRenderedContent(id: Long): PostWithHtml? {
        val post = findById(id) ?: return null
        val renderedHtml = renderMarkdownToHtml(post.content)
        return PostWithHtml(post, renderedHtml)
    }

    data class PostWithHtml(
        val post: Post,
        val renderedHtml: String
    )
}
