import { useEffect, useRef, useState } from 'react';
import {
  AlertTriangle,
  Bot,
  CheckCircle2,
  Info,
  Loader2,
  Send,
  ShieldAlert,
  Sparkles,
  Trash2,
  User,
} from 'lucide-react';
import { ApiClientError, askQuestion, clearChatHistory, getChatHistory } from '../api/client';
import type { Translations } from '../i18n/translations';
import type { DocumentItem, Language, SourceReference } from '../types/api';
import { MarkdownContent } from './MarkdownContent';
import { SourceCards } from './SourceCards';

interface ChatMessage {
  id: string;
  role: 'user' | 'assistant' | 'warning';
  content: string;
  grounded?: boolean;
  sources?: SourceReference[];
  warningCode?: string;
}

interface ChatPanelProps {
  documents: DocumentItem[];
  selectedDocument: DocumentItem | null;
  language: Language;
  t: Translations['chat'];
  sourcesT: Translations['sources'];
}

const MAX_QUESTION_LENGTH = 2000;

export function ChatPanel({
  documents,
  selectedDocument,
  language,
  t,
  sourcesT,
}: ChatPanelProps) {
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [input, setInput] = useState('');
  const [isSending, setIsSending] = useState(false);
  const [isClearing, setIsClearing] = useState(false);
  const bottomRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    let active = true;
    void getChatHistory()
      .then((items) => {
        if (!active) return;
        setMessages(
          items.map((item) => ({
            id: item.id,
            role: item.role,
            content: item.content,
            grounded: item.grounded ?? undefined,
            sources: item.sources,
          }))
        );
      })
      .catch(() => {
        // Başlangıçta sunucu kapalıysa sessizce boş geçmişle devam et
      });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, isSending]);

  const handleClear = async () => {
    setIsClearing(true);
    try {
      await clearChatHistory();
      setMessages([]);
    } catch {
      setMessages([]);
    } finally {
      setIsClearing(false);
    }
  };

  const handleSend = async (customText?: string) => {
    const trimmed = (customText ?? input).trim();
    if (!trimmed || isSending) return;

    const userMsg: ChatMessage = {
      id: crypto.randomUUID(),
      role: 'user',
      content: trimmed,
    };

    setMessages((prev) => [...prev, userMsg]);
    if (!customText) {
      setInput('');
    }
    setIsSending(true);

    try {
      const response = await askQuestion({
        question: trimmed,
        documentId: selectedDocument?.id ?? null,
        language,
      });

      const assistantMsg: ChatMessage = {
        id: crypto.randomUUID(),
        role: 'assistant',
        content: response.answer,
        grounded: response.grounded,
        sources: response.sources,
      };
      setMessages((prev) => [...prev, assistantMsg]);
    } catch (error) {
      const isGuard =
        error instanceof ApiClientError &&
        (error.code === 'PROMPT_INJECTION_DETECTED' || error.code === 'INAPPROPRIATE_CONTENT');

      const warningMsg: ChatMessage = {
        id: crypto.randomUUID(),
        role: 'warning',
        content: error instanceof ApiClientError ? error.message : t.unexpectedError,
        warningCode: isGuard ? error.code : undefined,
      };
      setMessages((prev) => [...prev, warningMsg]);
    } finally {
      setIsSending(false);
    }
  };

  const handleKeyDown = (event: React.KeyboardEvent<HTMLTextAreaElement>) => {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      void handleSend();
    }
  };

  return (
    <section className="flex h-[calc(100vh-8.5rem)] min-h-[540px] flex-col rounded-xl border border-slate-200 bg-white shadow-xs dark:border-slate-800 dark:bg-slate-900">
      {/* Sohbet Başlığı */}
      <div className="flex items-center justify-between border-b border-slate-200 px-4 py-3 dark:border-slate-800">
        <div className="min-w-0">
          <h2 className="text-sm font-semibold text-slate-900 dark:text-slate-100">{t.title}</h2>
          <p className="truncate text-xs text-slate-500 dark:text-slate-400">
            {t.scopeLabel}{' '}
            <span className="font-medium text-blue-700 dark:text-blue-400">
              {selectedDocument ? selectedDocument.fileName : t.allDocuments(documents.length)}
            </span>
          </p>
        </div>

        {messages.length > 0 && (
          <button
            type="button"
            disabled={isClearing}
            onClick={() => void handleClear()}
            className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-600 transition hover:bg-slate-50 hover:text-slate-900 disabled:opacity-50 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800 dark:hover:text-white"
          >
            {isClearing ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <Trash2 className="h-3.5 w-3.5" />}
            {t.clearButton}
          </button>
        )}
      </div>

      {/* Mesaj Alanı */}
      <div className="flex-1 space-y-4 overflow-y-auto p-4">
        {messages.length === 0 ? (
          <div className="flex h-full flex-col items-center justify-center text-center">
            <div className="mb-3 rounded-full bg-blue-50 p-3.5 text-blue-600 dark:bg-blue-950 dark:text-blue-400">
              <Sparkles className="h-6 w-6" />
            </div>
            <h3 className="text-sm font-semibold text-slate-800 dark:text-slate-100">
              {t.emptyTitle}
            </h3>
            <p className="mt-1 max-w-md text-xs leading-relaxed text-slate-500 dark:text-slate-400">
              {t.emptyDescription}
            </p>

            {documents.length > 0 && (
              <div className="mt-5 flex flex-wrap justify-center gap-2">
                {t.samples.map((sample) => (
                  <button
                    key={sample}
                    type="button"
                    onClick={() => void handleSend(sample)}
                    className="rounded-full border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs text-slate-700 transition hover:border-blue-300 hover:bg-blue-50 hover:text-blue-700 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200 dark:hover:border-blue-500 dark:hover:bg-blue-950/60 dark:hover:text-blue-300"
                  >
                    {sample}
                  </button>
                ))}
              </div>
            )}
          </div>
        ) : (
          messages.map((msg) => {
            if (msg.role === 'user') {
              return (
                <div key={msg.id} className="flex items-start justify-end gap-2.5">
                  <div className="max-w-[80%] rounded-2xl rounded-tr-sm bg-blue-600 px-4 py-2.5 text-sm leading-relaxed whitespace-pre-wrap text-white shadow-xs">
                    {msg.content}
                  </div>
                  <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-slate-200 text-slate-700 dark:bg-slate-700 dark:text-slate-200">
                    <User className="h-4 w-4" />
                  </div>
                </div>
              );
            }

            if (msg.role === 'warning') {
              return (
                <div key={msg.id} className="flex items-start gap-2.5">
                  <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-amber-100 text-amber-700 dark:bg-amber-950 dark:text-amber-300">
                    <ShieldAlert className="h-4 w-4" />
                  </div>
                  <div className="max-w-[85%] rounded-2xl rounded-tl-sm border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900 dark:border-amber-900 dark:bg-amber-950/50 dark:text-amber-200">
                    <p className="mb-1 text-xs font-semibold tracking-wide text-amber-700 uppercase dark:text-amber-400">
                      {msg.warningCode ? t.securityWarningHeader : t.operationWarningHeader}
                    </p>
                    <p className="leading-relaxed">{msg.content}</p>
                  </div>
                </div>
              );
            }

            return (
              <div key={msg.id} className="flex items-start gap-2.5">
                <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-blue-100 text-blue-700 dark:bg-blue-950 dark:text-blue-400">
                  <Bot className="h-4 w-4" />
                </div>
                <div className="max-w-[85%] rounded-2xl rounded-tl-sm border border-slate-200 bg-slate-50 px-4 py-3 text-sm text-slate-800 dark:border-slate-700 dark:bg-slate-800/80 dark:text-slate-100">
                  <div className="mb-2 flex items-center gap-1.5">
                    {msg.grounded ? (
                      <span className="inline-flex items-center gap-1 rounded-full bg-emerald-100 px-2 py-0.5 text-[11px] font-medium text-emerald-800 dark:bg-emerald-950 dark:text-emerald-300">
                        <CheckCircle2 className="h-3 w-3" />
                        {t.groundedBadge}
                      </span>
                    ) : (
                      <span className="inline-flex items-center gap-1 rounded-full bg-amber-100 px-2 py-0.5 text-[11px] font-medium text-amber-800 dark:bg-amber-950 dark:text-amber-300">
                        <AlertTriangle className="h-3 w-3" />
                        {t.notFoundBadge}
                      </span>
                    )}
                  </div>

                  <MarkdownContent content={msg.content} />

                  {msg.sources && msg.sources.length > 0 && (
                    <SourceCards sources={msg.sources} t={sourcesT} />
                  )}
                </div>
              </div>
            );
          })
        )}

        {isSending && (
          <div className="flex items-start gap-2.5">
            <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-blue-100 text-blue-700 dark:bg-blue-950 dark:text-blue-400">
              <Bot className="h-4 w-4" />
            </div>
            <div className="flex items-center gap-2 rounded-2xl rounded-tl-sm border border-slate-200 bg-slate-50 px-4 py-3 text-xs text-slate-600 dark:border-slate-700 dark:bg-slate-800/80 dark:text-slate-300">
              <Loader2 className="h-4 w-4 animate-spin text-blue-600 dark:text-blue-400" />
              {t.thinking}
            </div>
          </div>
        )}

        <div ref={bottomRef} />
      </div>

      {/* Soru Giriş Alanı */}
      <div className="border-t border-slate-200 p-3 dark:border-slate-800">
        <div className="flex items-end gap-2">
          <div className="relative flex-1">
            <textarea
              rows={2}
              value={input}
              maxLength={MAX_QUESTION_LENGTH}
              onChange={(e) => setInput(e.target.value)}
              onKeyDown={handleKeyDown}
              disabled={isSending}
              placeholder={documents.length === 0 ? t.placeholderNoDocs : t.placeholderReady}
              className="w-full resize-none rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20 focus:outline-none disabled:bg-slate-50 dark:border-slate-700 dark:bg-slate-950 dark:text-slate-100 dark:placeholder:text-slate-500 dark:disabled:bg-slate-900"
            />
            <span className="pointer-events-none absolute right-2.5 bottom-1.5 text-[10px] text-slate-400 dark:text-slate-500">
              {input.length}/{MAX_QUESTION_LENGTH}
            </span>
          </div>

          <button
            type="button"
            onClick={() => void handleSend()}
            disabled={isSending || input.trim().length === 0}
            className="inline-flex h-[62px] items-center justify-center gap-1.5 rounded-xl bg-blue-600 px-4 text-sm font-medium text-white shadow-xs transition hover:bg-blue-700 disabled:cursor-not-allowed disabled:bg-slate-300 dark:disabled:bg-slate-700 dark:disabled:text-slate-400"
          >
            {isSending ? <Loader2 className="h-4 w-4 animate-spin" /> : <Send className="h-4 w-4" />}
            <span className="hidden sm:inline">{t.sendButton}</span>
          </button>
        </div>
        <p className="mt-2 flex items-center gap-1.5 text-[11px] text-slate-400 dark:text-slate-500">
          <Info className="h-3.5 w-3.5 shrink-0 text-slate-400 dark:text-slate-500" />
          <span>{t.languageTip}</span>
        </p>
      </div>
    </section>
  );
}
