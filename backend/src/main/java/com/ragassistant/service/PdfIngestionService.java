package com.ragassistant.service;

import com.ragassistant.exception.DocumentNotFoundException;
import com.ragassistant.exception.DocumentValidationException;
import com.ragassistant.model.DocumentResponse;
import com.ragassistant.model.UploadedDocument;
import com.ragassistant.repository.UploadedDocumentRepository;
import com.ragassistant.validation.PdfFileValidator;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PdfIngestionService {

    private static final Logger log = LoggerFactory.getLogger(PdfIngestionService.class);

    public static final String META_DOCUMENT_ID = "document_id";
    public static final String META_FILE_NAME = "file_name";
    public static final String META_PAGE_NUMBER = "page_number";

    private final PdfFileValidator pdfFileValidator;
    private final VectorStore vectorStore;
    private final UploadedDocumentRepository documentRepository;
    private final JdbcTemplate jdbcTemplate;
    private final TokenTextSplitter textSplitter;

    public PdfIngestionService(
            PdfFileValidator pdfFileValidator,
            VectorStore vectorStore,
            UploadedDocumentRepository documentRepository,
            JdbcTemplate jdbcTemplate
    ) {
        this.pdfFileValidator = pdfFileValidator;
        this.vectorStore = vectorStore;
        this.documentRepository = documentRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.textSplitter = TokenTextSplitter.builder()
                .withChunkSize(500)
                .withMinChunkSizeChars(100)
                .withMinChunkLengthToEmbed(20)
                .withMaxNumChunks(10000)
                .withKeepSeparator(true)
                .build();
    }

    public DocumentResponse ingest(MultipartFile file) {
        PdfFileValidator.ValidatedPdf validated = pdfFileValidator.validate(file);
        UUID documentId = UUID.randomUUID();

        List<Document> pageDocuments = extractPageDocuments(documentId, validated);
        if (pageDocuments.isEmpty()) {
            throw new DocumentValidationException(
                    "NO_EXTRACTABLE_TEXT",
                    "PDF dosyasında okunabilir metin bulunamadı. Yalnızca taranmış görsel içeren PDF'ler şu an desteklenmemektedir.",
                    HttpStatus.UNPROCESSABLE_ENTITY
            );
        }

        List<Document> chunks = textSplitter.apply(pageDocuments);
        if (chunks.isEmpty()) {
            throw new DocumentValidationException(
                    "NO_EXTRACTABLE_TEXT",
                    "PDF içeriği anlamlı metin parçalarına bölünemedi. Lütfen metin içeren geçerli bir PDF yükleyin.",
                    HttpStatus.UNPROCESSABLE_ENTITY
            );
        }

        log.info("Doküman vektörleştiriliyor: {} ({} sayfa, {} parça)",
                validated.fileName(), validated.pageCount(), chunks.size());

        final int batchSize = 32;
        for (int i = 0; i < chunks.size(); i += batchSize) {
            int end = Math.min(i + batchSize, chunks.size());
            vectorStore.add(chunks.subList(i, end));
        }

        UploadedDocument entity = new UploadedDocument(
                documentId,
                validated.fileName(),
                validated.bytes().length,
                validated.pageCount(),
                chunks.size(),
                Instant.now()
        );
        documentRepository.save(entity);

        String successMessage = String.format(
                "'%s' başarıyla yüklendi (%d sayfa, %d metin parçası indekslendi).",
                validated.fileName(), validated.pageCount(), chunks.size()
        );
        return DocumentResponse.from(entity, successMessage);
    }

    public List<DocumentResponse> listDocuments() {
        return documentRepository.findAllByOrderByUploadedAtDesc()
                .stream()
                .map(DocumentResponse::from)
                .toList();
    }

    @Transactional
    public void deleteDocument(UUID documentId) {
        UploadedDocument entity = documentRepository.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException(documentId));

        int deletedVectors = jdbcTemplate.update(
                "DELETE FROM public.vector_store WHERE metadata->>'document_id' = ?",
                documentId.toString()
        );
        documentRepository.delete(entity);

        log.info("Doküman silindi: {} (id={}, silinen vektör sayısı={})",
                entity.getFileName(), documentId, deletedVectors);
    }

    private List<Document> extractPageDocuments(UUID documentId, PdfFileValidator.ValidatedPdf validated) {
        List<Document> pageDocs = new ArrayList<>();
        try (PDDocument pdf = Loader.loadPDF(validated.bytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            int totalPages = pdf.getNumberOfPages();

            for (int page = 1; page <= totalPages; page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                String text = stripper.getText(pdf);
                if (text == null || text.isBlank()) {
                    continue;
                }

                Map<String, Object> metadata = new HashMap<>();
                metadata.put(META_DOCUMENT_ID, documentId.toString());
                metadata.put(META_FILE_NAME, validated.fileName());
                metadata.put(META_PAGE_NUMBER, page);

                pageDocs.add(new Document(text.trim(), metadata));
            }
        } catch (IOException e) {
            throw new DocumentValidationException(
                    "PDF_PARSE_ERROR",
                    "PDF metni çıkarılırken hata oluştu. Dosya bozuk olabilir.",
                    HttpStatus.UNPROCESSABLE_ENTITY
            );
        }
        return pageDocs;
    }
}
