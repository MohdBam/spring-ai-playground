package com.mohdbam.spring_ai_playground.rag;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

@RestController
public class ModelComparisonController {

    private final ChatClient chatClient;
    private final VectorStore vectorStore;

    public ModelComparisonController(ChatClient.Builder chatClientBuilder, VectorStore vectorStore) {
        this.chatClient = chatClientBuilder
        //.defaultAdvisors(new QuestionAnswerAdvisor(vectorStore))
        .build();
        this.vectorStore = vectorStore;
    }

    @GetMapping("/compare-models")
    public String compareModels() {
        return chatClient.prompt()
                .user("Give me a list of all the models from OpenAI along with their context window.")
                .call()
                .content();
    }

    @GetMapping("/compare-models/rag")
    public String compareModelsRag() {
        return chatClient.prompt()
                .user("Give me a list of all the models from OpenAI along with their context window.")
                .advisors(new QuestionAnswerAdvisor(vectorStore))
                .call()
                .content();
    }

    @GetMapping("/compare-models/not-in-rag")
    public String compareModelsNotInRag() {
        return chatClient.prompt()
                .user("Give me token size for models provided by Microsoft.")
                .advisors(new QuestionAnswerAdvisor(vectorStore))
                .call()
                .content();
    }
}
