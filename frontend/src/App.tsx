import { useCallback, useEffect, useState } from 'react';
import { BookOpenCheck, Languages, Moon, ShieldCheck, Sun } from 'lucide-react';
import { ApiClientError, deleteDocument, getHealth, listDocuments } from './api/client';
import { AlertBanner, type AlertState } from './components/AlertBanner';
import { ChatPanel } from './components/ChatPanel';
import { DocumentList } from './components/DocumentList';
import { PdfUploader } from './components/PdfUploader';
import { TRANSLATIONS } from './i18n/translations';
import type { DocumentItem, HealthStatus, Language, Theme } from './types/api';

function getInitialTheme(): Theme {
  const saved = localStorage.getItem('rag_theme');
  if (saved === 'light' || saved === 'dark') return saved;
  return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
}

function getInitialLanguage(): Language {
  const saved = localStorage.getItem('rag_lang');
  return saved === 'en' ? 'en' : 'tr';
}

export function App() {
  const [theme, setTheme] = useState<Theme>(getInitialTheme);
  const [language, setLanguage] = useState<Language>(getInitialLanguage);
  const [documents, setDocuments] = useState<DocumentItem[]>([]);
  const [selectedDocumentId, setSelectedDocumentId] = useState<string | null>(null);
  const [isLoadingDocs, setIsLoadingDocs] = useState(true);
  const [health, setHealth] = useState<HealthStatus | null>(null);
  const [alert, setAlert] = useState<AlertState | null>(null);

  const t = TRANSLATIONS[language];

  useEffect(() => {
    document.documentElement.classList.toggle('dark', theme === 'dark');
    localStorage.setItem('rag_theme', theme);
  }, [theme]);

  useEffect(() => {
    document.documentElement.lang = language;
    document.title = TRANSLATIONS[language].appTitle;
    localStorage.setItem('rag_lang', language);
  }, [language]);

  const loadInitialData = useCallback(async () => {
    setIsLoadingDocs(true);
    try {
      const [healthData, docs] = await Promise.all([getHealth(), listDocuments()]);
      setHealth(healthData);
      setDocuments(docs);
    } catch (error) {
      const fallbackT = TRANSLATIONS[getInitialLanguage()];
      const message =
        error instanceof ApiClientError ? error.message : fallbackT.connectionErrorFallback;
      setAlert({ variant: 'error', title: fallbackT.connectionErrorTitle, message });
    } finally {
      setIsLoadingDocs(false);
    }
  }, []);

  useEffect(() => {
    void loadInitialData();
  }, [loadInitialData]);

  const handleUploaded = (doc: DocumentItem) => {
    setDocuments((prev) => [doc, ...prev]);
  };

  const handleDeleteDocument = async (doc: DocumentItem) => {
    try {
      await deleteDocument(doc.id);
      setDocuments((prev) => prev.filter((item) => item.id !== doc.id));
      if (selectedDocumentId === doc.id) {
        setSelectedDocumentId(null);
      }
      setAlert({
        variant: 'info',
        message: t.deleteSuccess(doc.fileName),
      });
    } catch (error) {
      const message =
        error instanceof ApiClientError ? error.message : t.deleteErrorFallback;
      setAlert({ variant: 'error', title: t.deleteErrorTitle, message });
    }
  };

  const selectedDoc = documents.find((d) => d.id === selectedDocumentId) ?? null;

  return (
    <div className="flex min-h-screen flex-col bg-slate-50 text-slate-900 transition-colors dark:bg-slate-950 dark:text-slate-100">
      {/* Üst Bilgi Çubuğu */}
      <header className="border-b border-slate-200 bg-white dark:border-slate-800 dark:bg-slate-900">
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-3 px-4 py-3.5 sm:px-6">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-blue-600 text-white shadow-xs">
              <BookOpenCheck className="h-5 w-5" />
            </div>
            <div>
              <h1 className="text-base font-bold tracking-tight text-slate-900 dark:text-white">
                {t.appTitle}
              </h1>
              <p className="text-xs text-slate-500 dark:text-slate-400">{t.appSubtitle}</p>
            </div>
          </div>

          <div className="flex items-center gap-2">
            <span className="hidden items-center gap-1.5 rounded-full border border-emerald-200 bg-emerald-50 px-2.5 py-1 text-xs font-medium text-emerald-700 md:inline-flex dark:border-emerald-900 dark:bg-emerald-950/60 dark:text-emerald-300">
              <ShieldCheck className="h-3.5 w-3.5" />
              {t.privacyBadge}
            </span>

            {health && (
              <span className="hidden rounded-full border border-slate-200 bg-slate-100 px-2.5 py-1 text-xs font-medium text-slate-700 lg:inline-flex dark:border-slate-700 dark:bg-slate-800 dark:text-slate-300">
                {health.ai.chatModel}
              </span>
            )}

            {/* Dil Seçici (TR / EN) */}
            <div
              className="inline-flex items-center rounded-lg border border-slate-200 bg-slate-100 p-0.5 text-xs font-medium dark:border-slate-700 dark:bg-slate-800"
              role="group"
              aria-label="Language switcher"
            >
              <Languages className="mx-1.5 h-3.5 w-3.5 text-slate-500 dark:text-slate-400" />
              <button
                type="button"
                onClick={() => setLanguage('tr')}
                className={`rounded-md px-2 py-1 transition ${language === 'tr'
                  ? 'bg-white text-blue-700 shadow-xs dark:bg-slate-700 dark:text-blue-300'
                  : 'text-slate-600 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white'
                  }`}
              >
                TR
              </button>
              <button
                type="button"
                onClick={() => setLanguage('en')}
                className={`rounded-md px-2 py-1 transition ${language === 'en'
                  ? 'bg-white text-blue-700 shadow-xs dark:bg-slate-700 dark:text-blue-300'
                  : 'text-slate-600 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white'
                  }`}
              >
                EN
              </button>
            </div>

            {/* Açık / Koyu Tema Değiştirici */}
            <button
              type="button"
              onClick={() => setTheme((prev) => (prev === 'dark' ? 'light' : 'dark'))}
              title={theme === 'dark' ? t.themeLight : t.themeDark}
              aria-label={theme === 'dark' ? t.themeLight : t.themeDark}
              className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-700 transition hover:bg-slate-100 dark:border-slate-700 dark:bg-slate-800 dark:text-amber-300 dark:hover:bg-slate-700"
            >
              {theme === 'dark' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </button>
          </div>
        </div>
      </header>

      {/* Ana İçerik */}
      <main className="mx-auto grid w-full max-w-7xl flex-1 grid-cols-1 gap-6 px-4 py-6 sm:px-6 lg:grid-cols-12">
        {/* Sol Panel: Doküman Yönetimi */}
        <aside className="flex flex-col gap-4 lg:col-span-4">
          <section className="rounded-xl border border-slate-200 bg-white p-4 shadow-xs dark:border-slate-800 dark:bg-slate-900">
            <h2 className="mb-3 text-sm font-semibold text-slate-800 dark:text-slate-100">
              {t.uploadSectionTitle}
            </h2>
            <PdfUploader
              maxFileSizeMb={health?.rag.maxFileSizeMb ?? 50}
              t={t.uploader}
              onUploaded={handleUploaded}
              onFeedback={setAlert}
            />
          </section>

          {alert && (
            <AlertBanner
              alert={alert}
              closeAriaLabel={t.alertCloseAria}
              onClose={() => setAlert(null)}
            />
          )}

          <section className="flex-1 rounded-xl border border-slate-200 bg-white p-4 shadow-xs dark:border-slate-800 dark:bg-slate-900">
            <div className="mb-3 flex items-center justify-between">
              <h2 className="text-sm font-semibold text-slate-800 dark:text-slate-100">
                {t.documentsSectionTitle}
              </h2>
              <span className="text-xs text-slate-400 dark:text-slate-500">
                {documents.length} {t.fileCountSuffix}
              </span>
            </div>
            <DocumentList
              documents={documents}
              selectedDocumentId={selectedDocumentId}
              t={t.docList}
              onSelectDocument={setSelectedDocumentId}
              onDeleteDocument={handleDeleteDocument}
              isLoading={isLoadingDocs}
            />
          </section>
        </aside>

        {/* Sağ Panel: Sohbet ve Kaynak Referansları */}
        <div className="lg:col-span-8">
          <ChatPanel
            documents={documents}
            selectedDocument={selectedDoc}
            language={language}
            t={t.chat}
            sourcesT={t.sources}
          />
        </div>
      </main>
    </div>
  );
}

export default App;
