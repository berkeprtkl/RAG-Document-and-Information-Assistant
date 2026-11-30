import { useRef, useState } from 'react';
import { FileUp, Loader2 } from 'lucide-react';
import { ApiClientError, uploadDocument } from '../api/client';
import type { Translations } from '../i18n/translations';
import type { DocumentItem } from '../types/api';
import type { AlertState } from './AlertBanner';

interface PdfUploaderProps {
  maxFileSizeMb: number;
  t: Translations['uploader'];
  onUploaded: (doc: DocumentItem) => void;
  onFeedback: (alert: AlertState) => void;
}

export function PdfUploader({ maxFileSizeMb, t, onUploaded, onFeedback }: PdfUploaderProps) {
  const inputRef = useRef<HTMLInputElement | null>(null);
  const [isDragging, setIsDragging] = useState(false);
  const [isUploading, setIsUploading] = useState(false);

  const processFile = async (file: File) => {
    const lowerName = file.name.toLowerCase();
    if (!lowerName.endsWith('.pdf')) {
      onFeedback({
        variant: 'warning',
        title: t.unsupportedTitle,
        message: t.unsupportedMessage(file.name),
      });
      return;
    }

    if (file.size === 0) {
      onFeedback({
        variant: 'warning',
        title: t.emptyTitle,
        message: t.emptyMessage,
      });
      return;
    }

    const maxBytes = maxFileSizeMb * 1024 * 1024;
    if (file.size > maxBytes) {
      onFeedback({
        variant: 'warning',
        title: t.tooLargeTitle,
        message: t.tooLargeMessage(maxFileSizeMb),
      });
      return;
    }

    setIsUploading(true);
    try {
      const uploaded = await uploadDocument(file);
      onUploaded(uploaded);
      onFeedback({
        variant: 'success',
        title: t.readyTitle,
        message: t.readyFallback(uploaded.fileName, uploaded.pageCount, uploaded.chunkCount),
      });
    } catch (error) {
      if (error instanceof ApiClientError) {
        const isClientValidation =
          error.status === 400 || error.status === 413 || error.status === 415 || error.status === 422;
        onFeedback({
          variant: isClientValidation ? 'warning' : 'error',
          title: isClientValidation ? t.rejectedTitle : t.uploadErrorTitle,
          message: error.message,
        });
      } else {
        onFeedback({
          variant: 'error',
          title: t.unexpectedTitle,
          message: t.unexpectedMessage,
        });
      }
    } finally {
      setIsUploading(false);
      if (inputRef.current) {
        inputRef.current.value = '';
      }
    }
  };

  const handleFileChange = (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    if (file) {
      void processFile(file);
    }
  };

  const handleDrop = (event: React.DragEvent<HTMLDivElement>) => {
    event.preventDefault();
    setIsDragging(false);
    if (isUploading) return;

    const file = event.dataTransfer.files?.[0];
    if (file) {
      void processFile(file);
    }
  };

  return (
    <div
      onDragOver={(e) => {
        e.preventDefault();
        if (!isUploading) setIsDragging(true);
      }}
      onDragLeave={() => setIsDragging(false)}
      onDrop={handleDrop}
      onClick={() => !isUploading && inputRef.current?.click()}
      role="button"
      tabIndex={0}
      onKeyDown={(e) => {
        if ((e.key === 'Enter' || e.key === ' ') && !isUploading) {
          e.preventDefault();
          inputRef.current?.click();
        }
      }}
      className={`group flex cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed p-5 text-center transition ${
        isUploading
          ? 'cursor-wait border-blue-300 bg-blue-50/60 dark:border-blue-700 dark:bg-blue-950/30'
          : isDragging
            ? 'border-blue-500 bg-blue-50 dark:border-blue-400 dark:bg-blue-950/40'
            : 'border-slate-300 bg-white hover:border-blue-400 hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-900 dark:hover:border-blue-500 dark:hover:bg-slate-800/70'
      }`}
    >
      <input
        ref={inputRef}
        type="file"
        accept=".pdf,application/pdf"
        onChange={handleFileChange}
        className="hidden"
        disabled={isUploading}
      />

      {isUploading ? (
        <>
          <Loader2 className="mb-2 h-7 w-7 animate-spin text-blue-600 dark:text-blue-400" />
          <p className="text-sm font-medium text-blue-800 dark:text-blue-300">{t.processingTitle}</p>
          <p className="mt-1 text-xs text-blue-600 dark:text-blue-400">{t.processingHint}</p>
        </>
      ) : (
        <>
          <div className="mb-2 rounded-full bg-blue-50 p-2.5 text-blue-600 transition group-hover:bg-blue-100 dark:bg-blue-950 dark:text-blue-400 dark:group-hover:bg-blue-900/70">
            <FileUp className="h-5 w-5" />
          </div>
          <p className="text-sm font-medium text-slate-800 dark:text-slate-100">{t.dropPrompt}</p>
          <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">
            {t.dropHint(maxFileSizeMb)}
          </p>
        </>
      )}
    </div>
  );
}
