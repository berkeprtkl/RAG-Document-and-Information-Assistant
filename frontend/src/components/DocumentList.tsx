import { useState } from 'react';
import { FileText, Layers, Loader2, Trash2 } from 'lucide-react';
import type { Translations } from '../i18n/translations';
import type { DocumentItem } from '../types/api';

interface DocumentListProps {
  documents: DocumentItem[];
  selectedDocumentId: string | null;
  t: Translations['docList'];
  onSelectDocument: (id: string | null) => void;
  onDeleteDocument: (doc: DocumentItem) => Promise<void>;
  isLoading: boolean;
}

function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

export function DocumentList({
  documents,
  selectedDocumentId,
  t,
  onSelectDocument,
  onDeleteDocument,
  isLoading,
}: DocumentListProps) {
  const [deletingId, setDeletingId] = useState<string | null>(null);

  const handleDelete = async (event: React.MouseEvent, doc: DocumentItem) => {
    event.stopPropagation();
    setDeletingId(doc.id);
    try {
      await onDeleteDocument(doc);
    } finally {
      setDeletingId(null);
    }
  };

  if (isLoading) {
    return (
      <div className="flex items-center justify-center py-8 text-sm text-slate-500 dark:text-slate-400">
        <Loader2 className="mr-2 h-4 w-4 animate-spin" />
        {t.loading}
      </div>
    );
  }

  if (documents.length === 0) {
    return (
      <div className="rounded-lg border border-slate-200 bg-slate-50 p-4 text-center text-xs text-slate-500 dark:border-slate-800 dark:bg-slate-800/40 dark:text-slate-400">
        {t.empty}
      </div>
    );
  }

  return (
    <div className="space-y-2">
      <button
        type="button"
        onClick={() => onSelectDocument(null)}
        className={`flex w-full items-center gap-2 rounded-lg border px-3 py-2 text-left text-xs font-medium transition ${
          selectedDocumentId === null
            ? 'border-blue-500 bg-blue-50 text-blue-800 dark:border-blue-500 dark:bg-blue-950/60 dark:text-blue-200'
            : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50 dark:border-slate-800 dark:bg-slate-900 dark:text-slate-300 dark:hover:bg-slate-800'
        }`}
      >
        <Layers className="h-4 w-4 shrink-0" />
        <span className="flex-1">{t.searchAll}</span>
        <span className="rounded-full bg-slate-100 px-2 py-0.5 text-[11px] text-slate-600 dark:bg-slate-800 dark:text-slate-300">
          {documents.length}
        </span>
      </button>

      <ul className="space-y-1.5">
        {documents.map((doc) => {
          const isSelected = selectedDocumentId === doc.id;
          const isDeleting = deletingId === doc.id;

          return (
            <li key={doc.id}>
              <div
                role="button"
                tabIndex={0}
                onClick={() => onSelectDocument(doc.id)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault();
                    onSelectDocument(doc.id);
                  }
                }}
                className={`group flex cursor-pointer items-start gap-2.5 rounded-lg border p-2.5 transition ${
                  isSelected
                    ? 'border-blue-500 bg-blue-50/70 dark:border-blue-500 dark:bg-blue-950/50'
                    : 'border-slate-200 bg-white hover:border-slate-300 hover:bg-slate-50 dark:border-slate-800 dark:bg-slate-900 dark:hover:border-slate-700 dark:hover:bg-slate-800/70'
                }`}
              >
                <FileText
                  className={`mt-0.5 h-4 w-4 shrink-0 ${
                    isSelected ? 'text-blue-600 dark:text-blue-400' : 'text-slate-400 dark:text-slate-500'
                  }`}
                />
                <div className="min-w-0 flex-1">
                  <p
                    className="truncate text-xs font-semibold text-slate-800 dark:text-slate-100"
                    title={doc.fileName}
                  >
                    {doc.fileName}
                  </p>
                  <p className="mt-0.5 text-[11px] text-slate-500 dark:text-slate-400">
                    {doc.pageCount} {t.pages} • {doc.chunkCount} {t.chunks} • {formatBytes(doc.fileSizeBytes)}
                  </p>
                </div>
                <button
                  type="button"
                  disabled={isDeleting}
                  onClick={(e) => void handleDelete(e, doc)}
                  title={t.deleteTooltip}
                  aria-label={`${doc.fileName} - ${t.deleteTooltip}`}
                  className="rounded p-1 text-slate-400 transition hover:bg-red-50 hover:text-red-600 disabled:opacity-50 dark:text-slate-500 dark:hover:bg-red-950/60 dark:hover:text-red-400"
                >
                  {isDeleting ? (
                    <Loader2 className="h-3.5 w-3.5 animate-spin" />
                  ) : (
                    <Trash2 className="h-3.5 w-3.5" />
                  )}
                </button>
              </div>
            </li>
          );
        })}
      </ul>
    </div>
  );
}
