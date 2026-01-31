package com.autopost.service.ai

import com.autopost.config.AnthropicProperties
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient

@Service
@ConditionalOnProperty(name = ["anthropic.api-key"], matchIfMissing = false)
class AnthropicClient(
    private val properties: AnthropicProperties,
    private val objectMapper: ObjectMapper
) : AiClient {

    private val logger = LoggerFactory.getLogger(javaClass)

    private val restClient = RestClient.builder()
        .baseUrl("https://api.anthropic.com")
        .defaultHeader("x-api-key", properties.apiKey)
        .defaultHeader("anthropic-version", "2023-06-01")
        .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
        .build()

    override fun chat(prompt: String, systemPrompt: String?): String {
        val request = mutableMapOf<String, Any>(
            "model" to properties.model,
            "max_tokens" to 4096,
            "messages" to listOf(
                mapOf("role" to "user", "content" to prompt)
            )
        )

        systemPrompt?.let {
            request["system"] = it
        }

        logger.info("Calling Anthropic API with model: ${properties.model}")

        val response = restClient.post()
            .uri("/v1/messages")
            .body(request)
            .retrieve()
            .body(String::class.java)

        val json = objectMapper.readTree(response)
        return json.path("content").firstOrNull()
            ?.path("text")?.asText()
            ?: throw RuntimeException("No response from Anthropic")
    }

    override fun getProviderName(): String = "Anthropic"
}
