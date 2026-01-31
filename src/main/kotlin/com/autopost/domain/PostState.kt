package com.autopost.domain

enum class PostState(val description: String, val order: Int) {
    PENDING_KEYWORD("키워드 선정 대기", 0),
    KEYWORD_SELECTED("키워드 선정 완료", 1),
    OUTLINE_DONE("기획서 생성 완료", 2),
    DRAFT_DONE("초안 작성 완료", 3),
    FACT_CHECK_DONE("사실 검증 완료", 4),
    PLAGIARISM_OK("표절 검사 통과", 5),
    EDIT_DONE("편집 완료", 6),
    SEO_DONE("SEO 최적화 완료", 7),
    IMAGES_PENDING("이미지 생성 대기", 8),
    IMAGES_DONE("이미지 생성 완료", 9),
    WP_PAYLOAD_READY("WP 페이로드 준비 완료", 10),
    PUBLISHED("발행 완료", 11),
    FAILED("실패", -1);

    fun canTransitionTo(next: PostState): Boolean {
        if (this == FAILED) return false
        if (next == FAILED) return true
        return next.order == this.order + 1 || next.order == this.order
    }

    companion object {
        fun fromPipelineStatus(status: String): PostState {
            return when (status.uppercase().replace("-", "_").replace(" ", "_")) {
                "PENDING_KEYWORD" -> PENDING_KEYWORD
                "KEYWORD_SELECTED" -> KEYWORD_SELECTED
                "OUTLINE_DONE" -> OUTLINE_DONE
                "DRAFT_DONE" -> DRAFT_DONE
                "FACT_CHECK_DONE" -> FACT_CHECK_DONE
                "PLAGIARISM_OK" -> PLAGIARISM_OK
                "EDIT_DONE" -> EDIT_DONE
                "SEO_DONE" -> SEO_DONE
                "IMAGES_PENDING" -> IMAGES_PENDING
                "IMAGES_DONE" -> IMAGES_DONE
                "WP_PAYLOAD_READY" -> WP_PAYLOAD_READY
                "PUBLISHED" -> PUBLISHED
                "FAILED" -> FAILED
                else -> PENDING_KEYWORD
            }
        }
    }
}
