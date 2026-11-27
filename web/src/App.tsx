import React, { useState } from 'react';
import {
  Truck,
  Smartphone,
  LayoutDashboard,
  Globe,
  Moon,
  Sun,
  Shield,
  Layers,
  Sparkles,
} from 'lucide-react';
import { ThemeMode, Language, NotificationItem } from './types';
import { PhoneFrame } from './components/PhoneFrame';
import { DriverApp } from './components/DriverApp';
import { AdminApp } from './components/AdminApp';
import { ReceiverSmsSimulator } from './components/ReceiverSmsSimulator';
import { DesktopDispatchDashboard } from './components/DesktopDispatchDashboard';
import { useVahanStore } from './services/store';

export const App: React.FC = () => {
  const store = useVahanStore();

  // View Mode: 'dual' | 'driver' | 'admin' | 'dashboard'
  const [viewMode, setViewMode] = useState<'dual' | 'driver' | 'admin' | 'dashboard'>('dual');

  // Shared Global App Settings - DEFAULT TO ENGLISH as requested
  const [driverLang, setDriverLang] = useState<Language>('en');
  const [adminLang, setAdminLang] = useState<Language>('en');
  const [theme, setTheme] = useState<ThemeMode>('light');
  const [isLargeText, setIsLargeText] = useState(false);
  const [isSoundEnabled, setIsSoundEnabled] = useState(true);

  // Overlay / Toast States for Driver Phone
  const [driverToast, setDriverToast] = useState<string | null>(null);
  const [driverBottomSheet, setDriverBottomSheet] = useState<{
    isOpen: boolean;
    title: string;
    content: React.ReactNode;
    onClose: () => void;
  } | null>(null);
  const [driverDialog, setDriverDialog] = useState<{
    isOpen: boolean;
    title: string;
    description: string;
    confirmText: string;
    isDestructive?: boolean;
    onConfirm: () => void;
    onCancel: () => void;
  } | null>(null);

  // Overlay / Toast States for Admin Phone
  const [adminToast, setAdminToast] = useState<string | null>(null);
  const [adminBottomSheet, setAdminBottomSheet] = useState<{
    isOpen: boolean;
    title: string;
    content: React.ReactNode;
    onClose: () => void;
  } | null>(null);
  const [adminDialog, setAdminDialog] = useState<{
    isOpen: boolean;
    title: string;
    description: string;
    confirmText: string;
    isDestructive?: boolean;
    onConfirm: () => void;
    onCancel: () => void;
  } | null>(null);

  const showDriverToast = (msg: string) => {
    setDriverToast(msg);
    setTimeout(() => setDriverToast(null), 2800);
  };

  const showAdminToast = (msg: string) => {
    setAdminToast(msg);
    setTimeout(() => setAdminToast(null), 2800);
  };

  const isDark =
    theme === 'dark' ||
    (theme === 'system' &&
      typeof window !== 'undefined' &&
      window.matchMedia('(prefers-color-scheme: dark)').matches);

  return (
    <div className={`min-h-screen flex flex-col ${isDark ? 'dark bg-[#161815] text-[#EDEDE8]' : 'bg-[#E7E3DA] text-[#242522]'}`}>
      {/* Top Application Navigation Bar */}
      <header className="flex items-center justify-between gap-4 px-5 py-3 border-b border-black/10 bg-[var(--surf)]/80 backdrop-blur-md sticky top-0 z-50">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-[var(--ac)] text-white grid place-items-center shadow-sm">
            <Truck className="w-6 h-6" />
          </div>
          <div>
            <h1 className="text-lg font-extrabold tracking-tight flex items-center gap-2">
              Vahan <span className="text-xs font-semibold px-2 py-0.5 rounded-full bg-[var(--acs)] text-[var(--ac)]">Kerala Fleet</span>
            </h1>
            <p className="text-[11px] text-[var(--tx2)] -mt-0.5 hidden sm:block">
              Commercial Lorry Dispatch & Live Telematics System
            </p>
          </div>
        </div>

        {/* Global Controls & View Switcher */}
        <div className="flex items-center gap-3">
          {/* Quick Language Toggle */}
          <button
            type="button"
            onClick={() => {
              const next = driverLang === 'en' ? 'ml' : 'en';
              setDriverLang(next);
              setAdminLang(next);
              showAdminToast(`Language changed to ${next === 'ml' ? 'മലയാളം' : 'English'}`);
            }}
            className="hidden md:flex items-center gap-1.5 px-3 py-1.5 rounded-xl border border-[var(--dv)] bg-[var(--surf)] text-xs font-bold hover:bg-[var(--dv)]/40 transition-colors"
            title="Toggle Language"
          >
            <Globe className="w-3.5 h-3.5 text-[var(--ac)]" />
            <span>{driverLang === 'en' ? 'English' : 'മലയാളം'}</span>
          </button>

          {/* View Switcher Chips */}
          <div className="flex items-center p-1 rounded-xl bg-[var(--dv)] text-xs font-bold">
            <button
              type="button"
              onClick={() => setViewMode('dual')}
              className={`px-3 py-1.5 rounded-lg flex items-center gap-1.5 transition-all ${
                viewMode === 'dual'
                  ? 'bg-[var(--surf)] text-[var(--tx)] shadow-xs'
                  : 'text-[var(--tx2)] hover:text-[var(--tx)]'
              }`}
            >
              <Layers className="w-3.5 h-3.5" />
              <span className="hidden md:inline">Dual Phone Demo</span>
              <span className="md:hidden">Dual</span>
            </button>

            <button
              type="button"
              onClick={() => setViewMode('driver')}
              className={`px-3 py-1.5 rounded-lg flex items-center gap-1.5 transition-all ${
                viewMode === 'driver'
                  ? 'bg-[var(--surf)] text-[var(--tx)] shadow-xs'
                  : 'text-[var(--tx2)] hover:text-[var(--tx)]'
              }`}
            >
              <Smartphone className="w-3.5 h-3.5" />
              <span>Driver App</span>
            </button>

            <button
              type="button"
              onClick={() => setViewMode('admin')}
              className={`px-3 py-1.5 rounded-lg flex items-center gap-1.5 transition-all ${
                viewMode === 'admin'
                  ? 'bg-[var(--surf)] text-[var(--tx)] shadow-xs'
                  : 'text-[var(--tx2)] hover:text-[var(--tx)]'
              }`}
            >
              <Shield className="w-3.5 h-3.5" />
              <span>Admin App</span>
            </button>

            <button
              type="button"
              onClick={() => setViewMode('dashboard')}
              className={`px-3 py-1.5 rounded-lg flex items-center gap-1.5 transition-all ${
                viewMode === 'dashboard'
                  ? 'bg-[var(--surf)] text-[var(--tx)] shadow-xs'
                  : 'text-[var(--tx2)] hover:text-[var(--tx)]'
              }`}
            >
              <LayoutDashboard className="w-3.5 h-3.5" />
              <span className="hidden sm:inline">Fleet Dashboard</span>
              <span className="sm:hidden">Map</span>
            </button>
          </div>
        </div>
      </header>

      {/* Main Interactive Work Area */}
      <main className="flex-1 p-4 md:p-6 flex justify-center items-start">
        {/* Mode 1: Dual Phone Demo (Side by Side + Receiver SMS simulator) */}
        {viewMode === 'dual' && (
          <div className="flex flex-wrap lg:flex-nowrap justify-center items-start gap-6 max-w-7xl w-full">
            {/* Driver Phone Chassis */}
            <div className="flex flex-col items-center">
              <span className="text-xs font-bold text-[var(--tx2)] mb-2 uppercase tracking-wider flex items-center gap-1">
                <Smartphone className="w-3.5 h-3.5 text-[var(--ac)]" />
                Driver Mobile (Kerala Malayalam First)
              </span>
              <PhoneFrame
                theme={theme}
                isLargeText={isLargeText}
                isOffline={store.isOffline}
                pendingUpdatesCount={store.pendingQueueCount}
                activeNotification={
                  store.notifications.find((n) => !n.read && n.to === 'd1') || null
                }
                toastMessage={driverToast}
                bottomSheet={driverBottomSheet}
                dialog={driverDialog}
                lang={driverLang}
              >
                <DriverApp
                  lang={driverLang}
                  onSetLang={setDriverLang}
                  theme={theme}
                  onSetTheme={setTheme}
                  isLargeText={isLargeText}
                  onToggleLargeText={() => setIsLargeText(!isLargeText)}
                  isSoundEnabled={isSoundEnabled}
                  onToggleSound={() => setIsSoundEnabled(!isSoundEnabled)}
                  onShowToast={showDriverToast}
                  onOpenBottomSheet={(title, content) =>
                    setDriverBottomSheet({
                      isOpen: true,
                      title,
                      content,
                      onClose: () => setDriverBottomSheet(null),
                    })
                  }
                  onCloseBottomSheet={() => setDriverBottomSheet(null)}
                  onOpenDialog={(opts) =>
                    setDriverDialog({
                      isOpen: true,
                      ...opts,
                      onCancel: () => setDriverDialog(null),
                    })
                  }
                />
              </PhoneFrame>
            </div>

            {/* Admin Phone Chassis */}
            <div className="flex flex-col items-center">
              <span className="text-xs font-bold text-[var(--tx2)] mb-2 uppercase tracking-wider flex items-center gap-1">
                <Shield className="w-3.5 h-3.5 text-[var(--ac)]" />
                Admin Mobile (Dispatcher / Fleet Owner)
              </span>
              <PhoneFrame
                theme={theme}
                isLargeText={isLargeText}
                isOffline={store.isOffline}
                pendingUpdatesCount={store.pendingQueueCount}
                activeNotification={
                  store.notifications.find((n) => !n.read && n.to === 'a1') || null
                }
                toastMessage={adminToast}
                bottomSheet={adminBottomSheet}
                dialog={adminDialog}
                lang={adminLang}
              >
                <AdminApp
                  lang={adminLang}
                  onSetLang={setAdminLang}
                  theme={theme}
                  onSetTheme={setTheme}
                  isLargeText={isLargeText}
                  onToggleLargeText={() => setIsLargeText(!isLargeText)}
                  isSoundEnabled={isSoundEnabled}
                  onToggleSound={() => setIsSoundEnabled(!isSoundEnabled)}
                  onShowToast={showAdminToast}
                  onOpenBottomSheet={(title, content) =>
                    setAdminBottomSheet({
                      isOpen: true,
                      title,
                      content,
                      onClose: () => setAdminBottomSheet(null),
                    })
                  }
                  onCloseBottomSheet={() => setAdminBottomSheet(null)}
                  onOpenDialog={(opts) =>
                    setAdminDialog({
                      isOpen: true,
                      ...opts,
                      onCancel: () => setAdminDialog(null),
                    })
                  }
                />
              </PhoneFrame>
            </div>

            {/* Receiver SMS & Verification Simulator Panel */}
            <ReceiverSmsSimulator onShowToast={showAdminToast} />
          </div>
        )}

        {/* Mode 2: Driver Phone Only */}
        {viewMode === 'driver' && (
          <div className="flex flex-col items-center">
            <PhoneFrame
              theme={theme}
              isLargeText={isLargeText}
              isOffline={store.isOffline}
              pendingUpdatesCount={store.pendingQueueCount}
              activeNotification={
                store.notifications.find((n) => !n.read && n.to === 'd1') || null
              }
              toastMessage={driverToast}
              bottomSheet={driverBottomSheet}
              dialog={driverDialog}
              lang={driverLang}
            >
              <DriverApp
                lang={driverLang}
                onSetLang={setDriverLang}
                theme={theme}
                onSetTheme={setTheme}
                isLargeText={isLargeText}
                onToggleLargeText={() => setIsLargeText(!isLargeText)}
                isSoundEnabled={isSoundEnabled}
                onToggleSound={() => setIsSoundEnabled(!isSoundEnabled)}
                onShowToast={showDriverToast}
                onOpenBottomSheet={(title, content) =>
                  setDriverBottomSheet({
                    isOpen: true,
                    title,
                    content,
                    onClose: () => setDriverBottomSheet(null),
                  })
                }
                onCloseBottomSheet={() => setDriverBottomSheet(null)}
                onOpenDialog={(opts) =>
                  setDriverDialog({
                    isOpen: true,
                    ...opts,
                    onCancel: () => setDriverDialog(null),
                  })
                }
              />
            </PhoneFrame>
          </div>
        )}

        {/* Mode 3: Admin Phone Only */}
        {viewMode === 'admin' && (
          <div className="flex flex-col items-center">
            <PhoneFrame
              theme={theme}
              isLargeText={isLargeText}
              isOffline={store.isOffline}
              pendingUpdatesCount={store.pendingQueueCount}
              activeNotification={
                store.notifications.find((n) => !n.read && n.to === 'a1') || null
              }
              toastMessage={adminToast}
              bottomSheet={adminBottomSheet}
              dialog={adminDialog}
              lang={adminLang}
            >
              <AdminApp
                lang={adminLang}
                onSetLang={setAdminLang}
                theme={theme}
                onSetTheme={setTheme}
                isLargeText={isLargeText}
                onToggleLargeText={() => setIsLargeText(!isLargeText)}
                isSoundEnabled={isSoundEnabled}
                onToggleSound={() => setIsSoundEnabled(!isSoundEnabled)}
                onShowToast={showAdminToast}
                onOpenBottomSheet={(title, content) =>
                  setAdminBottomSheet({
                    isOpen: true,
                    title,
                    content,
                    onClose: () => setAdminBottomSheet(null),
                  })
                }
                onCloseBottomSheet={() => setAdminBottomSheet(null)}
                onOpenDialog={(opts) =>
                  setAdminDialog({
                    isOpen: true,
                    ...opts,
                    onCancel: () => setAdminDialog(null),
                  })
                }
              />
            </PhoneFrame>
          </div>
        )}

        {/* Mode 4: Fleet Telematics Dashboard */}
        {viewMode === 'dashboard' && (
          <DesktopDispatchDashboard
            onSelectShipment={(id) => {
              setViewMode('dual');
            }}
          />
        )}
      </main>
    </div>
  );
};
