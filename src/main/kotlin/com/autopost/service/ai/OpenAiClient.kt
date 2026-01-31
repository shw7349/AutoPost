package com.autopost.service.ai

import com.autopost.config.OpenAiProperties
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient

@Service
@ConditionalOnProperty(name = ["openai.api-key"], matchIfMissing = false)
class OpenAiClient(
    private val properties: OpenAiProperties,
    private val objectMapper: ObjectMapper
) : AiClient {

    private val logger = LoggerFactory.getLogger(javaClass)

    private val restClient = RestClient.builder()
        .baseUrl(properties.baseUrl)
        .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer ${properties.apiKey}")
        .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
        .build()

    override fun chat(prompt: String, systemPrompt: String?): String {
        val messages = mutableListOf<Map<String, String>>()

        systemPrompt?.let {
            messages.add(mapOf("role" to "system", "content" to it))
        }
        messages.add(mapOf("role" to "user", "content" to prompt))

        val request = mapOf(
            "model" to properties.model,
            "messages" to messages,
            "temperature" to 0.7,
            "max_tokens" to 4096
        )

        logger.info("Calling OpenAI API with model: ${properties.model}")

        val response = restClient.post()
            .uri("/chat/completions")
            .body(request)
            .retrieve()
            .body(String::class.java)

        val json = objectMapper.readTree(response)
        return json.path("choices").firstOrNull()
            ?.path("message")?.path("content")?.asText()
            ?: throw RuntimeException("No response from OpenAI")
    }

    override fun getProviderName(): String = "OpenAI"
}
