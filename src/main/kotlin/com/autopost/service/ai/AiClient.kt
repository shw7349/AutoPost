package com.autopost.service.ai

interface AiClient {
    fun chat(prompt: String, systemPrompt: String? = null): String
    fun getProviderName(): String
}
