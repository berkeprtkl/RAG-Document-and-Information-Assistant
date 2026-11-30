package com.ragassistant.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ragassistant.config.RagProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class RetrievalService {

    private static final Logger log = LoggerFactory.getLogger(RetrievalService.class);
    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS;
    private static final Locale TR_LOCALE = Locale.forLanguageTag("tr-TR");

    private static final List<Pattern> OVERVIEW_PATTERNS = List.of(
            Pattern.compile("(ne\\s+anlat[ıi]yor|ne\\s+anlat[ıi]yo|neden\\s+bahsediyor|neden\\s+bahsediyo)", FLAGS),
            Pattern.compile("(konusu\\s+ne|temel\\s+amac[ıi]|ana\\s+fikir|i[çc]eri[ğg]i\\s+ne|neler\\s+anlat[ıi]l)", FLAGS),
            Pattern.compile("(\\b[öo]zet\\b|[öo]zetle|genel\\s+bak[ıi][şs]|ana\\s+maddeler|ana\\s+ba[şs]l[ıi]klar)", FLAGS),
            Pattern.compile("(what\\s+is\\s+(this(\\s+(document|pdf|file|paper|book|slide|lecture))?|the\\s+(document|pdf|file|paper|book)|it)\\s+about|what\\s+does\\s+(this(\\s+(document|pdf|file))?|it)\\s+(cover|discuss|explain))", FLAGS),
            Pattern.compile("(\\bsummar(y|ize|ise)\\b|\\boverview\\b|main\\s+(points?|topics?|purpose|ideas?)|key\\s+takeaways?)", FLAGS)
    );

    private static final Set<String> STOP_WORDS = Set.of(
            "nedir", "nasıl", "neden", "hangi", "kimdir", "kaç", "neler", "nelerdir",
            "hakkında", "ilgili", "göre", "için", "olan", "olarak", "daha", "çok",
            "doküman", "dokümanda", "pdf", "belge", "sayfa", "bölüm", "anlat",
            "what", "where", "when", "which", "who", "how", "why", "does", "this",
            "that", "with", "from", "about", "into", "document", "page", "section",
            "the", "and", "for", "are", "was", "were", "have", "has", "explain"
    );

    private final VectorStore vectorStore;
    private final JdbcTemplate jdbcTemplate;
    private final RagProperties ragProperties;
    private final ObjectMapper objectMapper;

    public RetrievalService(
            VectorStore vectorStore,
            JdbcTemplate jdbcTemplate,
            RagProperties ragProperties,
            ObjectMapper objectMapper
    ) {
        this.vectorStore = vectorStore;
        this.jdbcTemplate = jdbcTemplate;
        this.ragProperties = ragProperties;
        this.objectMapper = objectMapper;
    }

    public boolean isOverviewQuestion(String question) {
        if (question == null || question.isBlank()) {
            return false;
        }
        String normalized = question.toLowerCase(TR_LOCALE);
        for (Pattern pattern : OVERVIEW_PATTERNS) {
            if (pattern.matcher(normalized).find() || pattern.matcher(question).find()) {
                return true;
            }
        }
        return false;
    }

    public List<Document> retrieveOverviewChunks(UUID documentId, int maxChunks) {
        List<Document> allOrdered = fetchOrderedChunksFromDb(documentId);
        if (allOrdered.isEmpty()) {
            return List.of();
        }
        if (allOrdered.size() <= maxChunks) {
            return allOrdered;
        }

        // İlk 3 parça (kapak/giriş/içindekiler) + doküman boyunca eşit aralıklı temsilci parçalar
        List<Document> sampled = new ArrayList<>();
        int introCount = Math.min(3, maxChunks);
        for (int i = 0; i < introCount; i++) {
            sampled.add(allOrdered.get(i));
        }

        int remainingSlots = maxChunks - introCount;
        int remainingStart = introCount;
        int remainingTotal = allOrdered.size() - remainingStart;
        if (remainingSlots > 0 && remainingTotal > 0) {
            double step = (double) remainingTotal / remainingSlots;
            for (int i = 0; i < remainingSlots; i++) {
                int idx = remainingStart + Math.min((int) Math.floor(i * step), remainingTotal - 1);
                sampled.add(allOrdered.get(idx));
            }
        }
        return sampled;
    }

    public List<Document> retrieveHybridChunks(String originalQuery, String translatedQuery, UUID documentId) {
        Map<String, Document> merged = new LinkedHashMap<>();

        // 1. Orijinal sorguyla vektör araması
        for (Document doc : vectorSearch(originalQuery, documentId)) {
            putKeepingHigherScore(merged, doc);
        }

        // 2. Çevrilmiş sorguyla çapraz dilli vektör araması
        if (translatedQuery != null && !translatedQuery.isBlank()
                && !translatedQuery.equalsIgnoreCase(originalQuery.trim())) {
            for (Document doc : vectorSearch(translatedQuery, documentId)) {
                putKeepingHigherScore(merged, doc);
            }
        }

        // 3. Teknik terimler & kısaltmalar için PostgreSQL anahtar kelime araması
        List<String> keywords = extractKeywords(originalQuery + " " + (translatedQuery != null ? translatedQuery : ""));
        if (!keywords.isEmpty()) {
            for (Document doc : keywordSearch(keywords, documentId, 4)) {
                putKeepingHigherScore(merged, doc);
            }
        }

        return merged.values().stream()
                .sorted(Comparator.comparingDouble((Document d) -> d.getScore() != null ? d.getScore() : 0.0).reversed())
                .limit(ragProperties.topK())
                .toList();
    }

    private List<Document> vectorSearch(String query, UUID documentId) {
        SearchRequest.Builder builder = SearchRequest.builder()
                .query(query)
                .topK(ragProperties.topK())
                .similarityThreshold(ragProperties.similarityThreshold());

        if (documentId != null) {
            FilterExpressionBuilder fb = new FilterExpressionBuilder();
            builder.filterExpression(
                    fb.eq(PdfIngestionService.META_DOCUMENT_ID, documentId.toString()).build()
            );
        }

        List<Document> found = vectorStore.similaritySearch(builder.build());
        return found != null ? found : List.of();
    }

    private List<Document> fetchOrderedChunksFromDb(UUID documentId) {
        String sql = documentId != null
                ? """
                  SELECT id::text, content, metadata::text
                  FROM public.vector_store
                  WHERE metadata->>'document_id' = ?
                  ORDER BY COALESCE(NULLIF(metadata->>'page_number', ''), '0')::int ASC, id ASC
                  """
                : """
                  SELECT id::text, content, metadata::text
                  FROM public.vector_store
                  ORDER BY metadata->>'document_id' ASC, COALESCE(NULLIF(metadata->>'page_number', ''), '0')::int ASC, id ASC
                  """;

        try {
            return documentId != null
                    ? jdbcTemplate.query(sql, (rs, rowNum) -> mapRow(rs.getString(1), rs.getString(2), rs.getString(3), 1.0), documentId.toString())
                    : jdbcTemplate.query(sql, (rs, rowNum) -> mapRow(rs.getString(1), rs.getString(2), rs.getString(3), 1.0));
        } catch (Exception e) {
            log.warn("Özet parçaları okunurken veritabanı hatası: {}", e.getMessage());
            return List.of();
        }
    }

    private List<Document> keywordSearch(List<String> keywords, UUID documentId, int limit) {
        StringBuilder sql = new StringBuilder("SELECT id::text, content, metadata::text FROM public.vector_store WHERE ");
        List<Object> params = new ArrayList<>();

        if (documentId != null) {
            sql.append("metadata->>'document_id' = ? AND ");
            params.add(documentId.toString());
        }

        sql.append("(");
        for (int i = 0; i < keywords.size(); i++) {
            if (i > 0) {
                sql.append(" OR ");
            }
            sql.append("content ILIKE ?");
            params.add("%" + keywords.get(i) + "%");
        }
        sql.append(") LIMIT ?");
        params.add(limit);

        try {
            return jdbcTemplate.query(
                    sql.toString(),
                    (rs, rowNum) -> mapRow(rs.getString(1), rs.getString(2), rs.getString(3), 0.72),
                    params.toArray()
            );
        } catch (Exception e) {
            log.warn("Anahtar kelime araması başarısız: {}", e.getMessage());
            return List.of();
        }
    }

    private Document mapRow(String id, String content, String metadataJson, double score) {
        Map<String, Object> metadata = Map.of();
        if (metadataJson != null && !metadataJson.isBlank()) {
            try {
                metadata = objectMapper.readValue(metadataJson, new TypeReference<>() {});
            } catch (Exception ignored) {
                metadata = Map.of();
            }
        }
        return Document.builder()
                .id(id)
                .text(content != null ? content : "")
                .metadata(metadata)
                .score(score)
                .build();
    }

    private void putKeepingHigherScore(Map<String, Document> target, Document doc) {
        String key = doc.getId() != null ? doc.getId() : String.valueOf(doc.getText());
        Document existing = target.get(key);
        if (existing == null) {
            target.put(key, doc);
            return;
        }
        double existingScore = existing.getScore() != null ? existing.getScore() : 0.0;
        double newScore = doc.getScore() != null ? doc.getScore() : 0.0;
        if (newScore > existingScore) {
            target.put(key, doc);
        }
    }

    private List<String> extractKeywords(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String[] tokens = text.split("[^\\p{L}\\p{N}]+");
        Set<String> result = new LinkedHashSet<>();
        for (String raw : tokens) {
            String token = raw.trim().toLowerCase(TR_LOCALE);
            if (token.length() >= 3 && !STOP_WORDS.contains(token)) {
                result.add(token);
                if (result.size() >= 6) {
                    break;
                }
            }
        }
        return new ArrayList<>(result);
    }
}
