package com.autopost.service.ai

import org.springframework.stereotype.Component

@Component
class AiClientFactory(
    private val clients: List<AiClient>
) {
    fun getClient(provider: String? = null): AiClient {
        if (clients.isEmpty()) {
            throw IllegalStateException("No AI clients configured. Please set API keys in application-local.yml")
        }

        return when (provider?.lowercase()) {
            "openai" -> clients.find { it is OpenAiClient }
            "anthropic", "claude" -> clients.find { it is AnthropicClient }
            else -> clients.first() // Default to first available
        } ?: clients.first()
    }

    fun getAvailableProviders(): List<String> = clients.map { it.getProviderName() }
}
