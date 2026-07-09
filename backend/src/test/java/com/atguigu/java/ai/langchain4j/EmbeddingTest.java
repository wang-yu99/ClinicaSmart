package com.atguigu.java.ai.langchain4j;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.loader.FileSystemDocumentLoader;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.store.embedding.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Arrays;
import java.util.List;

@SpringBootTest
public class EmbeddingTest {
    @Autowired
    private EmbeddingModel embeddingModel;
    @Test
    public void testEmbeddingModel(){
        Response<Embedding> embed = embeddingModel.embed("hello");
        System.out.println("Vector dimensions: " + embed.content().vector().length);
        System.out.println("Vector output: " + embed.toString());
        }


    @Autowired
    private EmbeddingStore embeddingStore;

    /** Embeds two sample texts and stores them in Pinecone. Smoke-test for the ingestion pipeline. */
    @Test
    public void testPineconeEmbeded() {
        TextSegment segment1 = TextSegment.from("I enjoy badminton");
        Embedding embedding1 = embeddingModel.embed(segment1).content();
        embeddingStore.add(embedding1, segment1);
        TextSegment segment2 = TextSegment.from("The weather is nice today");
        Embedding embedding2 = embeddingModel.embed(segment2).content();
        embeddingStore.add(embedding2, segment2);
    }

    /** Performs a similarity search against the Pinecone index. */
    @Test
    public void embeddingSearch() {
        Embedding queryEmbedding = embeddingModel.embed("What is your favourite sport?").content();
        EmbeddingSearchRequest searchRequest = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
                .maxResults(1)
                .build();
        EmbeddingSearchResult<TextSegment> searchResult = embeddingStore.search(searchRequest);
        EmbeddingMatch<TextSegment> embeddingMatch = searchResult.matches().get(0);
        System.out.println(embeddingMatch.score());
        System.out.println(embeddingMatch.embedded().text());
    }

    /** Ingests clinic knowledge documents into Pinecone. Run once per new document. */
    @Test
    public void testUploadKnowledgeLibrary() {
            Document document4 = FileSystemDocumentLoader.loadDocument("D:/BaiduNetdiskDownload/硅谷小智/资料/knowledge/payment_info.md");
            List<Document> documents = Arrays.asList(document4);
            EmbeddingStoreIngestor
                    .builder()
                    .embeddingStore(embeddingStore)
                    .embeddingModel(embeddingModel)
                    .build()
                    .ingest(documents);
    }


}
