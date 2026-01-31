package com.autopost.config

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Configuration

@Configuration
@EnableConfigurationProperties(
    OpenAiProperties::class,
    AnthropicProperties::class,
    DalleProperties::class,
    HyperclovaProperties::class,
    WordPressProperties::class,
    AwsProperties::class,
    GoogleTrendsProperties::class,
    NaverProperties::class
)
class AppConfig
