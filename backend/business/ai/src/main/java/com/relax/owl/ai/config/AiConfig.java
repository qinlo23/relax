package com.relax.owl.ai.config;


import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.relax.owl.ai.constant.ChatClientProperties;

/**
 * 有关AI的
 *
 * @author slnt23
 * @since 2026/4/12
 */

@Configuration
public class AiConfig {

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder, ChatClientProperties properties) {
        return builder
                .defaultSystem(properties.getDefaultSystem())
                .build();
    }

}
