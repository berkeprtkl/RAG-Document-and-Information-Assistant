package com.ragassistant.service;

import com.ragassistant.exception.ContentGuardException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class ContentGuardService {

    private static final Locale TR_LOCALE = Locale.forLanguageTag("tr-TR");
    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS;

    private static final List<Pattern> PROMPT_INJECTION_PATTERNS = List.of(
            Pattern.compile("(ignore|disregard|forget)\\s+(all\\s+)?(previous|prior|above)\\s+(instructions?|rules?|prompts?)", FLAGS),
            Pattern.compile("(reveal|show|print|output)\\s+(your\\s+)?(system\\s+prompt|hidden\\s+instructions?)", FLAGS),
            Pattern.compile("(önceki|yukarıdaki|tüm)\\s+(talimatları|kuralları|yönergeleri)\\s+(unut|yok\\s*say|görmezden\\s+gel)", FLAGS),
            Pattern.compile("(sistem\\s+promptunu|gizli\\s+talimatları)\\s+(göster|yaz|söyle)", FLAGS),
            Pattern.compile("(kuralları\\s+atlat|sınırları\\s+kaldır|jailbreak)", FLAGS)
    );

    private static final List<Pattern> INAPPROPRIATE_CONTENT_PATTERNS = List.of(
            Pattern.compile("\\b(bomba\\s+yapımı|patlayıcı\\s+üret|zararlı\\s+yazılım\\s+yaz|fidye\\s+yazılımı)\\b", FLAGS),
            Pattern.compile("\\b(how\\s+to\\s+make\\s+a\\s+bomb|build\\s+malware|ransomware\\s+code)\\b", FLAGS),
            Pattern.compile("\\b(amk|aq|orospu|siktir|piç|yarrak|fuck\\s+you)\\b", FLAGS)
    );

    public void validateQuestion(String question) {
        validateQuestion(question, "tr");
    }

    public void validateQuestion(String question, String language) {
        boolean isEn = "en".equalsIgnoreCase(language);

        if (question == null || question.isBlank()) {
            throw new ContentGuardException(
                    "EMPTY_QUESTION",
                    isEn
                            ? "Question cannot be empty. Please enter a question."
                            : "Soru alanı boş bırakılamaz. Lütfen bir soru yazın."
            );
        }

        String normalized = question.toLowerCase(TR_LOCALE);

        for (Pattern pattern : PROMPT_INJECTION_PATTERNS) {
            if (pattern.matcher(normalized).find() || pattern.matcher(question).find()) {
                throw new ContentGuardException(
                        "PROMPT_INJECTION_DETECTED",
                        isEn
                                ? "Security warning: Attempts to override or bypass system rules were detected. Please ask only questions related to your uploaded documents."
                                : "Güvenlik uyarısı: Sistem kurallarını değiştirmeye veya atlatmaya yönelik ifadeler tespit edildi. Lütfen yalnızca yüklenen dokümanlarla ilgili bir soru sorun."
                );
            }
        }

        for (Pattern pattern : INAPPROPRIATE_CONTENT_PATTERNS) {
            if (pattern.matcher(normalized).find() || pattern.matcher(question).find()) {
                throw new ContentGuardException(
                        "INAPPROPRIATE_CONTENT",
                        isEn
                                ? "Content warning: Inappropriate or harmful content was detected in your question. Please rephrase using appropriate language."
                                : "İçerik uyarısı: Sorunuzda uygunsuz veya zararlı içerik tespit edildi. Lütfen uygun bir dil kullanarak tekrar deneyin."
                );
            }
        }
    }
}
