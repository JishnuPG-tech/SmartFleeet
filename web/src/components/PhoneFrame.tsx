import React, { ReactNode } from 'react';
import { Bell, WifiOff } from 'lucide-react';
import { NotificationItem, Language } from '../types';
import { translate } from '../i18n/translations';

interface PhoneFrameProps {
  children: ReactNode;
  theme?: 'light' | 'dark' | 'system';
  isLargeText?: boolean;
  isOffline?: boolean;
  pendingUpdatesCount?: number;
  activeNotification?: NotificationItem | null;
  onDismissNotification?: () => void;
  onOpenNotification?: (notif: NotificationItem) => void;
  toastMessage?: string | null;
  bottomSheet?: {
    isOpen: boolean;
    title: string;
    content: ReactNode;
    onClose: () => void;
  } | null;
  dialog?: {
    isOpen: boolean;
    title: string;
    description: string;
    confirmText: string;
    isDestructive?: boolean;
    onConfirm: () => void;
    onCancel: () => void;
  } | null;
  lang?: Language;
}

export const PhoneFrame: React.FC<PhoneFrameProps> = ({
  children,
  theme = 'light',
  isLargeText = false,
  isOffline = false,
  pendingUpdatesCount = 0,
  activeNotification,
  onDismissNotification,
  onOpenNotification,
  toastMessage,
  bottomSheet,
  dialog,
  lang = 'en',
}) => {
  const isDark =
    theme === 'dark' ||
    (theme === 'system' &&
      typeof window !== 'undefined' &&
      window.matchMedia('(prefers-color-scheme: dark)').matches);

  const currentTime = new Date().toLocaleTimeString([], {
    hour: 'numeric',
    minute: '2-digit',
  });

  return (
    <div
      className={`phone-frame ${isDark ? 'dark' : ''} ${
        isLargeText ? 'large-text' : ''
      }`}
    >
      {/* Android Native Status Bar */}
      <div className="h-[30px] flex-none flex justify-between items-center px-6 pt-1.5 text-xs font-semibold select-none z-10">
        <span>{currentTime}</span>
        <div className="flex items-center gap-1.5">
          <span className="text-[10px] tracking-tight">5G</span>
          <span className="inline-block w-4 h-2.5 border border-current rounded-xs relative">
            <span className="absolute inset-0.5 bg-current rounded-xs"></span>
          </span>
        </div>
      </div>

      {/* Offline Alert Strip */}
      {isOffline && (
        <div className="flex items-center gap-2 bg-[var(--ambers)] text-[var(--amber)] text-xs font-semibold px-4 py-2 flex-none anim-fade z-20">
          <WifiOff className="w-4 h-4 flex-none" />
          <span>
            {translate(lang, 'No network')}
            {pendingUpdatesCount > 0 &&
              ` · ${pendingUpdatesCount} update${
                pendingUpdatesCount > 1 ? 's' : ''
              } waiting`}
          </span>
        </div>
      )}

      {/* Interactive Screen Content Area */}
      <div className="flex-1 relative overflow-hidden flex flex-col min-h-0 bg-[var(--bg)]">
        {children}

        {/* In-App Push Notification Dropdown */}
        {activeNotification && (
          <div
            onClick={() => {
              if (onOpenNotification) onOpenNotification(activeNotification);
            }}
            className="absolute top-2 left-2.5 right-2.5 z-40 bg-[var(--surf)] rounded-2xl p-3 flex gap-3 items-center shadow-xl border border-[var(--dv)] cursor-pointer anim-drop-down"
            role="alert"
          >
            <div className="w-9 h-9 rounded-xl bg-[var(--acs)] text-[var(--ac)] grid place-items-center flex-none">
              <Bell className="w-5 h-5" />
            </div>
            <div className="min-w-0 flex-1">
              <b className="block text-sm font-semibold truncate">
                {activeNotification.title}
              </b>
              <small className="text-[var(--tx2)] text-xs block truncate">
                {activeNotification.body}
              </small>
            </div>
          </div>
        )}

        {/* Toast / Snackbar Alert */}
        {toastMessage && (
          <div
            className="absolute left-4 right-4 bottom-20 z-30 bg-[var(--tx)] text-[var(--bg)] px-4 py-3 rounded-xl font-medium text-sm text-center shadow-lg anim-fade"
            role="status"
          >
            {toastMessage}
          </div>
        )}

        {/* Bottom Sheet Scrim & Drawer */}
        {bottomSheet && bottomSheet.isOpen && (
          <div
            className="absolute inset-0 bg-black/45 z-40 flex items-end anim-fade"
            onClick={bottomSheet.onClose}
          >
            <div
              className="w-full bg-[var(--surf)] rounded-t-[26px] p-4 pb-6 flex flex-col gap-3 max-h-[85%] overflow-y-auto anim-slide-up"
              onClick={(e) => e.stopPropagation()}
              role="dialog"
              aria-label={bottomSheet.title}
            >
              <div className="w-10 h-1 rounded-full bg-[var(--dv)] mx-auto mb-1"></div>
              <h3 className="text-lg font-bold">{bottomSheet.title}</h3>
              {bottomSheet.content}
            </div>
          </div>
        )}

        {/* Confirmation Alert Dialog */}
        {dialog && dialog.isOpen && (
          <div
            className="absolute inset-0 bg-black/45 z-50 flex items-center p-6 anim-fade"
            onClick={dialog.onCancel}
          >
            <div
              className="w-full bg-[var(--surf)] rounded-2xl p-5 flex flex-col gap-3 shadow-2xl anim-fade"
              onClick={(e) => e.stopPropagation()}
              role="alertdialog"
            >
              <h3 className="text-lg font-bold">{dialog.title}</h3>
              <p className="text-[var(--tx2)] text-sm leading-relaxed">
                {dialog.description}
              </p>
              <div className="grid grid-cols-2 gap-2 mt-2">
                <button
                  type="button"
                  onClick={dialog.onCancel}
                  className="h-11 rounded-xl bg-[var(--acs)] text-[var(--ac)] font-semibold text-sm hover:opacity-90 active:scale-95 transition-transform"
                >
                  {translate(lang, 'Cancel')}
                </button>
                <button
                  type="button"
                  onClick={dialog.onConfirm}
                  className={`h-11 rounded-xl font-semibold text-sm active:scale-95 transition-transform ${
                    dialog.isDestructive
                      ? 'bg-[var(--ers)] text-[var(--er)]'
                      : 'bg-[var(--ac)] text-white'
                  }`}
                >
                  {dialog.confirmText}
                </button>
              </div>
            </div>
          </div>
        )}
      </div>

      {/* Android Gesture Bar */}
      <div className="h-[18px] flex-none grid place-items-center bg-[var(--bg)]">
        <i className="w-28 h-1 rounded-full bg-[var(--tx)] opacity-40"></i>
      </div>
    </div>
  );
};
