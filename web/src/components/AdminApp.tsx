import React, { useState } from 'react';
import {
  Box,
  Plus,
  Users,
  User,
  Search,
  Check,
  X,
  Phone,
  Navigation,
  Clock,
  MapPin,
  Shield,
  Globe,
  Moon,
  Type,
  Volume2,
  LogOut,
  ChevronRight,
  ArrowLeft,
  Bell,
  Eye,
  EyeOff,
  Building,
  Briefcase,
  HelpCircle,
  KeyRound,
} from 'lucide-react';
import {
  User as UserType,
  Shipment,
  ShipmentStatus,
  ThemeMode,
  Language,
} from '../types';
import { PLACES, calculateDistanceKm } from '../data/seedData';
import { translate } from '../i18n/translations';
import { useVahanStore } from '../services/store';
import { SplashScreen } from './SplashScreen';
import { OnboardingScreen } from './OnboardingScreen';

interface AdminAppProps {
  lang: Language;
  onSetLang: (lang: Language) => void;
  theme: ThemeMode;
  onSetTheme: (theme: ThemeMode) => void;
  isLargeText: boolean;
  onToggleLargeText: () => void;
  isSoundEnabled: boolean;
  onToggleSound: () => void;
  onShowToast: (msg: string) => void;
  onOpenBottomSheet: (title: string, content: React.ReactNode) => void;
  onCloseBottomSheet: () => void;
  onOpenDialog: (opts: {
    title: string;
    description: string;
    confirmText: string;
    isDestructive?: boolean;
    onConfirm: () => void;
  }) => void;
}

export const AdminApp: React.FC<AdminAppProps> = ({
  lang,
  onSetLang,
  theme,
  onSetTheme,
  isLargeText,
  onToggleLargeText,
  isSoundEnabled,
  onToggleSound,
  onShowToast,
  onOpenBottomSheet,
  onCloseBottomSheet,
  onOpenDialog,
}) => {
  const store = useVahanStore();
  const [currentUser, setCurrentUser] = useState<UserType | null>(() => {
    return store.users.find((u) => u.id === 'a1') || null;
  });

  // Flow states: 'splash' | 'onboarding' | 'main'
  const [appStage, setAppStage] = useState<'splash' | 'onboarding' | 'main'>('main');

  // Navigation: tab = 'home' | 'new' | 'drivers' | 'profile'
  const [activeTab, setActiveTab] = useState<'home' | 'new' | 'drivers' | 'profile'>('home');
  const [activeShipmentId, setActiveShipmentId] = useState<number | null>(null);
  const [isViewingNotifications, setIsViewingNotifications] = useState(false);

  // Filters & Search
  const [statusFilter, setStatusFilter] = useState<'all' | 'assigned' | 'trip' | 'delivered' | 'issue'>('all');
  const [searchQuery, setSearchQuery] = useState('');

  // Login Form
  const [loginIdent, setLoginIdent] = useState('admin@vahan.in');
  const [loginPw, setLoginPw] = useState('admin123');
  const [showPassword, setShowPassword] = useState(false);
  const [loginError, setLoginError] = useState('');

  // New Job Form State
  const [jobFrom, setJobFrom] = useState('');
  const [jobTo, setJobTo] = useState('');
  const [jobGoods, setJobGoods] = useState('');
  const [jobWeight, setJobWeight] = useState('');
  const [jobReceiver, setJobReceiver] = useState('');
  const [jobRPhone, setJobRPhone] = useState('');
  const [jobDriverId, setJobDriverId] = useState<string | null>(null);
  const [jobNotes, setJobNotes] = useState('');
  const [newJobError, setNewJobError] = useState('');

  // Admin Profile Edit State
  const [isEditingProfile, setIsEditingProfile] = useState(false);
  const [editAdminName, setEditAdminName] = useState(currentUser?.name || '');
  const [editAdminEmail, setEditAdminEmail] = useState(currentUser?.email || '');
  const [editAdminPhone, setEditAdminPhone] = useState(currentUser?.phone || '');
  const [editAdminCompany, setEditAdminCompany] = useState(currentUser?.company || 'Menon Freight Carriers Kerala');
  const [editAdminHub, setEditAdminHub] = useState(currentUser?.hub || 'Willingdon Island Port Hub, Kochi');

  const t = (k: string) => translate(lang, k);

  const formatClock = (ts: number) =>
    new Date(ts).toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });

  const formatAgo = (ts: number) => {
    const s = Math.max(0, Math.floor((Date.now() - ts) / 1000));
    if (s < 10) return 'just now';
    if (s < 60) return `${s}s ago`;
    if (s < 3600) return `${Math.floor(s / 60)}m ago`;
    return formatClock(ts);
  };

  const getDriverState = (driver: UserType) => {
    if (driver.status === 'pending') return { label: 'Pending', color: 'bg-[var(--amber)]' };
    if (driver.status === 'blocked') return { label: 'Blocked', color: 'bg-[var(--er)]' };
    const activeTrip = store.shipments.find(
      (s) =>
        s.driverId === driver.id &&
        ['transit', 'arriving'].includes(s.status)
    );
    if (activeTrip) return { label: 'On trip', color: 'bg-[var(--ac)]' };
    const hasJob = store.shipments.find(
      (s) =>
        s.driverId === driver.id &&
        ['assigned', 'accepted', 'loading'].includes(s.status)
    );
    if (hasJob) return { label: 'Has a job', color: 'bg-[var(--amber)]' };
    return driver.online
      ? { label: 'Available', color: 'bg-[var(--green)]' }
      : { label: 'Offline', color: 'bg-[var(--tx2)]' };
  };

  const getStatusChip = (status: ShipmentStatus) => {
    switch (status) {
      case 'assigned':
        return (
          <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-[var(--ambers)] text-[var(--amber)]">
            <Clock className="w-3.5 h-3.5" />
            {t('Waiting')}
          </span>
        );
      case 'accepted':
      case 'loading':
      case 'transit':
        return (
          <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-[var(--acs)] text-[var(--ac)]">
            <Box className="w-3.5 h-3.5" />
            {t('On trip')}
          </span>
        );
      case 'arriving':
        return (
          <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-[var(--ambers)] text-[var(--amber)]">
            <MapPin className="w-3.5 h-3.5" />
            {t('Arriving')}
          </span>
        );
      case 'delivered':
        return (
          <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-[var(--greens)] text-[var(--green)]">
            <Check className="w-3.5 h-3.5" />
            {t('Delivered')}
          </span>
        );
      case 'declined':
      case 'cancelled':
        return (
          <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-[var(--ers)] text-[var(--er)]">
            <X className="w-3.5 h-3.5" />
            {t(status === 'declined' ? 'Declined' : 'Cancelled')}
          </span>
        );
      default:
        return null;
    }
  };

  /* ---------------- SPLASH SCREEN ---------------- */
  if (appStage === 'splash') {
    return (
      <SplashScreen
        role="admin"
        lang={lang}
        onFinish={() => setAppStage('onboarding')}
      />
    );
  }

  /* ---------------- ONBOARDING SCREENS ---------------- */
  if (appStage === 'onboarding') {
    return (
      <OnboardingScreen
        role="admin"
        lang={lang}
        onComplete={() => setAppStage('main')}
      />
    );
  }

  /* ---------------- AUTH: ADMIN LOGIN ---------------- */
  if (!currentUser) {
    return (
      <div className="flex-1 p-5 flex flex-col justify-center gap-4 bg-[var(--bg)] anim-fade">
        <div className="flex flex-col items-center gap-2 mb-4">
          <div className="w-16 h-16 rounded-2xl bg-[var(--ac)] grid place-items-center text-white shadow-md">
            <Shield className="w-9 h-9" />
          </div>
          <h1 className="text-3xl font-extrabold tracking-tight">Vahan Admin</h1>
          <p className="text-[var(--tx2)] text-sm">
            {lang === 'ml' ? 'ഫ്ലീറ്റ് ഓണർ കൺട്രോൾ' : 'Fleet Owner & Dispatch Control'}
          </p>
        </div>

        <div className="flex flex-col gap-1 text-sm font-semibold text-[var(--tx2)]">
          <label htmlFor="admin-email">{t('Phone or email')}</label>
          <input
            id="admin-email"
            type="text"
            value={loginIdent}
            onChange={(e) => setLoginIdent(e.target.value)}
            className="h-13 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3.5 text-base text-[var(--tx)] font-medium focus:border-[var(--ac)] outline-none"
            placeholder="admin@vahan.in"
          />
        </div>

        <div className="flex flex-col gap-1 text-sm font-semibold text-[var(--tx2)]">
          <label htmlFor="admin-pw">{t('PIN or password')}</label>
          <div className="relative">
            <input
              id="admin-pw"
              type={showPassword ? 'text' : 'password'}
              value={loginPw}
              onChange={(e) => setLoginPw(e.target.value)}
              className="h-13 w-full rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3.5 pr-12 text-base text-[var(--tx)] font-medium focus:border-[var(--ac)] outline-none"
              placeholder="••••••••"
            />
            <button
              type="button"
              onClick={() => setShowPassword(!showPassword)}
              className="absolute right-2 top-2 w-9 h-9 grid place-items-center text-[var(--tx2)]"
              aria-label="Toggle password visibility"
            >
              {showPassword ? <EyeOff className="w-5 h-5" /> : <Eye className="w-5 h-5" />}
            </button>
          </div>
        </div>

        {loginError && (
          <p className="text-[var(--er)] text-sm font-medium" role="alert">
            {loginError}
          </p>
        )}

        <button
          type="button"
          onClick={() => {
            const res = store.login(loginIdent, loginPw);
            if (res.error) {
              setLoginError(res.error);
            } else if (res.user) {
              setCurrentUser(res.user);
              setLoginError('');
              onShowToast(`Welcome back, ${res.user.name}`);
            }
          }}
          className="h-14 rounded-2xl bg-[var(--ac)] text-white font-bold text-lg grid place-items-center hover:opacity-95 active:scale-97 transition-all mt-2"
        >
          {t('Log in')}
        </button>

        <button
          type="button"
          onClick={() => setAppStage('onboarding')}
          className="text-xs font-semibold text-[var(--ac)] text-center py-2 hover:underline"
        >
          View Dispatcher Onboarding Tour
        </button>
      </div>
    );
  }

  /* ---------------- ADMIN PROFILE EDIT SUB-SCREEN ---------------- */
  if (isEditingProfile) {
    return (
      <div className="flex-1 flex flex-col bg-[var(--bg)] anim-fade">
        <div className="flex items-center gap-2 p-3 border-b border-[var(--dv)] bg-[var(--surf)]">
          <button
            type="button"
            onClick={() => setIsEditingProfile(false)}
            className="w-10 h-10 rounded-xl grid place-items-center hover:bg-[var(--dv)]"
            aria-label="Back"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <h2 className="text-lg font-bold">Edit Admin & Fleet Profile</h2>
        </div>

        <div className="flex-1 p-4 overflow-y-auto flex flex-col gap-3.5 no-scrollbar">
          <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
            Full Name (Owner / Dispatcher)
            <input
              type="text"
              value={editAdminName}
              onChange={(e) => setEditAdminName(e.target.value)}
              className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3 text-sm text-[var(--tx)] font-semibold outline-none focus:border-[var(--ac)]"
              placeholder="e.g. Anil Menon"
            />
          </label>

          <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
            Official Email Address
            <input
              type="email"
              value={editAdminEmail}
              onChange={(e) => setEditAdminEmail(e.target.value)}
              className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3 text-sm text-[var(--tx)] font-semibold outline-none focus:border-[var(--ac)]"
              placeholder="admin@vahan.in"
            />
          </label>

          <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
            Office Phone Number
            <input
              type="tel"
              value={editAdminPhone}
              onChange={(e) => setEditAdminPhone(e.target.value)}
              className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3 text-sm text-[var(--tx)] font-semibold outline-none focus:border-[var(--ac)]"
              placeholder="9446000001"
            />
          </label>

          <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
            Transport & Fleet Company
            <input
              type="text"
              value={editAdminCompany}
              onChange={(e) => setEditAdminCompany(e.target.value)}
              className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3 text-sm text-[var(--tx)] font-semibold outline-none focus:border-[var(--ac)]"
              placeholder="e.g. Menon Freight Carriers Kerala"
            />
          </label>

          <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
            Primary Regional Logistics Hub
            <input
              type="text"
              value={editAdminHub}
              onChange={(e) => setEditAdminHub(e.target.value)}
              className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3 text-sm text-[var(--tx)] font-semibold outline-none focus:border-[var(--ac)]"
              placeholder="e.g. Willingdon Island Port Hub, Kochi"
            />
          </label>

          <button
            type="button"
            onClick={() => {
              if (!editAdminName.trim()) {
                onShowToast('Name cannot be empty.');
                return;
              }
              store.updateAdminProfile(currentUser.id, {
                name: editAdminName,
                email: editAdminEmail,
                phone: editAdminPhone,
                company: editAdminCompany,
                hub: editAdminHub,
              });
              setCurrentUser({
                ...currentUser,
                name: editAdminName,
                email: editAdminEmail,
                phone: editAdminPhone,
                company: editAdminCompany,
                hub: editAdminHub,
              });
              setIsEditingProfile(false);
              onShowToast('Admin profile successfully updated');
            }}
            className="h-13 rounded-2xl bg-[var(--ac)] text-white font-bold text-base grid place-items-center hover:opacity-95 active:scale-97 shadow-sm mt-2"
          >
            {t('Save changes')}
          </button>
        </div>
      </div>
    );
  }

  /* ---------------- NOTIFICATIONS DRAWER ---------------- */
  if (isViewingNotifications) {
    const adminNotifs = store.notifications.filter((n) => n.to === 'a1');

    return (
      <div className="flex-1 flex flex-col bg-[var(--bg)] anim-fade">
        <div className="flex items-center justify-between p-3 border-b border-[var(--dv)] bg-[var(--surf)]">
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => setIsViewingNotifications(false)}
              className="w-10 h-10 rounded-xl grid place-items-center hover:bg-[var(--dv)]"
              aria-label="Back"
            >
              <ArrowLeft className="w-5 h-5" />
            </button>
            <h2 className="text-lg font-bold">{t('Notifications')}</h2>
          </div>
          {adminNotifs.some((n) => !n.read) && (
            <button
              type="button"
              onClick={() => store.markAllNotificationsRead('a1', true)}
              className="text-xs font-semibold text-[var(--ac)] hover:underline px-2"
            >
              Mark all read
            </button>
          )}
        </div>

        <div className="flex-1 p-3 overflow-y-auto flex flex-col gap-2">
          {adminNotifs.length > 0 ? (
            adminNotifs.map((n) => (
              <div
                key={n.id}
                onClick={() => {
                  n.read = true;
                  if (n.ship) {
                    setActiveShipmentId(n.ship);
                    setIsViewingNotifications(false);
                  }
                }}
                className="bg-[var(--surf)] p-3 rounded-xl border border-[var(--dv)] flex items-start gap-3 cursor-pointer hover:bg-[var(--acs)]/20 transition-colors"
              >
                {!n.read && (
                  <span className="w-2 h-2 rounded-full bg-[var(--ac)] mt-1.5 flex-none" />
                )}
                <div className="flex-1 min-w-0">
                  <div className="flex justify-between items-center mb-0.5">
                    <b className="text-sm font-semibold truncate">{n.title}</b>
                    <small className="text-[var(--tx2)] text-xs">
                      {formatAgo(n.ts)}
                    </small>
                  </div>
                  <p className="text-xs text-[var(--tx2)] line-clamp-2">
                    {n.body}
                  </p>
                </div>
              </div>
            ))
          ) : (
            <div className="flex-1 flex flex-col items-center justify-center text-[var(--tx2)] p-6 text-center gap-2">
              <Bell className="w-10 h-10 stroke-1 opacity-50" />
              <b className="text-[var(--tx)] font-semibold">No notifications</b>
              <span className="text-xs">Dispatch events will appear here.</span>
            </div>
          )}
        </div>
      </div>
    );
  }

  /* ---------------- SHIPMENT DETAIL VIEW ---------------- */
  if (activeShipmentId) {
    const shipment = store.getShipment(activeShipmentId);
    if (!shipment) {
      return (
        <div className="p-4">
          <button onClick={() => setActiveShipmentId(null)}>Back</button>
        </div>
      );
    }

    const driver = store.getUser(shipment.driverId);
    const isLive = ['transit', 'arriving'].includes(shipment.status);
    const totalKm = calculateDistanceKm(shipment.fromC, shipment.toC);
    const distanceLeft = Math.max(0, Math.round(totalKm * (1 - shipment.p)));

    return (
      <div className="flex-1 flex flex-col bg-[var(--bg)] anim-fade">
        <div className="h-14 flex items-center justify-between px-3 border-b border-[var(--dv)] bg-[var(--surf)] flex-none">
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => setActiveShipmentId(null)}
              className="w-10 h-10 rounded-xl grid place-items-center hover:bg-[var(--dv)] active:scale-95"
              aria-label="Back"
            >
              <ArrowLeft className="w-5 h-5" />
            </button>
            <h2 className="text-lg font-bold tracking-tight">{shipment.code}</h2>
          </div>
          {getStatusChip(shipment.status)}
        </div>

        <div className="flex-1 p-4 overflow-y-auto flex flex-col gap-4 no-scrollbar">
          {/* Route Overview */}
          <div className="bg-[var(--surf)] rounded-2xl p-4 border border-[var(--dv)] flex flex-col gap-3">
            <div className="grid grid-cols-[18px_1fr] gap-x-2.5 text-sm">
              <div className="flex flex-col items-center pt-1">
                <div className="w-2.5 h-2.5 rounded-full border-2 border-[var(--ac)] flex-none" />
                <div className="w-0.5 flex-1 bg-[var(--dv)] my-0.5 min-h-[16px]" />
                <div className="w-2.5 h-2.5 rounded-xs bg-[var(--ac)] flex-none" />
              </div>
              <div className="flex flex-col gap-2">
                <div>
                  <small className="text-[var(--tx2)] text-[10px] uppercase font-bold block">
                    {t('From')}
                  </small>
                  <span className="font-bold text-base">{shipment.from}</span>
                </div>
                <div>
                  <small className="text-[var(--tx2)] text-[10px] uppercase font-bold block">
                    {t('To')}
                  </small>
                  <span className="font-bold text-base">{shipment.to}</span>
                </div>
              </div>
            </div>
            <div className="flex gap-3 text-xs text-[var(--tx2)] pt-2 border-t border-[var(--dv)]">
              <span>{shipment.goods}</span>
              <span>·</span>
              <span>{shipment.weight}</span>
            </div>
          </div>

          {/* Assigned Driver Card */}
          <div className="bg-[var(--surf)] rounded-2xl p-4 border border-[var(--dv)] flex items-center justify-between">
            <div className="flex items-center gap-3">
              <div className="w-11 h-11 rounded-full bg-[var(--acs)] text-[var(--ac)] font-bold text-base grid place-items-center">
                {driver
                  ? driver.name
                      .split(' ')
                      .map((w) => w[0])
                      .slice(0, 2)
                      .join('')
                  : '?'}
              </div>
              <div>
                <b className="text-sm font-bold text-[var(--tx)] block">
                  {driver ? driver.name : 'No driver assigned'}
                </b>
                <span className="text-xs text-[var(--tx2)]">
                  {driver ? driver.vehicle : 'Assign driver below'}
                </span>
              </div>
            </div>
            {driver && (
              <button
                type="button"
                onClick={() => onShowToast(`Calling ${driver.name} (${driver.phone})`)}
                className="w-10 h-10 rounded-xl bg-[var(--acs)] text-[var(--ac)] grid place-items-center active:scale-95"
                aria-label="Call driver"
              >
                <Phone className="w-5 h-5" />
              </button>
            )}
          </div>

          {/* Real-Time Telemetry Progress (If in transit or arriving) */}
          {isLive && (
            <div className="bg-[var(--surf)] rounded-2xl p-4 border border-[var(--dv)] flex flex-col gap-3">
              <div className="flex justify-between items-center">
                <b className="text-lg font-bold text-[var(--tx)]">
                  {distanceLeft} {t('km left')}
                </b>
                <span className="text-xs text-[var(--tx2)]">
                  {t('Last seen')} {formatAgo(shipment.seen)}
                </span>
              </div>

              {/* Progress Line */}
              <div className="relative h-2 rounded-full bg-[var(--dv)] my-3 mx-2">
                <div
                  className="absolute left-0 top-0 bottom-0 rounded-full bg-[var(--ac)] transition-all duration-700"
                  style={{ width: `${shipment.p * 100}%` }}
                />
                <div
                  className="absolute top-1/2 -translate-y-1/2 -ml-3.5 w-7 h-7 rounded-full bg-[var(--surf)] border-2 border-[var(--ac)] text-[var(--ac)] grid place-items-center shadow-md transition-all duration-700"
                  style={{ left: `${shipment.p * 100}%` }}
                >
                  <Truck className="w-4 h-4" />
                </div>
              </div>

              <div className="flex justify-between text-xs text-[var(--tx2)] font-semibold">
                <span>{shipment.from}</span>
                <span>{shipment.to}</span>
              </div>

              {/* External Track Live Redirect */}
              <button
                type="button"
                onClick={() => {
                  const targetCoord = shipment.loc || shipment.fromC;
                  window.open(
                    `https://www.google.com/maps/search/?api=1&query=${targetCoord[0]},${targetCoord[1]}`,
                    '_blank',
                    'noopener'
                  );
                  onShowToast('Opening Google Maps live pin');
                }}
                className="h-12 rounded-xl bg-[var(--ac)] text-white font-bold text-sm flex items-center justify-center gap-2 mt-1 active:scale-97 shadow-xs"
              >
                <Navigation className="w-5 h-5" />
                {t('Track live in Google Maps')}
              </button>
            </div>
          )}

          {/* Append-Only Timeline */}
          <div className="bg-[var(--surf)] rounded-2xl p-4 border border-[var(--dv)]">
            <b className="block text-sm font-bold mb-3">{t('Timeline')}</b>
            <div className="flex flex-col">
              {shipment.events.map((ev, idx) => (
                <div
                  key={idx}
                  className="grid grid-cols-[20px_1fr_auto] gap-3 relative pb-4 last:pb-0"
                >
                  {idx < shipment.events.length - 1 && (
                    <div className="absolute left-[9px] top-5 bottom-0 w-0.5 bg-[var(--ac)]" />
                  )}
                  <div className="w-5 h-5 rounded-full bg-[var(--ac)] text-white grid place-items-center flex-none z-10">
                    <Check className="w-3 h-3 stroke-[3]" />
                  </div>
                  <span className="text-sm font-semibold text-[var(--tx)]">
                    {ev.text}
                  </span>
                  <small className="text-xs text-[var(--tx2)]">
                    {formatClock(ev.t)}
                  </small>
                </div>
              ))}
            </div>
          </div>

          {/* Delivery Proof Details */}
          {(shipment.otp || shipment.status === 'delivered') && (
            <div className="bg-[var(--surf)] rounded-2xl p-4 border border-[var(--dv)] flex items-center gap-3">
              <div className="w-10 h-10 rounded-xl bg-[var(--acs)] text-[var(--ac)] grid place-items-center flex-none">
                <Shield className="w-5 h-5" />
              </div>
              <div className="text-xs">
                <b className="text-sm font-bold block">{t('Delivery proof')}</b>
                <span className="text-[var(--tx2)]">
                  {shipment.status === 'delivered'
                    ? shipment.override
                      ? 'Closed by admin override'
                      : 'Verified by receiver OTP'
                    : `OTP texted to ${shipment.rphone.slice(0, 2)}••••••${shipment.rphone.slice(-2)}`}
                  {shipment.locked && ' · Locked after 5 failed tries'}
                </span>
              </div>
            </div>
          )}

          {/* Admin Operations Panel */}
          <div className="flex flex-col gap-2.5 mt-1">
            {/* Resend OTP & Override */}
            {(shipment.status === 'arriving' || shipment.locked) && (
              <>
                <button
                  type="button"
                  onClick={() => {
                    store.resendOtp(shipment.id);
                    onShowToast('New OTP sent to receiver');
                  }}
                  className="h-12 rounded-xl bg-[var(--acs)] text-[var(--ac)] font-bold text-sm active:scale-97"
                >
                  {t('Resend OTP')}
                </button>
                <button
                  type="button"
                  onClick={() => {
                    onOpenBottomSheet(
                      t('Close with override'),
                      <div className="flex flex-col gap-2 mt-2">
                        <p className="text-xs text-[var(--tx2)] mb-1">
                          A mandatory reason will be recorded permanently in the
                          shipment audit log.
                        </p>
                        {[
                          'Receiver unreachable',
                          'Receiver has no phone',
                          'Receiver confirmed by call',
                        ].map((reason) => (
                          <button
                            key={reason}
                            type="button"
                            onClick={() => {
                              store.overrideOtp(shipment.id, reason);
                              onCloseBottomSheet();
                              onShowToast('Shipment closed via override');
                            }}
                            className="h-12 px-4 rounded-xl text-left font-semibold text-sm bg-[var(--bg)] hover:bg-[var(--dv)] transition-colors"
                          >
                            {reason}
                          </button>
                        ))}
                      </div>
                    );
                  }}
                  className="h-12 rounded-xl bg-[var(--acs)] text-[var(--ac)] font-bold text-sm active:scale-97"
                >
                  {t('Close with override')}
                </button>
              </>
            )}

            {/* Reassign Driver */}
            {['assigned', 'declined', 'accepted', 'loading'].includes(
              shipment.status
            ) && (
              <button
                type="button"
                onClick={() => {
                  const availableDrivers = store.getDrivers().filter(
                    (d) => d.status === 'active' && d.id !== shipment.driverId
                  );
                  onOpenBottomSheet(
                    shipment.status === 'declined'
                      ? t('Assign another driver')
                      : t('Reassign driver'),
                    <div className="flex flex-col gap-2 mt-2">
                      {availableDrivers.map((d) => {
                        const state = getDriverState(d);
                        return (
                          <button
                            key={d.id}
                            type="button"
                            onClick={() => {
                              store.reassignDriver(shipment.id, d.id);
                              onCloseBottomSheet();
                              onShowToast(`Assigned to ${d.name}`);
                            }}
                            className="h-14 px-3 rounded-xl flex items-center justify-between text-left bg-[var(--bg)] hover:bg-[var(--dv)]"
                          >
                            <div className="flex items-center gap-3">
                              <div className="w-10 h-10 rounded-full bg-[var(--acs)] text-[var(--ac)] font-bold grid place-items-center text-sm">
                                {d.name
                                  .split(' ')
                                  .map((w) => w[0])
                                  .slice(0, 2)
                                  .join('')}
                              </div>
                              <div>
                                <b className="text-sm font-bold block">{d.name}</b>
                                <span className="text-xs text-[var(--tx2)]">
                                  {d.vehicle}
                                </span>
                              </div>
                            </div>
                            <span className="flex items-center gap-1.5 text-xs text-[var(--tx2)] font-semibold">
                              <span className={`w-2 h-2 rounded-full ${state.color}`} />
                              {state.label}
                            </span>
                          </button>
                        );
                      })}
                    </div>
                  );
                }}
                className="h-12 rounded-xl bg-[var(--acs)] text-[var(--ac)] font-bold text-sm active:scale-97"
              >
                {shipment.status === 'declined'
                  ? t('Assign another driver')
                  : t('Reassign driver')}
              </button>
            )}

            {/* Cancel Shipment */}
            {!['delivered', 'cancelled'].includes(shipment.status) && (
              <button
                type="button"
                onClick={() => {
                  onOpenBottomSheet(
                    t('Cancel shipment'),
                    <div className="flex flex-col gap-2 mt-2">
                      <p className="text-xs text-[var(--tx2)] mb-1">
                        The driver will be notified immediately. Select a cancellation reason:
                      </p>
                      {['Customer request', 'Truck issue', 'Wrong details'].map(
                        (reason) => (
                          <button
                            key={reason}
                            type="button"
                            onClick={() => {
                              onCloseBottomSheet();
                              onOpenDialog({
                                title: `Cancel ${shipment.code}?`,
                                description:
                                  'This action is irreversible and cancels the freight order.',
                                confirmText: 'Cancel shipment',
                                isDestructive: true,
                                onConfirm: () => {
                                  store.cancelShipment(shipment.id, reason);
                                  onShowToast('Shipment cancelled');
                                },
                              });
                            }}
                            className="h-12 px-4 rounded-xl text-left font-semibold text-sm text-[var(--er)] bg-[var(--ers)]/40 hover:bg-[var(--ers)]"
                          >
                            {reason}
                          </button>
                        )
                      )}
                    </div>
                  );
                }}
                className="h-12 rounded-xl bg-[var(--ers)] text-[var(--er)] font-bold text-sm active:scale-97"
              >
                {t('Cancel shipment')}
              </button>
            )}
          </div>
        </div>
      </div>
    );
  }

  /* ---------------- TAB 2: NEW JOB DISPATCH ---------------- */
  if (activeTab === 'new') {
    const activeDrivers = store
      .getDrivers()
      .filter((d) => d.status === 'active');
    const selectedDriver = store.getUser(jobDriverId);

    return (
      <div className="flex-1 flex flex-col bg-[var(--bg)] anim-fade">
        <div className="h-14 flex items-center px-4 border-b border-[var(--dv)] bg-[var(--surf)]">
          <h1 className="text-xl font-bold">{t('New job')}</h1>
        </div>

        <div className="flex-1 p-4 overflow-y-auto flex flex-col gap-3 no-scrollbar">
          <datalist id="kerala-places">
            {Object.keys(PLACES).map((p) => (
              <option key={p} value={p} />
            ))}
          </datalist>

          <div className="grid grid-cols-2 gap-2.5">
            <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
              {t('From')} (Pickup)
              <input
                type="text"
                list="kerala-places"
                value={jobFrom}
                onChange={(e) => setJobFrom(e.target.value)}
                placeholder="e.g. Kochi"
                className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3 text-sm text-[var(--tx)] font-semibold outline-none focus:border-[var(--ac)]"
              />
            </label>
            <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
              {t('To')} (Drop-off)
              <input
                type="text"
                list="kerala-places"
                value={jobTo}
                onChange={(e) => setJobTo(e.target.value)}
                placeholder="e.g. Kozhikode"
                className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3 text-sm text-[var(--tx)] font-semibold outline-none focus:border-[var(--ac)]"
              />
            </label>
          </div>

          <div className="grid grid-cols-2 gap-2.5">
            <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
              {t('Goods')}
              <input
                type="text"
                value={jobGoods}
                onChange={(e) => setJobGoods(e.target.value)}
                placeholder="e.g. Cement bags"
                className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3 text-sm text-[var(--tx)] font-semibold outline-none focus:border-[var(--ac)]"
              />
            </label>
            <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
              {t('Weight')}
              <input
                type="text"
                value={jobWeight}
                onChange={(e) => setJobWeight(e.target.value)}
                placeholder="e.g. 10 tonnes"
                className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3 text-sm text-[var(--tx)] font-semibold outline-none focus:border-[var(--ac)]"
              />
            </label>
          </div>

          <div className="grid grid-cols-2 gap-2.5">
            <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
              {t('Receiver')} name
              <input
                type="text"
                value={jobReceiver}
                onChange={(e) => setJobReceiver(e.target.value)}
                placeholder="Receiver name"
                className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3 text-sm text-[var(--tx)] font-semibold outline-none focus:border-[var(--ac)]"
              />
            </label>
            <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
              Receiver phone
              <input
                type="tel"
                maxLength={10}
                value={jobRPhone}
                onChange={(e) => setJobRPhone(e.target.value)}
                placeholder="10 digits"
                className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3 text-sm text-[var(--tx)] font-semibold outline-none focus:border-[var(--ac)]"
              />
            </label>
          </div>

          {/* Driver Selection Modal Trigger */}
          <div className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
            <span>Driver</span>
            <button
              type="button"
              onClick={() => {
                onOpenBottomSheet(
                  t('Choose a driver'),
                  <div className="flex flex-col gap-2 mt-2">
                    {activeDrivers.map((d) => {
                      const state = getDriverState(d);
                      return (
                        <button
                          key={d.id}
                          type="button"
                          onClick={() => {
                            setJobDriverId(d.id);
                            onCloseBottomSheet();
                          }}
                          className="h-14 px-3 rounded-xl flex items-center justify-between text-left bg-[var(--bg)] hover:bg-[var(--dv)]"
                        >
                          <div className="flex items-center gap-3">
                            <div className="w-10 h-10 rounded-full bg-[var(--acs)] text-[var(--ac)] font-bold grid place-items-center text-sm">
                              {d.name
                                .split(' ')
                                .map((w) => w[0])
                                .slice(0, 2)
                                .join('')}
                            </div>
                            <div>
                              <b className="text-sm font-bold block">{d.name}</b>
                              <span className="text-xs text-[var(--tx2)]">
                                {d.vehicle}
                              </span>
                            </div>
                          </div>
                          <span className="flex items-center gap-1.5 text-xs text-[var(--tx2)] font-semibold">
                            <span className={`w-2 h-2 rounded-full ${state.color}`} />
                            {state.label}
                          </span>
                        </button>
                      );
                    })}
                  </div>
                );
              }}
              className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3.5 flex items-center justify-between text-left"
            >
              <span className="text-sm font-semibold text-[var(--tx)]">
                {selectedDriver ? selectedDriver.name : t('Choose a driver')}
              </span>
              <ChevronRight className="w-4 h-4 text-[var(--tx2)]" />
            </button>
          </div>

          <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
            Notes (optional)
            <textarea
              value={jobNotes}
              onChange={(e) => setJobNotes(e.target.value)}
              placeholder="e.g. Fragile load, unload at rear entrance"
              className="h-20 rounded-xl border border-[var(--dv)] bg-[var(--surf)] p-3 text-sm text-[var(--tx)] font-medium outline-none focus:border-[var(--ac)] resize-none"
            />
          </label>

          {newJobError && (
            <p className="text-[var(--er)] text-xs font-medium" role="alert">
              {newJobError}
            </p>
          )}

          <button
            type="button"
            onClick={() => {
              if (
                !jobFrom ||
                !jobTo ||
                !jobGoods ||
                !jobWeight ||
                !jobReceiver ||
                !/^\d{10}$/.test(jobRPhone) ||
                !jobDriverId
              ) {
                setNewJobError(
                  'Fill all fields, choose a driver, and enter a 10-digit phone.'
                );
                return;
              }
              const newShip = store.createJob({
                from: jobFrom,
                to: jobTo,
                goods: jobGoods,
                weight: jobWeight,
                receiver: jobReceiver,
                rphone: jobRPhone,
                driverId: jobDriverId,
                notes: jobNotes,
              });
              setNewJobError('');
              setJobFrom('');
              setJobTo('');
              setJobGoods('');
              setJobWeight('');
              setJobReceiver('');
              setJobRPhone('');
              setJobDriverId(null);
              setJobNotes('');
              setActiveTab('home');
              onShowToast(`${newShip.code} assigned to ${selectedDriver?.name}`);
            }}
            className="h-14 rounded-2xl bg-[var(--ac)] text-white font-bold text-base grid place-items-center hover:opacity-95 active:scale-97 shadow-sm mt-1"
          >
            {t('Assign job')}
          </button>
        </div>

        {/* Bottom Nav */}
        <div className="h-16 flex border-t border-[var(--dv)] bg-[var(--surf)] flex-none">
          {renderBottomNav()}
        </div>
      </div>
    );
  }

  /* ---------------- TAB 3: DRIVERS MANAGEMENT ---------------- */
  if (activeTab === 'drivers') {
    const driverList = store.getDrivers();

    return (
      <div className="flex-1 flex flex-col bg-[var(--bg)] anim-fade">
        <div className="h-14 flex items-center justify-between px-4 border-b border-[var(--dv)] bg-[var(--surf)]">
          <h1 className="text-xl font-bold">{t('Drivers')}</h1>
          <button
            type="button"
            onClick={() => setIsViewingNotifications(true)}
            className="w-10 h-10 rounded-xl grid place-items-center text-[var(--tx)] relative"
            aria-label="Notifications"
          >
            <Bell className="w-5 h-5" />
          </button>
        </div>

        <div className="flex-1 p-4 overflow-y-auto flex flex-col gap-2.5 no-scrollbar">
          {driverList.map((d) => {
            const state = getDriverState(d);
            const completedCount = store.shipments.filter(
              (s) => s.driverId === d.id && s.status === 'delivered'
            ).length;

            return (
              <div
                key={d.id}
                onClick={() => {
                  onOpenBottomSheet(
                    d.name,
                    <div className="flex flex-col gap-3 mt-2">
                      <div className="bg-[var(--bg)] p-3.5 rounded-xl flex flex-col gap-2 text-xs">
                        <div>
                          <span className="text-[var(--tx2)] block">Vehicle</span>
                          <b className="text-sm">{d.vehicle || 'Not registered'}</b>
                        </div>
                        <div>
                          <span className="text-[var(--tx2)] block">Phone</span>
                          <b className="text-sm">{d.phone}</b>
                        </div>
                        <div>
                          <span className="text-[var(--tx2)] block">Status · Trips Delivered</span>
                          <b className="text-sm">
                            {state.label} · {completedCount} trips
                          </b>
                        </div>
                      </div>

                      <button
                        type="button"
                        onClick={() => {
                          onCloseBottomSheet();
                          onShowToast(`Calling ${d.name} (${d.phone})`);
                        }}
                        className="h-12 rounded-xl bg-[var(--acs)] text-[var(--ac)] font-bold text-sm flex items-center justify-center gap-2"
                      >
                        <Phone className="w-4 h-4" />
                        {t('Call driver')}
                      </button>

                      {d.status === 'pending' ? (
                        <button
                          type="button"
                          onClick={() => {
                            store.approveDriver(d.id);
                            onCloseBottomSheet();
                            onShowToast(`${d.name} approved`);
                          }}
                          className="h-12 rounded-xl bg-[var(--ac)] text-white font-bold text-sm"
                        >
                          {t('Approve driver')}
                        </button>
                      ) : d.status === 'blocked' ? (
                        <button
                          type="button"
                          onClick={() => {
                            store.unblockDriver(d.id);
                            onCloseBottomSheet();
                            onShowToast(`${d.name} unblocked`);
                          }}
                          className="h-12 rounded-xl bg-[var(--ac)] text-white font-bold text-sm"
                        >
                          {t('Unblock driver')}
                        </button>
                      ) : (
                        <button
                          type="button"
                          onClick={() => {
                            onCloseBottomSheet();
                            onOpenDialog({
                              title: `Block ${d.name}?`,
                              description:
                                'They will not be able to log in or take jobs until unblocked.',
                              confirmText: 'Block',
                              isDestructive: true,
                              onConfirm: () => {
                                store.blockDriver(d.id);
                                onShowToast(`${d.name} blocked`);
                              },
                            });
                          }}
                          className="h-12 rounded-xl bg-[var(--ers)] text-[var(--er)] font-bold text-sm"
                        >
                          {t('Block driver')}
                        </button>
                      )}
                    </div>
                  );
                }}
                className="bg-[var(--surf)] p-3.5 rounded-2xl border border-[var(--dv)] flex items-center justify-between cursor-pointer hover:bg-[var(--dv)]/30 active:scale-98 transition-all"
              >
                <div className="flex items-center gap-3">
                  <div className="w-11 h-11 rounded-full bg-[var(--acs)] text-[var(--ac)] font-bold grid place-items-center text-sm flex-none">
                    {d.name
                      .split(' ')
                      .map((w) => w[0])
                      .slice(0, 2)
                      .join('')}
                  </div>
                  <div>
                    <b className="text-sm font-bold text-[var(--tx)] block">
                      {d.name}
                    </b>
                    <span className="text-xs text-[var(--tx2)] font-mono">
                      {d.vehicle || 'Pending vehicle'}
                    </span>
                  </div>
                </div>
                <div className="flex items-center gap-1.5 text-xs font-semibold text-[var(--tx2)]">
                  <span className={`w-2 h-2 rounded-full ${state.color}`} />
                  <span>{state.label}</span>
                </div>
              </div>
            );
          })}
        </div>

        {/* Bottom Nav */}
        <div className="h-16 flex border-t border-[var(--dv)] bg-[var(--surf)] flex-none">
          {renderBottomNav()}
        </div>
      </div>
    );
  }

  /* ---------------- TAB 4: ADMIN PROFILE ---------------- */
  if (activeTab === 'profile') {
    return (
      <div className="flex-1 flex flex-col bg-[var(--bg)] anim-fade">
        <div className="h-14 flex items-center px-4 border-b border-[var(--dv)] bg-[var(--surf)]">
          <h1 className="text-xl font-bold">{t('Profile')}</h1>
        </div>

        <div className="flex-1 p-4 overflow-y-auto flex flex-col gap-4 no-scrollbar">
          {/* Admin Avatar & Fleet Brand */}
          <div className="bg-[var(--surf)] p-4 rounded-2xl border border-[var(--dv)] flex items-center gap-3.5 shadow-2xs">
            <div className="w-16 h-16 rounded-full bg-[var(--acs)] text-[var(--ac)] font-bold text-2xl grid place-items-center flex-none">
              {currentUser.name
                .split(' ')
                .map((w) => w[0])
                .slice(0, 2)
                .join('')}
            </div>
            <div className="min-w-0 flex-1">
              <b className="text-lg font-bold text-[var(--tx)] block truncate">
                {currentUser.name}
              </b>
              <span className="text-xs font-semibold text-[var(--ac)] block truncate">
                {currentUser.company || 'Menon Freight Carriers Kerala'}
              </span>
              <span className="text-[11px] text-[var(--tx2)] block truncate">
                {currentUser.hub || 'Willingdon Island Port Hub, Kochi'}
              </span>
            </div>
          </div>

          {/* Account & Profile Edit Group */}
          <span className="text-xs font-bold text-[var(--tx2)] uppercase tracking-wider ml-1">
            {t('Account')}
          </span>
          <div className="bg-[var(--surf)] rounded-2xl border border-[var(--dv)] overflow-hidden flex flex-col divide-y divide-[var(--dv)]">
            <button
              type="button"
              onClick={() => {
                setEditAdminName(currentUser.name);
                setEditAdminEmail(currentUser.email || '');
                setEditAdminPhone(currentUser.phone || '');
                setEditAdminCompany(currentUser.company || 'Menon Freight Carriers Kerala');
                setEditAdminHub(currentUser.hub || 'Willingdon Island Port Hub, Kochi');
                setIsEditingProfile(true);
              }}
              className="w-full h-14 px-4 flex items-center justify-between text-left hover:bg-[var(--dv)]/40 transition-colors"
            >
              <div className="flex items-center gap-3">
                <div className="w-8 h-8 rounded-lg bg-[var(--acs)] text-[var(--ac)] grid place-items-center">
                  <User className="w-4 h-4" />
                </div>
                <div>
                  <b className="font-semibold text-sm block">Edit Admin Profile</b>
                  <span className="text-xs text-[var(--tx2)]">Name, Email, Phone & Hub</span>
                </div>
              </div>
              <ChevronRight className="w-4 h-4 text-[var(--tx2)]" />
            </button>

            <button
              type="button"
              onClick={() => setAppStage('onboarding')}
              className="w-full h-14 px-4 flex items-center justify-between text-left hover:bg-[var(--dv)]/40 transition-colors"
            >
              <div className="flex items-center gap-3">
                <div className="w-8 h-8 rounded-lg bg-[var(--acs)] text-[var(--ac)] grid place-items-center">
                  <HelpCircle className="w-4 h-4" />
                </div>
                <div>
                  <b className="font-semibold text-sm block">Welcome Tour & Guide</b>
                  <span className="text-xs text-[var(--tx2)]">View Dispatcher Onboarding Slides</span>
                </div>
              </div>
              <ChevronRight className="w-4 h-4 text-[var(--tx2)]" />
            </button>
          </div>

          <span className="text-xs font-bold text-[var(--tx2)] uppercase tracking-wider ml-1">
            {t('Preferences')}
          </span>
          <div className="bg-[var(--surf)] rounded-2xl border border-[var(--dv)] overflow-hidden flex flex-col">
            {/* Language */}
            <button
              type="button"
              onClick={() => {
                onOpenBottomSheet(
                  t('Language'),
                  <div className="flex flex-col gap-2 mt-2">
                    {[
                      { code: 'en', label: 'English' },
                      { code: 'ml', label: 'മലയാളം' },
                    ].map((item) => (
                      <button
                        key={item.code}
                        type="button"
                        onClick={() => {
                          onSetLang(item.code as Language);
                          onCloseBottomSheet();
                        }}
                        className="h-13 px-4 rounded-xl flex items-center justify-between font-semibold text-sm bg-[var(--bg)]"
                      >
                        <span>{item.label}</span>
                        {lang === item.code && <Check className="w-5 h-5 text-[var(--ac)]" />}
                      </button>
                    ))}
                  </div>
                );
              }}
              className="h-14 px-4 flex items-center justify-between border-b border-[var(--dv)] hover:bg-[var(--dv)]/40"
            >
              <div className="flex items-center gap-3">
                <div className="w-8 h-8 rounded-lg bg-[var(--acs)] text-[var(--ac)] grid place-items-center">
                  <Globe className="w-4 h-4" />
                </div>
                <span className="font-semibold text-sm">{t('Language')}</span>
              </div>
              <div className="flex items-center gap-1.5 text-xs text-[var(--tx2)]">
                <span>{lang === 'ml' ? 'മലയാളം' : 'English'}</span>
                <ChevronRight className="w-4 h-4" />
              </div>
            </button>

            {/* Appearance */}
            <button
              type="button"
              onClick={() => {
                onOpenBottomSheet(
                  t('Appearance'),
                  <div className="flex flex-col gap-2 mt-2">
                    {[
                      { code: 'light', label: 'Light' },
                      { code: 'dark', label: 'Dark' },
                      { code: 'system', label: 'System' },
                    ].map((item) => (
                      <button
                        key={item.code}
                        type="button"
                        onClick={() => {
                          onSetTheme(item.code as ThemeMode);
                          onCloseBottomSheet();
                        }}
                        className="h-13 px-4 rounded-xl flex items-center justify-between font-semibold text-sm bg-[var(--bg)]"
                      >
                        <span>{item.label}</span>
                        {theme === item.code && <Check className="w-5 h-5 text-[var(--ac)]" />}
                      </button>
                    ))}
                  </div>
                );
              }}
              className="h-14 px-4 flex items-center justify-between border-b border-[var(--dv)] hover:bg-[var(--dv)]/40"
            >
              <div className="flex items-center gap-3">
                <div className="w-8 h-8 rounded-lg bg-[var(--acs)] text-[var(--ac)] grid place-items-center">
                  <Moon className="w-4 h-4" />
                </div>
                <span className="font-semibold text-sm">{t('Appearance')}</span>
              </div>
              <div className="flex items-center gap-1.5 text-xs text-[var(--tx2)] capitalize">
                <span>{theme}</span>
                <ChevronRight className="w-4 h-4" />
              </div>
            </button>

            {/* Large text */}
            <div className="h-14 px-4 flex items-center justify-between border-b border-[var(--dv)]">
              <div className="flex items-center gap-3">
                <div className="w-8 h-8 rounded-lg bg-[var(--acs)] text-[var(--ac)] grid place-items-center">
                  <Type className="w-4 h-4" />
                </div>
                <span className="font-semibold text-sm">{t('Large text')}</span>
              </div>
              <button
                type="button"
                onClick={onToggleLargeText}
                className={`w-12 h-7 rounded-full p-0.5 transition-colors ${
                  isLargeText ? 'bg-[var(--ac)]' : 'bg-[var(--dv)]'
                }`}
                aria-label="Toggle large text"
              >
                <div
                  className={`w-6 h-6 rounded-full bg-white shadow-xs transition-transform ${
                    isLargeText ? 'translate-x-5' : 'translate-x-0'
                  }`}
                />
              </button>
            </div>

            {/* Sound */}
            <div className="h-14 px-4 flex items-center justify-between">
              <div className="flex items-center gap-3">
                <div className="w-8 h-8 rounded-lg bg-[var(--acs)] text-[var(--ac)] grid place-items-center">
                  <Volume2 className="w-4 h-4" />
                </div>
                <span className="font-semibold text-sm">
                  {t('Notification sound')}
                </span>
              </div>
              <button
                type="button"
                onClick={onToggleSound}
                className={`w-12 h-7 rounded-full p-0.5 transition-colors ${
                  isSoundEnabled ? 'bg-[var(--ac)]' : 'bg-[var(--dv)]'
                }`}
                aria-label="Toggle notification sound"
              >
                <div
                  className={`w-6 h-6 rounded-full bg-white shadow-xs transition-transform ${
                    isSoundEnabled ? 'translate-x-5' : 'translate-x-0'
                  }`}
                />
              </button>
            </div>
          </div>

          {/* Sign Out */}
          <div className="bg-[var(--surf)] rounded-2xl border border-[var(--dv)] overflow-hidden mt-1">
            <button
              type="button"
              onClick={() => {
                onOpenDialog({
                  title: 'Sign out?',
                  description: 'You will need your password to log in again.',
                  confirmText: t('Sign out'),
                  isDestructive: true,
                  onConfirm: () => {
                    setCurrentUser(null);
                  },
                });
              }}
              className="w-full h-14 px-4 flex items-center gap-3 text-[var(--er)] font-semibold text-sm hover:bg-[var(--ers)]/40 transition-colors"
            >
              <div className="w-8 h-8 rounded-lg bg-[var(--ers)] text-[var(--er)] grid place-items-center">
                <LogOut className="w-4 h-4" />
              </div>
              <span>{t('Sign out')}</span>
            </button>
          </div>
        </div>

        {/* Bottom Nav */}
        <div className="h-16 flex border-t border-[var(--dv)] bg-[var(--surf)] flex-none">
          {renderBottomNav()}
        </div>
      </div>
    );
  }

  /* ---------------- TAB 1: SHIPMENTS OVERVIEW (HOME) ---------------- */
  const countWaiting = store.shipments.filter((s) => s.status === 'assigned').length;
  const countTrip = store.shipments.filter((s) =>
    ['accepted', 'loading', 'transit', 'arriving'].includes(s.status)
  ).length;
  const countDelivered = store.shipments.filter(
    (s) => s.status === 'delivered'
  ).length;

  const q = searchQuery.toLowerCase().trim();
  const filteredShipments = store.shipments
    .filter((s) => {
      if (statusFilter === 'assigned') return s.status === 'assigned';
      if (statusFilter === 'trip')
        return ['accepted', 'loading', 'transit', 'arriving'].includes(s.status);
      if (statusFilter === 'delivered') return s.status === 'delivered';
      if (statusFilter === 'issue')
        return ['declined', 'cancelled'].includes(s.status);
      return true;
    })
    .filter((s) => {
      if (!q) return true;
      const d = store.getUser(s.driverId);
      const text = `${s.code} ${s.from} ${s.to} ${s.goods} ${d?.name || ''}`.toLowerCase();
      return text.includes(q);
    });

  const unreadCount = store.notifications.filter(
    (n) => !n.read && n.to === 'a1'
  ).length;

  function renderBottomNav() {
    return (
      <>
        <button
          type="button"
          onClick={() => setActiveTab('home')}
          className={`flex-1 flex flex-col items-center justify-center gap-0.5 text-xs font-semibold ${
            activeTab === 'home' ? 'text-[var(--ac)]' : 'text-[var(--tx2)]'
          }`}
        >
          <div
            className={`w-12 h-7 rounded-full grid place-items-center ${
              activeTab === 'home' ? 'bg-[var(--acs)]' : ''
            }`}
          >
            <Box className="w-5 h-5" />
          </div>
          <span>{t('Shipments')}</span>
        </button>
        <button
          type="button"
          onClick={() => setActiveTab('new')}
          className={`flex-1 flex flex-col items-center justify-center gap-0.5 text-xs font-semibold ${
            activeTab === 'new' ? 'text-[var(--ac)]' : 'text-[var(--tx2)]'
          }`}
        >
          <div
            className={`w-12 h-7 rounded-full grid place-items-center ${
              activeTab === 'new' ? 'bg-[var(--acs)]' : ''
            }`}
          >
            <Plus className="w-5 h-5" />
          </div>
          <span>{t('New job')}</span>
        </button>
        <button
          type="button"
          onClick={() => setActiveTab('drivers')}
          className={`flex-1 flex flex-col items-center justify-center gap-0.5 text-xs font-semibold ${
            activeTab === 'drivers' ? 'text-[var(--ac)]' : 'text-[var(--tx2)]'
          }`}
        >
          <div
            className={`w-12 h-7 rounded-full grid place-items-center ${
              activeTab === 'drivers' ? 'bg-[var(--acs)]' : ''
            }`}
          >
            <Users className="w-5 h-5" />
          </div>
          <span>{t('Drivers')}</span>
        </button>
        <button
          type="button"
          onClick={() => setActiveTab('profile')}
          className={`flex-1 flex flex-col items-center justify-center gap-0.5 text-xs font-semibold ${
            activeTab === 'profile' ? 'text-[var(--ac)]' : 'text-[var(--tx2)]'
          }`}
        >
          <div
            className={`w-12 h-7 rounded-full grid place-items-center ${
              activeTab === 'profile' ? 'bg-[var(--acs)]' : ''
            }`}
          >
            <User className="w-5 h-5" />
          </div>
          <span>{t('Profile')}</span>
        </button>
      </>
    );
  }

  return (
    <div className="flex-1 flex flex-col bg-[var(--bg)] anim-fade">
      {/* Header */}
      <div className="h-14 flex items-center justify-between px-4 border-b border-[var(--dv)] bg-[var(--surf)] flex-none">
        <h1 className="text-xl font-bold tracking-tight">{t('Shipments')}</h1>
        <button
          type="button"
          onClick={() => setIsViewingNotifications(true)}
          className="w-10 h-10 rounded-xl grid place-items-center text-[var(--tx)] relative hover:bg-[var(--dv)]"
          aria-label="Notifications"
        >
          <Bell className="w-5 h-5" />
          {unreadCount > 0 && (
            <span className="absolute top-2 right-2 w-4 h-4 rounded-full bg-[var(--er)] text-white text-[10px] font-bold grid place-items-center">
              {unreadCount}
            </span>
          )}
        </button>
      </div>

      {/* Main Content Area */}
      <div className="flex-1 p-4 overflow-y-auto flex flex-col gap-3.5 no-scrollbar">
        {/* Counts Strip */}
        <div className="grid grid-cols-3 gap-2">
          <div className="bg-[var(--surf)] p-3 rounded-2xl border border-[var(--dv)] shadow-xs">
            <b className="text-2xl font-bold font-mono block text-[var(--amber)]">
              {countWaiting}
            </b>
            <small className="text-xs text-[var(--tx2)] font-semibold">
              {t('Waiting')}
            </small>
          </div>
          <div className="bg-[var(--surf)] p-3 rounded-2xl border border-[var(--dv)] shadow-xs">
            <b className="text-2xl font-bold font-mono block text-[var(--ac)]">
              {countTrip}
            </b>
            <small className="text-xs text-[var(--tx2)] font-semibold">
              {t('On trip')}
            </small>
          </div>
          <div className="bg-[var(--surf)] p-3 rounded-2xl border border-[var(--dv)] shadow-xs">
            <b className="text-2xl font-bold font-mono block text-[var(--green)]">
              {countDelivered}
            </b>
            <small className="text-xs text-[var(--tx2)] font-semibold">
              {t('Delivered')}
            </small>
          </div>
        </div>

        {/* Search Bar */}
        <div className="h-12 px-3 rounded-xl bg-[var(--surf)] border border-[var(--dv)] flex items-center gap-2 text-[var(--tx2)] focus-within:border-[var(--ac)] transition-colors shadow-xs">
          <Search className="w-4 h-4 flex-none" />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="Search shipment, driver, place…"
            className="flex-1 bg-transparent text-sm text-[var(--tx)] outline-none"
          />
        </div>

        {/* Filter Chips */}
        <div className="flex gap-2 overflow-x-auto no-scrollbar pb-0.5">
          {[
            { key: 'all', label: t('All') },
            { key: 'assigned', label: t('Waiting') },
            { key: 'trip', label: t('On trip') },
            { key: 'delivered', label: t('Delivered') },
            { key: 'issue', label: t('Issues') },
          ].map((chip) => (
            <button
              key={chip.key}
              type="button"
              onClick={() =>
                setStatusFilter(
                  chip.key as 'all' | 'assigned' | 'trip' | 'delivered' | 'issue'
                )
              }
              className={`h-9 px-4 rounded-full text-xs font-bold whitespace-nowrap transition-all ${
                statusFilter === chip.key
                  ? 'bg-[var(--ac)] text-white shadow-xs'
                  : 'bg-[var(--surf)] border border-[var(--dv)] text-[var(--tx2)] hover:text-[var(--tx)]'
              }`}
            >
              {chip.label}
            </button>
          ))}
        </div>

        {/* Shipments List */}
        <div className="bg-[var(--surf)] rounded-2xl border border-[var(--dv)] overflow-hidden divide-y divide-[var(--dv)] shadow-xs">
          {filteredShipments.length > 0 ? (
            filteredShipments.map((s) => {
              const d = store.getUser(s.driverId);
              return (
                <button
                  key={s.id}
                  type="button"
                  onClick={() => setActiveShipmentId(s.id)}
                  className="w-full p-3.5 flex items-center justify-between text-left hover:bg-[var(--bg)] active:bg-[var(--dv)]/40 transition-colors"
                >
                  <div className="min-w-0 flex-1 pr-3">
                    <b className="text-sm font-bold text-[var(--tx)] block truncate">
                      {s.from} to {s.to}
                    </b>
                    <small className="text-xs text-[var(--tx2)] block truncate">
                      {s.code} · {d ? d.name : 'No driver assigned'}
                    </small>
                  </div>
                  {getStatusChip(s.status)}
                </button>
              );
            })
          ) : (
            <div className="p-8 text-center text-[var(--tx2)] flex flex-col items-center gap-1.5">
              <Box className="w-8 h-8 stroke-1 opacity-50" />
              <b className="text-sm font-semibold text-[var(--tx)]">
                No shipments found
              </b>
              <span className="text-xs">Try another filter or search phrase.</span>
            </div>
          )}
        </div>
      </div>

      {/* Bottom Nav */}
      <div className="h-16 flex border-t border-[var(--dv)] bg-[var(--surf)] flex-none">
        {renderBottomNav()}
      </div>
    </div>
  );
};
