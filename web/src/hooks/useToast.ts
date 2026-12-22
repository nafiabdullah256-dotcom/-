import { useCallback, useEffect, useRef, useState } from 'react';

export interface ToastItem {
  id: number;
  message: string;
  tone?: 'info' | 'success' | 'warning' | 'error';
  actionLabel?: string;
  onAction?: () => void;
}

export function useToast() {
  const [toast, setToast] = useState<ToastItem | null>(null);
  const timerRef = useRef<number | null>(null);
  const seqRef = useRef(0);

  const dismissToast = useCallback(() => {
    if (timerRef.current !== null) {
      window.clearTimeout(timerRef.current);
      timerRef.current = null;
    }
    setToast(null);
  }, []);

  const showToast = useCallback(
    (
      message: string,
      options?: {
        tone?: ToastItem['tone'];
        actionLabel?: string;
        onAction?: () => void;
        durationMs?: number;
      }
    ) => {
      if (timerRef.current !== null) {
        window.clearTimeout(timerRef.current);
      }
      seqRef.current += 1;
      setToast({
        id: seqRef.current,
        message,
        tone: options?.tone ?? 'info',
        actionLabel: options?.actionLabel,
        onAction: options?.onAction,
      });
      const duration = options?.durationMs ?? (options?.onAction ? 6000 : 3500);
      timerRef.current = window.setTimeout(() => {
        timerRef.current = null;
        setToast(null);
      }, duration);
    },
    []
  );

  useEffect(() => () => dismissToast(), [dismissToast]);

  return { toast, showToast, dismissToast };
}
