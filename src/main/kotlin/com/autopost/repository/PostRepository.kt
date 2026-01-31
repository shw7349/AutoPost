package com.autopost.repository

import com.autopost.domain.Post
import com.autopost.domain.PostState
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.time.LocalDate

@Repository
interface PostRepository : JpaRepository<Post, Long> {

    fun findByExecutionDate(executionDate: LocalDate): Post?

    fun findByState(state: PostState): List<Post>

    fun findAllByOrderByExecutionDateDesc(): List<Post>

    @Query("SELECT p FROM Post p WHERE p.state != 'PUBLISHED' AND p.state != 'FAILED' ORDER BY p.executionDate DESC")
    fun findPendingPosts(): List<Post>

    fun existsByExecutionDate(executionDate: LocalDate): Boolean

    @Query("SELECT p FROM Post p WHERE p.mainKeyword LIKE %:keyword%")
    fun findByKeywordContaining(keyword: String): List<Post>
}
