package com.ragassistant.validation;

import com.ragassistant.config.RagProperties;
import com.ragassistant.exception.DocumentValidationException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

@Component
public class PdfFileValidator {

    private static final byte[] PDF_MAGIC_BYTES = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "application/pdf",
            "application/x-pdf",
            "application/octet-stream"
    );

    private final long maxFileSizeBytes;
    private final int maxFileSizeMb;

    public PdfFileValidator(RagProperties ragProperties) {
        this.maxFileSizeMb = ragProperties.maxFileSizeMb();
        this.maxFileSizeBytes = (long) ragProperties.maxFileSizeMb() * 1024L * 1024L;
    }

    public ValidatedPdf validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new DocumentValidationException(
                    "EMPTY_FILE",
                    "Yüklenen dosya boş. Lütfen geçerli bir PDF dosyası seçin.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (file.getSize() > maxFileSizeBytes) {
            throw new DocumentValidationException(
                    "FILE_TOO_LARGE",
                    "Dosya boyutu izin verilen sınırı aşıyor (en fazla " + maxFileSizeMb + " MB).",
                    HttpStatus.PAYLOAD_TOO_LARGE
            );
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new DocumentValidationException(
                    "UNSUPPORTED_FORMAT",
                    "Desteklenmeyen dosya formatı. Yalnızca PDF (.pdf) dosyaları yüklenebilir.",
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE
            );
        }

        String contentType = file.getContentType();
        if (contentType != null && !contentType.isBlank()
                && !ALLOWED_MIME_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new DocumentValidationException(
                    "UNSUPPORTED_MEDIA_TYPE",
                    "Desteklenmeyen içerik türü (" + contentType + "). Yalnızca PDF dosyaları kabul edilir.",
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE
            );
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new DocumentValidationException(
                    "FILE_READ_ERROR",
                    "Dosya okunamadı. Lütfen dosyanın sağlam olduğundan emin olup tekrar deneyin.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (!hasPdfMagicHeader(bytes)) {
            throw new DocumentValidationException(
                    "INVALID_PDF_SIGNATURE",
                    "Dosya uzantısı .pdf olsa da geçerli bir PDF içeriğine sahip değil.",
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE
            );
        }

        int pageCount = verifyPdfStructure(bytes);
        return new ValidatedPdf(sanitizeFileName(originalFilename), bytes, pageCount);
    }

    private boolean hasPdfMagicHeader(byte[] bytes) {
        if (bytes.length < PDF_MAGIC_BYTES.length) {
            return false;
        }
        for (int i = 0; i < PDF_MAGIC_BYTES.length; i++) {
            if (bytes[i] != PDF_MAGIC_BYTES[i]) {
                return false;
            }
        }
        return true;
    }

    private int verifyPdfStructure(byte[] bytes) {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            if (document.isEncrypted()) {
                throw new DocumentValidationException(
                        "ENCRYPTED_PDF",
                        "Şifreli veya parola korumalı PDF dosyaları işlenemez. Lütfen korumasız bir PDF yükleyin.",
                        HttpStatus.UNPROCESSABLE_ENTITY
                );
            }
            int pages = document.getNumberOfPages();
            if (pages <= 0) {
                throw new DocumentValidationException(
                        "EMPTY_PDF",
                        "PDF dosyası hiç sayfa içermiyor.",
                        HttpStatus.UNPROCESSABLE_ENTITY
                );
            }
            return pages;
        } catch (InvalidPasswordException e) {
            throw new DocumentValidationException(
                    "ENCRYPTED_PDF",
                    "Parola korumalı PDF dosyaları işlenemez. Lütfen şifresiz bir PDF yükleyin.",
                    HttpStatus.UNPROCESSABLE_ENTITY
            );
        } catch (DocumentValidationException e) {
            throw e;
        } catch (IOException e) {
            throw new DocumentValidationException(
                    "CORRUPTED_PDF",
                    "PDF dosyası bozuk veya okunamıyor. Lütfen geçerli bir PDF dosyası yükleyin.",
                    HttpStatus.UNPROCESSABLE_ENTITY
            );
        }
    }

    private String sanitizeFileName(String originalFilename) {
        String normalized = originalFilename.replace("\\", "/");
        int lastSlash = normalized.lastIndexOf('/');
        String baseName = lastSlash >= 0 ? normalized.substring(lastSlash + 1) : normalized;
        return baseName.isBlank() ? "document.pdf" : baseName.trim();
    }

    public record ValidatedPdf(String fileName, byte[] bytes, int pageCount) {
    }
}
