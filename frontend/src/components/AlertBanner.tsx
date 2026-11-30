import { AlertCircle, AlertTriangle, CheckCircle2, Info, X } from 'lucide-react';

export type AlertVariant = 'error' | 'warning' | 'success' | 'info';

export interface AlertState {
  variant: AlertVariant;
  title?: string;
  message: string;
}

interface AlertBannerProps {
  alert: AlertState;
  closeAriaLabel?: string;
  onClose?: () => void;
}

const VARIANT_STYLES: Record<AlertVariant, { container: string; icon: typeof AlertCircle }> = {
  error: {
    container:
      'bg-red-50 border-red-200 text-red-800 dark:bg-red-950/50 dark:border-red-900 dark:text-red-200',
    icon: AlertCircle,
  },
  warning: {
    container:
      'bg-amber-50 border-amber-200 text-amber-900 dark:bg-amber-950/50 dark:border-amber-900 dark:text-amber-200',
    icon: AlertTriangle,
  },
  success: {
    container:
      'bg-emerald-50 border-emerald-200 text-emerald-800 dark:bg-emerald-950/50 dark:border-emerald-900 dark:text-emerald-200',
    icon: CheckCircle2,
  },
  info: {
    container:
      'bg-blue-50 border-blue-200 text-blue-800 dark:bg-blue-950/50 dark:border-blue-900 dark:text-blue-200',
    icon: Info,
  },
};

export function AlertBanner({ alert, closeAriaLabel = 'Close', onClose }: AlertBannerProps) {
  const { container, icon: Icon } = VARIANT_STYLES[alert.variant];

  return (
    <div
      role="alert"
      className={`flex items-start gap-2.5 rounded-lg border p-3 text-sm shadow-xs ${container}`}
    >
      <Icon className="mt-0.5 h-4 w-4 shrink-0" />
      <div className="min-w-0 flex-1">
        {alert.title && <p className="font-semibold">{alert.title}</p>}
        <p className="leading-relaxed">{alert.message}</p>
      </div>
      {onClose && (
        <button
          type="button"
          onClick={onClose}
          aria-label={closeAriaLabel}
          className="rounded p-0.5 opacity-70 transition hover:opacity-100"
        >
          <X className="h-4 w-4" />
        </button>
      )}
    </div>
  );
}
