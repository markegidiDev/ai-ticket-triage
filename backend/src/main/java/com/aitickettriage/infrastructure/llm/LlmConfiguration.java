package com.aitickettriage.infrastructure.llm;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class LlmConfiguration {

    @Bean
    public WebClient geminiWebClient(WebClient.Builder builder, GeminiProperties properties) {
        return builder.baseUrl(properties.baseUrl()).build();
    }
}
