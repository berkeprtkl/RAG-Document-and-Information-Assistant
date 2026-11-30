package com.ragassistant.validation;

import com.ragassistant.config.RagProperties;
import com.ragassistant.exception.DocumentValidationException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PdfFileValidatorTest {

    private PdfFileValidator validator;

    @BeforeEach
    void setUp() {
        validator = new PdfFileValidator(new RagProperties(0.55, 5, 10));
    }

    @Test
    void shouldRejectEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", "bos.pdf", "application/pdf", new byte[0]);

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(DocumentValidationException.class)
                .satisfies(ex -> {
                    DocumentValidationException dve = (DocumentValidationException) ex;
                    assertThat(dve.getCode()).isEqualTo("EMPTY_FILE");
                    assertThat(dve.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                });
    }

    @Test
    void shouldRejectUnsupportedFileExtension() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "notlar.txt", "text/plain", "merhaba".getBytes(StandardCharsets.UTF_8)
        );

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(DocumentValidationException.class)
                .satisfies(ex -> {
                    DocumentValidationException dve = (DocumentValidationException) ex;
                    assertThat(dve.getCode()).isEqualTo("UNSUPPORTED_FORMAT");
                    assertThat(dve.getStatus()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
                });
    }

    @Test
    void shouldRejectFakePdfWithInvalidMagicBytes() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "sahte.pdf", "application/pdf", "bu bir pdf degil".getBytes(StandardCharsets.UTF_8)
        );

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(DocumentValidationException.class)
                .satisfies(ex -> {
                    DocumentValidationException dve = (DocumentValidationException) ex;
                    assertThat(dve.getCode()).isEqualTo("INVALID_PDF_SIGNATURE");
                    assertThat(dve.getStatus()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
                });
    }

    @Test
    void shouldRejectCorruptedPdf() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "bozuk.pdf", "application/pdf", "%PDF-1.7 bozuk icerik".getBytes(StandardCharsets.UTF_8)
        );

        assertThatThrownBy(() -> validator.validate(file))
                .isInstanceOf(DocumentValidationException.class)
                .satisfies(ex -> {
                    DocumentValidationException dve = (DocumentValidationException) ex;
                    assertThat(dve.getCode()).isEqualTo("CORRUPTED_PDF");
                    assertThat(dve.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
                });
    }

    @Test
    void shouldAcceptValidPdf() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (PDDocument doc = new PDDocument()) {
            doc.addPage(new PDPage());
            doc.addPage(new PDPage());
            doc.save(out);
        }

        MockMultipartFile file = new MockMultipartFile(
                "file", "rapor.pdf", "application/pdf", out.toByteArray()
        );

        PdfFileValidator.ValidatedPdf result = validator.validate(file);

        assertThat(result.fileName()).isEqualTo("rapor.pdf");
        assertThat(result.pageCount()).isEqualTo(2);
    }
}
