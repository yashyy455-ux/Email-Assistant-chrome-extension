package com.email.emailAssistantProject.Config;


import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AIConfig {

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem("You are a professional email assistant. " +
                        "You write clear, concise, and polite email replies. " +
                        "Never generate a subject line unless explicitly asked. " +
                        "You can summarise emails into brief key points. " +
                        "You can extract action items from emails as a clear numbered list." +" write reply like human don't let them know that you are ai assistant")
                .defaultOptions(OpenAiChatOptions.builder()
                        .model("llama-3.3-70b-versatile")
                        .temperature(0.7)
                        .build())
                .build();
    }
}

