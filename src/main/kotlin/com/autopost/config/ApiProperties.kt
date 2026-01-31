package com.autopost.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "openai")
data class OpenAiProperties(
    val apiKey: String = "",
    val model: String = "gpt-4o",
    val baseUrl: String = "https://api.openai.com/v1"
)

@ConfigurationProperties(prefix = "anthropic")
data class AnthropicProperties(
    val apiKey: String = "",
    val model: String = "claude-sonnet-4-20250514"
)

@ConfigurationProperties(prefix = "dalle")
data class DalleProperties(
    val apiKey: String = "",
    val model: String = "dall-e-3",
    val size: String = "1024x1024",
    val quality: String = "standard"
)

@ConfigurationProperties(prefix = "hyperclova")
data class HyperclovaProperties(
    val apiKey: String = "",
    val apiKeyPrimary: String = "",
    val baseUrl: String = "https://clovastudio.apigw.ntruss.com"
)

@ConfigurationProperties(prefix = "wordpress")
data class WordPressProperties(
    val baseUrl: String = "",
    val username: String = "",
    val applicationPassword: String = ""
) {
    fun isConfigured(): Boolean =
        baseUrl.isNotBlank() && username.isNotBlank() && applicationPassword.isNotBlank()
}

@ConfigurationProperties(prefix = "aws")
data class AwsProperties(
    val accessKey: String = "",
    val secretKey: String = "",
    val s3: S3Properties = S3Properties()
) {
    data class S3Properties(
        val bucket: String = "",
        val region: String = "ap-northeast-2"
    )
}

@ConfigurationProperties(prefix = "google.trends")
data class GoogleTrendsProperties(
    val apiKey: String = ""
)

@ConfigurationProperties(prefix = "naver")
data class NaverProperties(
    val clientId: String = "",
    val clientSecret: String = ""
)
