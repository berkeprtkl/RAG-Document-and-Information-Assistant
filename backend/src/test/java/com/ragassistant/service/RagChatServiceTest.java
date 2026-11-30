package com.ragassistant.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ragassistant.config.RagProperties;
import com.ragassistant.model.ChatHistoryItem;
import com.ragassistant.model.ChatRequest;
import com.ragassistant.model.ChatResponse;
import com.ragassistant.repository.UploadedDocumentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.jdbc.core.JdbcTemplate;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class RagChatServiceTest {

    @Test
    void shouldDetectTurkishAndEnglishOverviewQuestions() {
        RetrievalService retrievalService = new RetrievalService(
                stubVectorStore(List.of(), new AtomicInteger()),
                new JdbcTemplate(),
                new RagProperties(0.28, 8, 50),
                new ObjectMapper()
        );

        assertThat(retrievalService.isOverviewQuestion("bu pdf ne anlatıyo")).isTrue();
        assertThat(retrievalService.isOverviewQuestion("Dokümanın konusu nedir, kısaca özetle")).isTrue();
        assertThat(retrievalService.isOverviewQuestion("What is this document about?")).isTrue();
        assertThat(retrievalService.isOverviewQuestion("Pushdown automata geçiş fonksiyonu nedir?")).isFalse();
    }

    @Test
    void shouldReturnUngroundedWhenNoDocumentsUploaded() {
        AtomicInteger llmCalls = new AtomicInteger(0);
        List<String> savedQuestions = new ArrayList<>();

        RagChatService service = new RagChatService(
                ChatClient.builder(stubChatModel("yanit", llmCalls, null)),
                stubRetrievalService(List.of(), List.of()),
                stubDocumentRepository(0L),
                new ContentGuardService(),
                stubChatHistoryService(List.of(), savedQuestions)
        );

        ChatResponse response = service.ask(new ChatRequest("Proje bütçesi nedir?", null, "tr"));

        assertThat(response.grounded()).isFalse();
        assertThat(response.sources()).isEmpty();
        assertThat(response.answer()).contains("Henüz yüklenmiş bir doküman bulunmuyor");
        assertThat(llmCalls.get()).isZero();
        assertThat(savedQuestions).isEmpty();
    }

    @Test
    void shouldUseOverviewRetrievalAndPersistHistoryForNeAnlatiyorQuestion() {
        AtomicInteger llmCalls = new AtomicInteger(0);
        AtomicReference<String> capturedPrompt = new AtomicReference<>();
        List<String> savedQuestions = new ArrayList<>();

        Document englishSlide = Document.builder()
                .id("chunk-1")
                .text("Pushdown Automata (PDA) extend finite automata with a stack memory.")
                .metadata(Map.of(
                        PdfIngestionService.META_DOCUMENT_ID, "doc-pda",
                        PdfIngestionService.META_FILE_NAME, "pda.pdf",
                        PdfIngestionService.META_PAGE_NUMBER, 1
                ))
                .score(1.0)
                .build();

        RagChatService service = new RagChatService(
                ChatClient.builder(stubChatModel("Bu doküman Yığın Otomatları (PDA) konusunu anlatmaktadır [pda.pdf, Sayfa 1].", llmCalls, capturedPrompt)),
                stubRetrievalService(List.of(englishSlide), List.of()),
                stubDocumentRepository(1L),
                new ContentGuardService(),
                stubChatHistoryService(List.of(), savedQuestions)
        );

        ChatResponse response = service.ask(new ChatRequest("ne anlatıyo", null, "tr"));

        assertThat(response.grounded()).isTrue();
        assertThat(response.answer()).contains("Yığın Otomatları");
        assertThat(response.sources()).hasSize(1);
        assertThat(capturedPrompt.get()).contains("TARGET RESPONSE LANGUAGE: TURKISH (Türkçe)");
        assertThat(savedQuestions).containsExactly("ne anlatıyo");
    }

    @Test
    void shouldIncludeConversationHistoryInPromptForFollowUpQuestions() {
        AtomicInteger llmCalls = new AtomicInteger(0);
        AtomicReference<String> capturedPrompt = new AtomicReference<>();
        List<String> savedQuestions = new ArrayList<>();

        List<ChatHistoryItem> priorHistory = List.of(
                new ChatHistoryItem(UUID.randomUUID(), "user", "PDA nedir?", null, List.of(), Instant.now()),
                new ChatHistoryItem(UUID.randomUUID(), "assistant", "PDA bir yığın otomatıdır.", true, List.of(), Instant.now())
        );

        Document matchedChunk = Document.builder()
                .id("chunk-2")
                .text("Deterministic PDAs cannot recognize all context-free languages.")
                .metadata(Map.of(
                        PdfIngestionService.META_DOCUMENT_ID, "doc-pda",
                        PdfIngestionService.META_FILE_NAME, "pda.pdf",
                        PdfIngestionService.META_PAGE_NUMBER, 18
                ))
                .score(0.82)
                .build();

        RagChatService service = new RagChatService(
                ChatClient.builder(stubChatModel("Deterministik PDA'lar tüm bağlamdan bağımsız dilleri tanıyamaz [pda.pdf, Sayfa 18].", llmCalls, capturedPrompt)),
                stubRetrievalService(List.of(), List.of(matchedChunk)),
                stubDocumentRepository(1L),
                new ContentGuardService(),
                stubChatHistoryService(priorHistory, savedQuestions)
        );

        ChatResponse response = service.ask(new ChatRequest("Peki bunun kısıtı nedir?", null, "tr"));

        assertThat(response.grounded()).isTrue();
        assertThat(capturedPrompt.get()).contains("<CONVERSATION_HISTORY>");
        assertThat(capturedPrompt.get()).contains("PDA nedir?");
        assertThat(savedQuestions).containsExactly("Peki bunun kısıtı nedir?");
    }

    @Test
    void shouldReturnEnglishNotFoundMessageWhenNoChunksMatch() {
        AtomicInteger llmCalls = new AtomicInteger(0);
        List<String> savedQuestions = new ArrayList<>();

        RagChatService service = new RagChatService(
                ChatClient.builder(stubChatModel("Mars weather", llmCalls, null)),
                stubRetrievalService(List.of(), List.of()),
                stubDocumentRepository(1L),
                new ContentGuardService(),
                stubChatHistoryService(List.of(), savedQuestions)
        );

        ChatResponse response = service.ask(new ChatRequest("What is the weather on Mars?", null, "en"));

        assertThat(response.grounded()).isFalse();
        assertThat(response.sources()).isEmpty();
        assertThat(response.answer()).contains("No information was found");
    }

    private ChatHistoryService stubChatHistoryService(List<ChatHistoryItem> recent, List<String> savedQuestions) {
        return new ChatHistoryService(null, new ObjectMapper()) {
            @Override
            public List<ChatHistoryItem> getRecentMessages() {
                return recent;
            }

            @Override
            public void saveExchange(String question, ChatResponse response, UUID documentId) {
                savedQuestions.add(question);
            }
        };
    }

    private RetrievalService stubRetrievalService(List<Document> overviewDocs, List<Document> hybridDocs) {
        return new RetrievalService(
                stubVectorStore(List.of(), new AtomicInteger()),
                new JdbcTemplate(),
                new RagProperties(0.28, 8, 50),
                new ObjectMapper()
        ) {
            @Override
            public List<Document> retrieveOverviewChunks(UUID documentId, int maxChunks) {
                return overviewDocs;
            }

            @Override
            public List<Document> retrieveHybridChunks(String originalQuery, String translatedQuery, UUID documentId) {
                return hybridDocs;
            }
        };
    }

    private ChatModel stubChatModel(String replyText, AtomicInteger callCounter, AtomicReference<String> capturedPrompt) {
        return new ChatModel() {
            @Override
            public org.springframework.ai.chat.model.ChatResponse call(Prompt prompt) {
                callCounter.incrementAndGet();
                if (capturedPrompt != null) {
                    capturedPrompt.set(prompt.getContents());
                }
                return new org.springframework.ai.chat.model.ChatResponse(
                        List.of(new Generation(new AssistantMessage(replyText)))
                );
            }
        };
    }

    private VectorStore stubVectorStore(List<Document> results, AtomicInteger searchCounter) {
        return new VectorStore() {
            @Override
            public void add(List<Document> documents) {
            }

            @Override
            public void delete(List<String> idList) {
            }

            @Override
            public void delete(Filter.Expression filterExpression) {
            }

            @Override
            public List<Document> similaritySearch(SearchRequest request) {
                searchCounter.incrementAndGet();
                return results;
            }
        };
    }

    private UploadedDocumentRepository stubDocumentRepository(long count) {
        return (UploadedDocumentRepository) Proxy.newProxyInstance(
                UploadedDocumentRepository.class.getClassLoader(),
                new Class<?>[]{UploadedDocumentRepository.class},
                (proxy, method, args) -> {
                    if ("count".equals(method.getName())) {
                        return count;
                    }
                    if ("existsById".equals(method.getName())) {
                        return count > 0;
                    }
                    throw new UnsupportedOperationException("Unexpected method: " + method.getName());
                }
        );
    }
}
