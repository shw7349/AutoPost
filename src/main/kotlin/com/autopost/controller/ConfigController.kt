package com.autopost.controller

import com.autopost.config.*
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/config")
class ConfigController(
    private val openAiProperties: OpenAiProperties,
    private val anthropicProperties: AnthropicProperties,
    private val dalleProperties: DalleProperties,
    private val hyperclovaProperties: HyperclovaProperties,
    private val wordPressProperties: WordPressProperties,
    private val awsProperties: AwsProperties,
    private val googleTrendsProperties: GoogleTrendsProperties,
    private val naverProperties: NaverProperties
) {

    @GetMapping("/status")
    fun getConfigStatus(): ResponseEntity<ConfigStatusResponse> {
        val status = ConfigStatusResponse(
            openai = ApiStatus(
                configured = openAiProperties.apiKey.isNotBlank(),
                model = openAiProperties.model
            ),
            anthropic = ApiStatus(
                configured = anthropicProperties.apiKey.isNotBlank(),
                model = anthropicProperties.model
            ),
            dalle = ApiStatus(
                configured = dalleProperties.apiKey.isNotBlank(),
                model = dalleProperties.model
            ),
            hyperclova = ApiStatus(
                configured = hyperclovaProperties.apiKey.isNotBlank(),
                model = null
            ),
            wordpress = WordPressStatus(
                configured = wordPressProperties.isConfigured(),
                baseUrl = wordPressProperties.baseUrl.takeIf { it.isNotBlank() }
            ),
            aws = AwsStatus(
                configured = awsProperties.accessKey.isNotBlank(),
                bucket = awsProperties.s3.bucket.takeIf { it.isNotBlank() },
                region = awsProperties.s3.region
            ),
            googleTrends = ApiStatus(
                configured = googleTrendsProperties.apiKey.isNotBlank(),
                model = null
            ),
            naver = ApiStatus(
                configured = naverProperties.clientId.isNotBlank(),
                model = null
            )
        )
        return ResponseEntity.ok(status)
    }

    data class ConfigStatusResponse(
        val openai: ApiStatus,
        val anthropic: ApiStatus,
        val dalle: ApiStatus,
        val hyperclova: ApiStatus,
        val wordpress: WordPressStatus,
        val aws: AwsStatus,
        val googleTrends: ApiStatus,
        val naver: ApiStatus
    )

    data class ApiStatus(
        val configured: Boolean,
        val model: String?
    )

    data class WordPressStatus(
        val configured: Boolean,
        val baseUrl: String?
    )

    data class AwsStatus(
        val configured: Boolean,
        val bucket: String?,
        val region: String
    )
}
