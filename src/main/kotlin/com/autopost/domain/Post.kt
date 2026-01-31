package com.autopost.domain

import jakarta.persistence.*
import java.time.LocalDate
import java.time.LocalDateTime

@Entity
@Table(name = "posts")
class Post(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(nullable = false)
    var executionDate: LocalDate,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var state: PostState = PostState.PENDING_KEYWORD,

    @Column(nullable = false)
    var mainKeyword: String,

    @Column(columnDefinition = "TEXT")
    var supportKeywords: String? = null, // JSON array

    @Column
    var postType: String? = null,

    @Column
    var title: String? = null,

    @Column(columnDefinition = "TEXT")
    var content: String? = null, // Final edited markdown

    @Column(columnDefinition = "TEXT")
    var contentHtml: String? = null, // WordPress HTML

    @Column(columnDefinition = "TEXT")
    var outline: String? = null, // 02-outline.json content

    @Column(columnDefinition = "TEXT")
    var draft: String? = null, // 03-draft.md content

    @Column(columnDefinition = "TEXT")
    var claimReport: String? = null, // 04-claim-report.json

    @Column(columnDefinition = "TEXT")
    var plagiarismChanges: String? = null, // 05-changes.json

    @Column(columnDefinition = "TEXT")
    var seoMeta: String? = null, // 07-seo.json content

    @Column(columnDefinition = "TEXT")
    var imagePlan: String? = null, // 08-image-plan.json content

    @Column(columnDefinition = "TEXT")
    var mediaMap: String? = null, // 09-media-map.json content

    @Column(columnDefinition = "TEXT")
    var wpPayload: String? = null, // 09-wp-payload.json content

    @Column(nullable = false, updatable = false)
    var createdAt: LocalDateTime = LocalDateTime.now(),

    @Column(nullable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now(),

    @Column
    var publishedAt: LocalDateTime? = null
) {
    @PreUpdate
    fun onUpdate() {
        updatedAt = LocalDateTime.now()
    }

    fun updateState(newState: PostState) {
        if (state.canTransitionTo(newState)) {
            state = newState
            if (newState == PostState.PUBLISHED) {
                publishedAt = LocalDateTime.now()
            }
        } else {
            throw IllegalStateException("Cannot transition from $state to $newState")
        }
    }
}
