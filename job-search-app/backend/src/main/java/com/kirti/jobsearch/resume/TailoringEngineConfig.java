package com.kirti.jobsearch.resume;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Picks the live Anthropic engine when a real API key is configured and the
 * transparent offline engine otherwise, so the app runs fully without a key.
 */
@Configuration
public class TailoringEngineConfig {

    private static final Logger log = LoggerFactory.getLogger(TailoringEngineConfig.class);

    @Bean
    @Primary
    public TailoringEngine activeTailoringEngine(
            @Value("${spring.ai.anthropic.api-key}") String apiKey,
            AnthropicTailoringEngine anthropic,
            OfflineTailoringEngine offline) {
        boolean live = apiKey != null && !apiKey.isBlank() && !"not-configured".equals(apiKey);
        log.info("Resume tailoring engine: {}", live ? "Anthropic (Spring AI)" : "offline fallback");
        return live ? anthropic : offline;
    }
}
