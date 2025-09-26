package com.mohdbam.spring_ai_playground.rag;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.model.transformer.KeywordMetadataEnricher;
import org.springframework.ai.model.transformer.SummaryMetadataEnricher;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import lombok.extern.slf4j.Slf4j;

@Configuration
@Slf4j
public class RagConfiguration {

    private final String vectorStoreName = "vectorstore.json";

    @Value("classpath:/data/models.json")
    private Resource models;

    @Bean
    SimpleVectorStore simpleVectorStore(EmbeddingModel embeddingModel, ChatModel chatModel) {
        var simpleVectorStore = SimpleVectorStore.builder(embeddingModel)
                .build();

        File vectorStoreFile = getVectorStoreFile();
        if (vectorStoreFile.exists()) {
            log.info("Loading vector store from file: {}", vectorStoreFile.getAbsolutePath());
            simpleVectorStore.load(vectorStoreFile);
        } else {
            log.info("No existing vector store found, creating a new one at {}.", vectorStoreFile.getAbsolutePath());
            List<Document> documents = extract();

            List<Document> splitDocuments = transform(documents, chatModel);

            load(simpleVectorStore, splitDocuments);
            simpleVectorStore.save(vectorStoreFile);
        }

        return simpleVectorStore;
    }

    private static void load(SimpleVectorStore simpleVectorStore, List<Document> splitDocuments) {
        simpleVectorStore.add(splitDocuments);
    }

    private static List<Document> transform(List<Document> documents, ChatModel chatModel) {
        TokenTextSplitter tokenTextSplitter = new TokenTextSplitter();
        List<Document> transformedDocuments = tokenTextSplitter.split(documents);

        SummaryMetadataEnricher summaryMetadataEnricher = new SummaryMetadataEnricher(
            chatModel, Collections.singletonList(SummaryMetadataEnricher.SummaryType.CURRENT)
        );
        transformedDocuments = summaryMetadataEnricher.apply(transformedDocuments);

        KeywordMetadataEnricher keywordMetadataEnricher = new KeywordMetadataEnricher(
            chatModel, 10
        );
        transformedDocuments = keywordMetadataEnricher.apply(transformedDocuments);

        return transformedDocuments;
    }

    private List<Document> extract() {
        TextReader textReader = new TextReader(models); //TODO maybe we need JsonReader instead
        textReader.getCustomMetadata().put("fileName", "models.txt");
        textReader.getCustomMetadata().put("source", "models.json");
        List<Document> documents = textReader.get();
        return documents;
    }

    private File getVectorStoreFile() {
        Path path = Paths.get("src", "main", "resources", "data", vectorStoreName);
        return new File(path.toUri());
    }
}
