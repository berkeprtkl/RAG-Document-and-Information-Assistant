import type { Language } from '../types/api';

export interface Translations {
  appTitle: string;
  appSubtitle: string;
  privacyBadge: string;
  themeLight: string;
  themeDark: string;
  uploadSectionTitle: string;
  documentsSectionTitle: string;
  fileCountSuffix: string;
  connectionErrorTitle: string;
  connectionErrorFallback: string;
  deleteSuccess: (fileName: string) => string;
  deleteErrorTitle: string;
  deleteErrorFallback: string;
  uploader: {
    unsupportedTitle: string;
    unsupportedMessage: (fileName: string) => string;
    emptyTitle: string;
    emptyMessage: string;
    tooLargeTitle: string;
    tooLargeMessage: (maxMb: number) => string;
    readyTitle: string;
    readyFallback: (fileName: string, pages: number, chunks: number) => string;
    rejectedTitle: string;
    uploadErrorTitle: string;
    unexpectedTitle: string;
    unexpectedMessage: string;
    processingTitle: string;
    processingHint: string;
    dropPrompt: string;
    dropHint: (maxMb: number) => string;
  };
  docList: {
    loading: string;
    empty: string;
    searchAll: string;
    pages: string;
    chunks: string;
    deleteTooltip: string;
  };
  chat: {
    title: string;
    scopeLabel: string;
    allDocuments: (count: number) => string;
    clearButton: string;
    emptyTitle: string;
    emptyDescription: string;
    samples: string[];
    securityWarningHeader: string;
    operationWarningHeader: string;
    groundedBadge: string;
    notFoundBadge: string;
    thinking: string;
    placeholderNoDocs: string;
    placeholderReady: string;
    sendButton: string;
    unexpectedError: string;
    languageTip: string;
  };
  sources: {
    heading: (count: number) => string;
    page: string;
    match: (pct: number) => string;
  };
  alertCloseAria: string;
}

export const TRANSLATIONS: Record<Language, Translations> = {
  tr: {
    appTitle: 'RAG Doküman ve Bilgi Asistanı',
    appSubtitle: 'Kaynak doğrulamalı, yerel çok dilli PDF soru-cevap sistemi',
    privacyBadge: '%100 Yerel Gizlilik',
    themeLight: 'Açık tema',
    themeDark: 'Koyu tema',
    uploadSectionTitle: 'PDF Dokümanı Yükle',
    documentsSectionTitle: 'Yüklü Dokümanlar',
    fileCountSuffix: 'dosya',
    connectionErrorTitle: 'Bağlantı Hatası',
    connectionErrorFallback: 'Sunucu bağlantısı kurulurken hata oluştu.',
    deleteSuccess: (fileName) => `'${fileName}' ve ilgili tüm vektör kayıtları silindi.`,
    deleteErrorTitle: 'Silme Hatası',
    deleteErrorFallback: 'Doküman silinirken hata oluştu.',
    uploader: {
      unsupportedTitle: 'Desteklenmeyen Dosya Formatı',
      unsupportedMessage: (fileName) =>
        `'${fileName}' geçerli bir PDF dosyası değil. Yalnızca .pdf uzantılı dokümanlar yüklenebilir.`,
      emptyTitle: 'Boş Dosya',
      emptyMessage: 'Seçilen PDF dosyası boş görünüyor. Lütfen içerik barındıran bir dosya seçin.',
      tooLargeTitle: 'Dosya Boyutu Sınırı Aşıldı',
      tooLargeMessage: (maxMb) => `Dosya boyutu en fazla ${maxMb} MB olabilir.`,
      readyTitle: 'Doküman Hazır',
      readyFallback: (fileName, pages, chunks) =>
        `'${fileName}' başarıyla yüklendi (${pages} sayfa, ${chunks} parça).`,
      rejectedTitle: 'Dosya Kabul Edilmedi',
      uploadErrorTitle: 'Yükleme Hatası',
      unexpectedTitle: 'Beklenmeyen Hata',
      unexpectedMessage: 'Dosya yüklenirken beklenmeyen bir hata oluştu.',
      processingTitle: 'PDF işleniyor ve vektörleştiriliyor...',
      processingHint: 'Büyük dokümanlarda bu işlem birkaç saniye sürebilir.',
      dropPrompt: 'PDF dosyasını sürükleyin veya seçin',
      dropHint: (maxMb) => `Yalnızca .pdf • Her dilde PDF • Maks. ${maxMb} MB`,
    },
    docList: {
      loading: 'Dokümanlar yükleniyor...',
      empty: 'Henüz yüklenmiş bir PDF dokümanı yok. Yukarıdan ilk dokümanınızı ekleyin.',
      searchAll: 'Tüm Dokümanlarda Ara',
      pages: 'sayfa',
      chunks: 'parça',
      deleteTooltip: 'Dokümanı ve vektörlerini sil',
    },
    chat: {
      title: 'Doküman Asistanı Sohbeti',
      scopeLabel: 'Arama kapsamı:',
      allDocuments: (count) => `Tüm Dokümanlar (${count})`,
      clearButton: 'Temizle',
      emptyTitle: 'Yüklenen PDF dokümanlarınız hakkında soru sorun',
      emptyDescription:
        'Asistan hangi dilde olursa olsun PDF dokümanlarınızı inceler, seçili dile çevirerek yalnızca dokümandaki bilgilere dayanarak kaynaklı yanıt verir.',
      samples: [
        'Bu dokümanın temel amacı nedir?',
        'Önemli tarihler veya süreler nelerdir?',
        'Ana maddeleri kısaca özetle.',
      ],
      securityWarningHeader: 'Güvenlik / İçerik Uyarısı',
      operationWarningHeader: 'İşlem Uyarısı',
      groundedBadge: 'Kaynağa Dayalı Yanıt',
      notFoundBadge: 'Dokümanda Bulunamadı',
      thinking: 'İlgili sayfalar taranıyor ve yerel model yanıt hazırlıyor...',
      placeholderNoDocs: 'Önce sol panelden bir PDF yükleyin, ardından sorunuzu yazın...',
      placeholderReady: 'Doküman hakkında sorunuzu yazın... (Göndermek için Enter)',
      sendButton: 'Gönder',
      unexpectedError: 'Yanıt alınırken beklenmeyen bir hata oluştu.',
      languageTip:
        'İpucu: En yüksek doğruluk ve verimlilik için sorunuzu mümkünse PDF dokümanının kendi dilinde sorabilirsiniz (farklı dillerde de çevirerek yanıt verilir).',
    },
    sources: {
      heading: (count) => `Kullanılan Kaynaklar (${count})`,
      page: 'Sayfa',
      match: (pct) => `%${pct} eşleşme`,
    },
    alertCloseAria: 'Bildirimi kapat',
  },
  en: {
    appTitle: 'RAG Document & Knowledge Assistant',
    appSubtitle: 'Citation-grounded, local multilingual PDF Q&A system',
    privacyBadge: '100% Local Privacy',
    themeLight: 'Light mode',
    themeDark: 'Dark mode',
    uploadSectionTitle: 'Upload PDF Document',
    documentsSectionTitle: 'Uploaded Documents',
    fileCountSuffix: 'files',
    connectionErrorTitle: 'Connection Error',
    connectionErrorFallback: 'Failed to connect to the backend server.',
    deleteSuccess: (fileName) => `'${fileName}' and all associated vector entries were deleted.`,
    deleteErrorTitle: 'Delete Error',
    deleteErrorFallback: 'Failed to delete the document.',
    uploader: {
      unsupportedTitle: 'Unsupported File Format',
      unsupportedMessage: (fileName) =>
        `'${fileName}' is not a valid PDF file. Only .pdf documents can be uploaded.`,
      emptyTitle: 'Empty File',
      emptyMessage: 'The selected PDF file appears to be empty. Please choose a valid file.',
      tooLargeTitle: 'File Size Limit Exceeded',
      tooLargeMessage: (maxMb) => `Maximum allowed file size is ${maxMb} MB.`,
      readyTitle: 'Document Ready',
      readyFallback: (fileName, pages, chunks) =>
        `'${fileName}' uploaded successfully (${pages} pages, ${chunks} chunks).`,
      rejectedTitle: 'File Rejected',
      uploadErrorTitle: 'Upload Error',
      unexpectedTitle: 'Unexpected Error',
      unexpectedMessage: 'An unexpected error occurred while uploading the file.',
      processingTitle: 'Parsing & vectorizing PDF...',
      processingHint: 'This may take a few seconds for large documents.',
      dropPrompt: 'Drag & drop a PDF or click to browse',
      dropHint: (maxMb) => `PDF only • Any language • Max ${maxMb} MB`,
    },
    docList: {
      loading: 'Loading documents...',
      empty: 'No PDF documents uploaded yet. Upload your first document above.',
      searchAll: 'Search Across All Documents',
      pages: 'pages',
      chunks: 'chunks',
      deleteTooltip: 'Delete document and vectors',
    },
    chat: {
      title: 'Document Assistant Chat',
      scopeLabel: 'Search scope:',
      allDocuments: (count) => `All Documents (${count})`,
      clearButton: 'Clear',
      emptyTitle: 'Ask questions about your uploaded PDF documents',
      emptyDescription:
        'The assistant reads PDFs in any language, translates and synthesizes the findings into English strictly from your documents, and cites exact page numbers.',
      samples: [
        'What is the main purpose of this document?',
        'What are the key dates or timelines?',
        'Briefly summarize the main points.',
      ],
      securityWarningHeader: 'Security / Content Warning',
      operationWarningHeader: 'Notice',
      groundedBadge: 'Grounded Answer',
      notFoundBadge: 'Not Found in Documents',
      thinking: 'Searching relevant pages and generating a local response...',
      placeholderNoDocs: 'Upload a PDF from the left panel first, then ask your question...',
      placeholderReady: 'Ask a question about your documents... (Press Enter to send)',
      sendButton: 'Send',
      unexpectedError: 'An unexpected error occurred while generating the answer.',
      languageTip:
        'Tip: For the highest accuracy and efficiency, ask questions in the same language as your PDF when possible (cross-lingual translation is also supported).',
    },
    sources: {
      heading: (count) => `Sources Used (${count})`,
      page: 'Page',
      match: (pct) => `${pct}% match`,
    },
    alertCloseAria: 'Dismiss notification',
  },
};
