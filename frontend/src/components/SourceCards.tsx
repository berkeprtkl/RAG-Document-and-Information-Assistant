import { useState } from 'react';
import { ChevronDown, ChevronUp, FileText } from 'lucide-react';
import type { Translations } from '../i18n/translations';
import type { SourceReference } from '../types/api';

interface SourceCardsProps {
  sources: SourceReference[];
  t: Translations['sources'];
}

export function SourceCards({ sources, t }: SourceCardsProps) {
  const [expandedIndex, setExpandedIndex] = useState<number | null>(null);

  if (sources.length === 0) {
    return null;
  }

  return (
    <div className="mt-3 border-t border-slate-200/80 pt-2.5 dark:border-slate-700/80">
      <p className="mb-2 text-[11px] font-semibold tracking-wide text-slate-500 uppercase dark:text-slate-400">
        {t.heading(sources.length)}
      </p>
      <div className="space-y-1.5">
        {sources.map((src, idx) => {
          const isExpanded = expandedIndex === idx;
          const similarityPct =
            typeof src.score === 'number' && !Number.isNaN(src.score)
              ? Math.round(src.score * 100)
              : null;

          return (
            <div
              key={`${src.documentId}-${src.pageNumber}-${idx}`}
              className="rounded-lg border border-slate-200 bg-white text-xs dark:border-slate-700 dark:bg-slate-900"
            >
              <button
                type="button"
                onClick={() => setExpandedIndex(isExpanded ? null : idx)}
                className="flex w-full items-center gap-2 px-2.5 py-2 text-left transition hover:bg-slate-50 dark:hover:bg-slate-800/80"
              >
                <FileText className="h-3.5 w-3.5 shrink-0 text-blue-600 dark:text-blue-400" />
                <span
                  className="truncate font-medium text-slate-800 dark:text-slate-100"
                  title={src.fileName}
                >
                  {src.fileName}
                </span>
                <span className="shrink-0 rounded bg-blue-50 px-1.5 py-0.5 text-[11px] font-semibold text-blue-700 dark:bg-blue-950 dark:text-blue-300">
                  {t.page} {src.pageNumber}
                </span>
                {similarityPct !== null && (
                  <span className="ml-auto shrink-0 text-[11px] text-slate-400 dark:text-slate-500">
                    {t.match(similarityPct)}
                  </span>
                )}
                {isExpanded ? (
                  <ChevronUp className="h-3.5 w-3.5 shrink-0 text-slate-400 dark:text-slate-500" />
                ) : (
                  <ChevronDown className="h-3.5 w-3.5 shrink-0 text-slate-400 dark:text-slate-500" />
                )}
              </button>

              {isExpanded && src.snippet && (
                <div className="border-t border-slate-100 bg-slate-50/70 px-3 py-2 text-[11px] leading-relaxed text-slate-600 dark:border-slate-800 dark:bg-slate-950/60 dark:text-slate-300">
                  “{src.snippet}”
                </div>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
}
