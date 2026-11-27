import React, { useState } from 'react';
import {
  Truck,
  Check,
  X,
  Phone,
  Navigation,
  Box,
  Clock,
  MapPin,
  Shield,
  User,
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
  Delete,
  HelpCircle,
} from 'lucide-react';
import {
  User as UserType,
  Shipment,
  ShipmentStatus,
  ThemeMode,
  Language,
  NotificationItem,
} from '../types';
import { translate } from '../i18n/translations';
import { useVahanStore, pushNotification } from '../services/store';
import { playKeypadClick } from '../services/sound';
import { SplashScreen } from './SplashScreen';
import { OnboardingScreen } from './OnboardingScreen';

interface DriverAppProps {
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

export const DriverApp: React.FC<DriverAppProps> = ({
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
    return store.users.find((u) => u.id === 'd1') || null;
  });

  // Stage flow: 'splash' | 'onboarding' | 'main'
  const [appStage, setAppStage] = useState<'splash' | 'onboarding' | 'main'>('main');

  // Navigation Stack: 'login' | 'register' | 'waiting' | 'home' | 'job' | 'details' | 'notifications'
  const [screen, setScreen] = useState<string>('home');
  const [activeJobId, setActiveJobId] = useState<number | null>(null);
  const [activeTab, setActiveTab] = useState<'home' | 'profile'>('home');
  const [jobSegment, setJobSegment] = useState<'new' | 'active' | 'done'>('new');

  // Form states
  const [loginIdent, setLoginIdent] = useState('9847012345');
  const [loginPin, setLoginPin] = useState('1234');
  const [showPassword, setShowPassword] = useState(false);
  const [formError, setFormError] = useState('');

  // Register form
  const [regName, setRegName] = useState('');
  const [regPhone, setRegPhone] = useState('');
  const [regVehicle, setRegVehicle] = useState('');
  const [regPin, setRegPin] = useState('');

  // OTP State for arriving job
  const [otpInput, setOtpInput] = useState('');
  const [otpError, setOtpError] = useState('');
  const [otpShake, setOtpShake] = useState(false);

  // Edit profile state
  const [editName, setEditName] = useState('');
  const [editVehicle, setEditVehicle] = useState('');
  const [editLicence, setEditLicence] = useState('');

  const t = (k: string) => translate(lang, k);

  const formatClock = (ts: number) =>
    new Date(ts).toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });

  const getStatusChip = (status: ShipmentStatus) => {
    switch (status) {
      case 'assigned':
        return (
          <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold bg-[var(--ambers)] text-[var(--amber)]">
            <Clock className="w-3.5 h-3.5" />
            {t('New')}
          </span>
        );
      case 'accepted':
      case 'loading':
      case 'transit':
        return (
          <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold bg-[var(--acs)] text-[var(--ac)]">
            <Truck className="w-3.5 h-3.5" />
            {t(status === 'loading' ? 'Loading' : 'On trip')}
          </span>
        );
      case 'arriving':
        return (
          <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold bg-[var(--ambers)] text-[var(--amber)]">
            <MapPin className="w-3.5 h-3.5" />
            {t('Arriving')}
          </span>
        );
      case 'delivered':
        return (
          <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold bg-[var(--greens)] text-[var(--green)]">
            <Check className="w-3.5 h-3.5" />
            {t('Delivered')}
          </span>
        );
      case 'declined':
      case 'cancelled':
        return (
          <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold bg-[var(--ers)] text-[var(--er)]">
            <X className="w-3.5 h-3.5" />
            {t(status === 'declined' ? 'Declined' : 'Cancelled')}
          </span>
        );
      default:
        return null;
    }
  };

  // Helper to open Google Maps URL
  const openGoogleMaps = (url: string) => {
    window.open(url, '_blank', 'noopener');
  };

  /* ---------------- SPLASH SCREEN ---------------- */
  if (appStage === 'splash') {
    return (
      <SplashScreen
        role="driver"
        lang={lang}
        onFinish={() => setAppStage('onboarding')}
      />
    );
  }

  /* ---------------- ONBOARDING SCREENS ---------------- */
  if (appStage === 'onboarding') {
    return (
      <OnboardingScreen
        role="driver"
        lang={lang}
        onComplete={() => setAppStage('main')}
      />
    );
  }

  /* ---------------- SCREEN 1: LOGIN ---------------- */
  if (!currentUser || screen === 'login') {
    return (
      <div className="flex-1 p-5 flex flex-col justify-center gap-4 bg-[var(--bg)] anim-fade">
        <div className="flex flex-col items-center gap-2 mb-4">
          <div className="w-16 h-16 rounded-2xl bg-[var(--ac)] grid place-items-center text-white shadow-md">
            <Truck className="w-9 h-9" />
          </div>
          <h1 className="text-3xl font-extrabold tracking-tight">Vahan</h1>
          <p className="text-[var(--tx2)] text-sm">
            {lang === 'ml' ? 'കേരള ലോറി സർവീസ് ഡിസ്പാച്ച്' : 'Kerala Truck Fleet Dispatch'}
          </p>
        </div>

        <div className="flex flex-col gap-1 text-sm font-semibold text-[var(--tx2)]">
          <label htmlFor="login-phone">{t('Phone or email')}</label>
          <input
            id="login-phone"
            type="text"
            value={loginIdent}
            onChange={(e) => setLoginIdent(e.target.value)}
            className="h-13 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3.5 text-base text-[var(--tx)] font-medium focus:border-[var(--ac)] outline-none"
            placeholder="9847012345"
          />
        </div>

        <div className="flex flex-col gap-1 text-sm font-semibold text-[var(--tx2)]">
          <label htmlFor="login-pin">{t('PIN or password')}</label>
          <div className="relative">
            <input
              id="login-pin"
              type={showPassword ? 'text' : 'password'}
              value={loginPin}
              onChange={(e) => setLoginPin(e.target.value)}
              className="h-13 w-full rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3.5 pr-12 text-base text-[var(--tx)] font-medium focus:border-[var(--ac)] outline-none"
              placeholder="••••"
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

        {formError && (
          <p className="text-[var(--er)] text-sm font-medium" role="alert">
            {formError}
          </p>
        )}

        <button
          type="button"
          onClick={() => {
            const res = store.login(loginIdent, loginPin);
            if (res.error) {
              setFormError(res.error);
            } else if (res.user) {
              setFormError('');
              if (res.user.status === 'pending') {
                setCurrentUser(res.user);
                setScreen('waiting');
              } else {
                setCurrentUser(res.user);
                setScreen('home');
                onShowToast(`${t('Hello')}, ${res.user.name}`);
              }
            }
          }}
          className="h-14 rounded-2xl bg-[var(--ac)] text-white font-bold text-lg grid place-items-center hover:opacity-95 active:scale-97 transition-all mt-1"
        >
          {t('Log in')}
        </button>

        <button
          type="button"
          onClick={() => {
            setFormError('');
            setScreen('register');
          }}
          className="h-12 text-[var(--ac)] font-semibold text-sm grid place-items-center"
        >
          {lang === 'ml' ? 'പുതിയ ഡ്രൈവർ? രജിസ്റ്റർ ചെയ്യുക' : 'New driver? Register'}
        </button>

        <button
          type="button"
          onClick={() => setAppStage('onboarding')}
          className="text-xs font-semibold text-[var(--ac)] text-center py-1 hover:underline"
        >
          {lang === 'ml' ? 'ആപ്പ് ഗൈഡ് കാണുക' : 'View Driver Onboarding Tour'}
        </button>
      </div>
    );
  }

  /* ---------------- SCREEN 2: REGISTRATION ---------------- */
  if (screen === 'register') {
    return (
      <div className="flex-1 flex flex-col bg-[var(--bg)] anim-fade">
        <div className="flex items-center gap-2 p-3 border-b border-[var(--dv)]">
          <button
            type="button"
            onClick={() => setScreen('login')}
            className="w-10 h-10 rounded-xl grid place-items-center hover:bg-[var(--dv)]"
            aria-label="Back"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <h2 className="text-lg font-bold">
            {lang === 'ml' ? 'ഡ്രൈവർ രജിസ്ട്രേഷൻ' : 'Register as driver'}
          </h2>
        </div>

        <div className="flex-1 p-4 overflow-y-auto flex flex-col gap-3">
          <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
            Full name
            <input
              type="text"
              value={regName}
              onChange={(e) => setRegName(e.target.value)}
              className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3 text-base text-[var(--tx)] focus:border-[var(--ac)] outline-none"
              placeholder="e.g. Raju Kurian"
            />
          </label>

          <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
            {t('Phone number')}
            <input
              type="tel"
              maxLength={10}
              value={regPhone}
              onChange={(e) => setRegPhone(e.target.value)}
              className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3 text-base text-[var(--tx)] focus:border-[var(--ac)] outline-none"
              placeholder="10 digits"
            />
          </label>

          <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
            Vehicle number
            <input
              type="text"
              value={regVehicle}
              onChange={(e) => setRegVehicle(e.target.value)}
              className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3 text-base text-[var(--tx)] focus:border-[var(--ac)] outline-none uppercase"
              placeholder="KL 07 AB 1234"
            />
          </label>

          <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
            PIN (4 to 6 digits)
            <input
              type="password"
              maxLength={6}
              value={regPin}
              onChange={(e) => setRegPin(e.target.value)}
              className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--surf)] px-3 text-base text-[var(--tx)] focus:border-[var(--ac)] outline-none"
              placeholder="4-6 digits"
            />
          </label>

          {formError && (
            <p className="text-[var(--er)] text-xs font-medium" role="alert">
              {formError}
            </p>
          )}

          <button
            type="button"
            onClick={() => {
              if (
                !regName ||
                !/^\d{10}$/.test(regPhone) ||
                !regVehicle ||
                !/^\d{4,6}$/.test(regPin)
              ) {
                setFormError(
                  'Fill all fields. Phone needs 10 digits and PIN 4 to 6 digits.'
                );
                return;
              }
              const res = store.registerDriver(
                regName,
                regPhone,
                regVehicle,
                regPin
              );
              if (res.error) {
                setFormError(res.error);
              } else if (res.user) {
                setCurrentUser(res.user);
                setScreen('waiting');
              }
            }}
            className="h-13 rounded-2xl bg-[var(--ac)] text-white font-bold text-base grid place-items-center hover:opacity-95 active:scale-97 transition-all mt-2"
          >
            {t('Register')}
          </button>
        </div>
      </div>
    );
  }

  /* ---------------- SCREEN 3: WAITING FOR APPROVAL ---------------- */
  if (screen === 'waiting') {
    const isApproved = currentUser?.status === 'active';

    return (
      <div className="flex-1 p-6 flex flex-col justify-center items-center text-center gap-4 bg-[var(--bg)] anim-fade">
        <div
          className={`w-20 h-20 rounded-3xl grid place-items-center ${
            isApproved
              ? 'bg-[var(--greens)] text-[var(--green)]'
              : 'bg-[var(--ambers)] text-[var(--amber)] anim-pulse'
          }`}
        >
          {isApproved ? <Check className="w-10 h-10" /> : <Clock className="w-10 h-10" />}
        </div>

        <h2 className="text-2xl font-bold">
          {isApproved ? 'Account approved' : t('Waiting for approval')}
        </h2>

        <p className="text-[var(--tx2)] text-sm max-w-[280px] leading-relaxed">
          {isApproved
            ? 'Your account has been verified by the fleet owner. You can start driving now.'
            : 'The office will approve your account soon. This screen updates by itself.'}
        </p>

        <button
          type="button"
          onClick={() => {
            if (isApproved) {
              setScreen('home');
            } else {
              setScreen('login');
              setCurrentUser(null);
            }
          }}
          className="h-13 px-8 rounded-2xl bg-[var(--ac)] text-white font-bold text-base grid place-items-center hover:opacity-95 active:scale-97 transition-all mt-2"
        >
          {isApproved ? t('Jobs') : t('Back to log in')}
        </button>
      </div>
    );
  }

  /* ---------------- SCREEN 5: NOTIFICATIONS INBOX ---------------- */
  if (screen === 'notifications') {
    const userNotifs = store.notifications.filter(
      (n) => n.to === currentUser.id
    );

    return (
      <div className="flex-1 flex flex-col bg-[var(--bg)] anim-fade">
        <div className="flex items-center justify-between p-3 border-b border-[var(--dv)]">
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => setScreen('home')}
              className="w-10 h-10 rounded-xl grid place-items-center hover:bg-[var(--dv)]"
              aria-label="Back"
            >
              <ArrowLeft className="w-5 h-5" />
            </button>
            <h2 className="text-lg font-bold">{t('Notifications')}</h2>
          </div>
          {userNotifs.some((n) => !n.read) && (
            <button
              type="button"
              onClick={() => store.markAllNotificationsRead(currentUser.id, false)}
              className="text-xs font-semibold text-[var(--ac)] hover:underline px-2"
            >
              Mark all read
            </button>
          )}
        </div>

        <div className="flex-1 p-3 overflow-y-auto flex flex-col gap-2">
          {userNotifs.length > 0 ? (
            userNotifs.map((n) => (
              <div
                key={n.id}
                onClick={() => {
                  n.read = true;
                  if (n.ship) {
                    setActiveJobId(n.ship);
                    setScreen('job');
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
                      {formatClock(n.ts)}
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
              <span className="text-xs">New dispatch alerts will appear here.</span>
            </div>
          )}
        </div>
      </div>
    );
  }

  /* ---------------- SCREEN 6: JOB DETAIL ---------------- */
  if (screen === 'job' && activeJobId) {
    const job = store.getShipment(activeJobId);
    if (!job) {
      return (
        <div className="p-4">
          <button onClick={() => setScreen('home')}>Back</button>
        </div>
      );
    }

    const unreadCount = store.notifications.filter(
      (n) => !n.read && n.to === currentUser.id
    ).length;

    return (
      <div className="flex-1 flex flex-col bg-[var(--bg)] anim-fade">
        {/* Top App Bar */}
        <div className="h-14 flex items-center justify-between px-3 border-b border-[var(--dv)] bg-[var(--surf)] flex-none">
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => {
                setOtpInput('');
                setOtpError('');
                setScreen('home');
              }}
              className="w-10 h-10 rounded-xl grid place-items-center hover:bg-[var(--dv)] active:scale-95"
              aria-label="Back to jobs"
            >
              <ArrowLeft className="w-5 h-5" />
            </button>
            <h2 className="text-lg font-bold tracking-tight">{job.code}</h2>
          </div>
          <div className="flex items-center gap-1.5">
            {getStatusChip(job.status)}
            <button
              type="button"
              onClick={() => setScreen('notifications')}
              className="w-10 h-10 rounded-xl grid place-items-center text-[var(--tx)] relative"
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
        </div>

        {/* Scrollable Content */}
        <div className="flex-1 p-4 overflow-y-auto flex flex-col gap-4 no-scrollbar">
          {/* Route Card (hidden during OTP keypad for cleaner elderly focus) */}
          {job.status !== 'arriving' && (
            <div className="bg-[var(--surf)] rounded-2xl p-4 border border-[var(--dv)] shadow-xs">
              <div className="grid grid-cols-[20px_1fr] gap-x-3">
                <div className="flex flex-col items-center pt-1.5">
                  <div className="w-2.5 h-2.5 rounded-full border-2 border-[var(--ac)] flex-none" />
                  <div className="w-0.5 flex-1 bg-[var(--dv)] my-1 min-h-[22px]" />
                  <div className="w-2.5 h-2.5 rounded-xs bg-[var(--ac)] flex-none" />
                </div>
                <div className="flex flex-col gap-3">
                  <div>
                    <small className="text-[var(--tx2)] text-xs block">
                      {t('From')}
                    </small>
                    <b className="text-base font-bold text-[var(--tx)]">
                      {job.from}
                    </b>
                  </div>
                  <div>
                    <small className="text-[var(--tx2)] text-xs block">
                      {t('To')}
                    </small>
                    <b className="text-base font-bold text-[var(--tx)]">
                      {job.to}
                    </b>
                  </div>
                </div>
              </div>
            </div>
          )}

          {/* Load Details Card */}
          {job.status !== 'arriving' && (
            <div className="bg-[var(--surf)] rounded-2xl p-4 border border-[var(--dv)] flex flex-col gap-2.5">
              <div className="flex justify-between items-center text-sm">
                <span className="text-[var(--tx2)]">{t('Goods')}</span>
                <b className="font-semibold">{job.goods} · {job.weight}</b>
              </div>
              <div className="h-px bg-[var(--dv)]" />
              <div className="flex justify-between items-center text-sm">
                <div>
                  <span className="text-[var(--tx2)] block text-xs">
                    {t('Receiver')}
                  </span>
                  <b className="font-semibold">{job.receiver}</b>
                </div>
                <button
                  type="button"
                  onClick={() => onShowToast(`Calling ${job.receiver} (${job.rphone})`)}
                  className="w-10 h-10 rounded-xl bg-[var(--acs)] text-[var(--ac)] grid place-items-center hover:opacity-90 active:scale-95"
                  aria-label="Call receiver"
                >
                  <Phone className="w-5 h-5" />
                </button>
              </div>
              {job.notes && (
                <>
                  <div className="h-px bg-[var(--dv)]" />
                  <div className="text-xs text-[var(--tx2)]">
                    <span className="font-semibold block mb-0.5">Notes:</span>
                    {job.notes}
                  </div>
                </>
              )}
            </div>
          )}

          {/* DYNAMIC PRIMARY ACTION PANEL */}
          <div className="flex flex-col gap-3">
            {/* Status: ASSIGNED */}
            {job.status === 'assigned' && (
              <>
                <button
                  type="button"
                  onClick={() => {
                    store.acceptJob(job.id, currentUser);
                    onShowToast(t('Accept job'));
                  }}
                  className="h-14 rounded-2xl bg-[var(--ac)] text-white font-bold text-lg flex items-center justify-center gap-2 shadow-sm hover:opacity-95 active:scale-97 transition-all"
                >
                  <Check className="w-6 h-6 stroke-[2.5]" />
                  {t('Accept job')}
                </button>
                <button
                  type="button"
                  onClick={() => {
                    onOpenBottomSheet(
                      'Why can you not take this job?',
                      <div className="flex flex-col gap-2 mt-2">
                        {['Vehicle issue', 'Unwell', 'Other'].map((reason) => (
                          <button
                            key={reason}
                            type="button"
                            onClick={() => {
                              store.declineJob(job.id, reason);
                              onCloseBottomSheet();
                              setScreen('home');
                              onShowToast('Job declined');
                            }}
                            className="h-12 px-4 rounded-xl text-left font-semibold text-[var(--tx)] bg-[var(--bg)] hover:bg-[var(--dv)] transition-colors"
                          >
                            {reason}
                          </button>
                        ))}
                      </div>
                    );
                  }}
                  className="h-11 rounded-xl text-[var(--er)] font-semibold text-sm grid place-items-center"
                >
                  {t('Decline')}
                </button>
              </>
            )}

            {/* Status: ACCEPTED */}
            {job.status === 'accepted' && (
              <>
                <button
                  type="button"
                  onClick={() => {
                    onOpenDialog({
                      title: 'Start this trip?',
                      description:
                        'Vahan will share your location with the office only until you deliver. Google Maps opens with the route ready.',
                      confirmText: t('Start trip'),
                      onConfirm: () => {
                        store.startTrip(job.id, currentUser);
                        openGoogleMaps(
                          `https://www.google.com/maps/dir/?api=1&origin=${job.fromC.join(
                            ','
                          )}&destination=${job.toC.join(',')}&travelmode=driving`
                        );
                        onShowToast('Trip started & location sharing active');
                      },
                    });
                  }}
                  className="h-14 rounded-2xl bg-[var(--ac)] text-white font-bold text-lg flex items-center justify-center gap-2 shadow-sm hover:opacity-95 active:scale-97 transition-all"
                >
                  <Truck className="w-6 h-6" />
                  {t('Start trip')}
                </button>
                <button
                  type="button"
                  onClick={() => {
                    store.markLoading(job.id);
                    onShowToast('Marked as loading');
                  }}
                  className="h-11 rounded-xl text-[var(--ac)] font-semibold text-sm grid place-items-center"
                >
                  {t('Mark as loading')}
                </button>
              </>
            )}

            {/* Status: LOADING */}
            {job.status === 'loading' && (
              <button
                type="button"
                onClick={() => {
                  onOpenDialog({
                    title: 'Start this trip?',
                    description:
                      'Vahan will share your location with the office only until you deliver. Google Maps opens with the route ready.',
                    confirmText: t('Start trip'),
                    onConfirm: () => {
                      store.startTrip(job.id, currentUser);
                      openGoogleMaps(
                        `https://www.google.com/maps/dir/?api=1&origin=${job.fromC.join(
                          ','
                        )}&destination=${job.toC.join(',')}&travelmode=driving`
                      );
                      onShowToast('Trip started');
                    },
                  });
                }}
                className="h-14 rounded-2xl bg-[var(--ac)] text-white font-bold text-lg flex items-center justify-center gap-2 shadow-sm hover:opacity-95 active:scale-97 transition-all"
              >
                <Truck className="w-6 h-6" />
                {t('Start trip')}
              </button>
            )}

            {/* Status: IN TRANSIT */}
            {job.status === 'transit' && (
              <>
                <div className="flex items-center gap-2.5 p-3.5 rounded-2xl bg-[var(--acs)] text-[var(--ac)] font-semibold text-sm">
                  <span className="w-2.5 h-2.5 rounded-full bg-[var(--ac)] anim-pulse flex-none" />
                  <span>{t('Sharing your location with the office')}</span>
                </div>
                <button
                  type="button"
                  onClick={() => {
                    openGoogleMaps(
                      `https://www.google.com/maps/dir/?api=1&origin=${job.fromC.join(
                        ','
                      )}&destination=${job.toC.join(',')}&travelmode=driving`
                    );
                    onShowToast(t('Open Google Maps'));
                  }}
                  className="h-13 rounded-2xl bg-[var(--acs)] text-[var(--ac)] font-bold text-base flex items-center justify-center gap-2 active:scale-97 transition-transform"
                >
                  <Navigation className="w-5 h-5" />
                  {t('Open Google Maps')}
                </button>
                <button
                  type="button"
                  onClick={() => {
                    store.markArrived(job.id);
                    onShowToast(t('I have arrived'));
                  }}
                  className="h-14 rounded-2xl bg-[var(--ac)] text-white font-bold text-lg flex items-center justify-center gap-2 shadow-sm hover:opacity-95 active:scale-97 transition-all mt-1"
                >
                  <MapPin className="w-6 h-6" />
                  {t('I have arrived')}
                </button>
              </>
            )}

            {/* Status: ARRIVING (OTP Verification) */}
            {job.status === 'arriving' && (
              <div className="flex flex-col gap-4">
                {job.locked ? (
                  <div className="bg-[var(--ers)] text-[var(--er)] p-4 rounded-2xl text-center flex flex-col gap-2">
                    <b className="text-base font-bold">Too many wrong codes</b>
                    <p className="text-sm">
                      The office has been notified. Wait for dispatcher call.
                    </p>
                  </div>
                ) : (
                  <>
                    <div className="text-center">
                      <b className="text-xl font-bold block">{t('Enter OTP')}</b>
                      <p className="text-[var(--tx2)] text-xs mt-1">
                        Ask {job.receiver} for the 6-digit code sent via SMS.
                      </p>
                    </div>

                    {/* 6 Digit Box Display */}
                    <div
                      className={`grid grid-cols-6 gap-2 my-2 ${
                        otpShake ? 'anim-shake' : ''
                      }`}
                    >
                      {[0, 1, 2, 3, 4, 5].map((idx) => {
                        const char = otpInput[idx] || '';
                        const isFocused = idx === otpInput.length;
                        return (
                          <div
                            key={idx}
                            className={`h-14 rounded-xl border-2 grid place-items-center text-2xl font-bold font-mono transition-colors ${
                              isFocused
                                ? 'border-[var(--ac)] bg-[var(--surf)]'
                                : 'border-[var(--dv)] bg-[var(--surf)] text-[var(--tx)]'
                            }`}
                          >
                            {char}
                          </div>
                        );
                      })}
                    </div>

                    {otpError && (
                      <p
                        className="text-[var(--er)] text-xs font-semibold text-center"
                        role="alert"
                      >
                        {otpError}
                      </p>
                    )}

                    {/* Large Numeric Keypad for Elderly Drivers */}
                    <div className="grid grid-cols-3 gap-2 mt-2">
                      {[1, 2, 3, 4, 5, 6, 7, 8, 9].map((digit) => (
                        <button
                          key={digit}
                          type="button"
                          onClick={() => {
                            if (isSoundEnabled) playKeypadClick();
                            if (otpInput.length < 6) {
                              setOtpInput(otpInput + digit);
                              setOtpError('');
                            }
                          }}
                          className="h-14 rounded-2xl bg-[var(--surf)] border border-[var(--dv)] text-2xl font-bold text-[var(--tx)] grid place-items-center active:bg-[var(--acs)] active:scale-95 transition-all shadow-xs"
                        >
                          {digit}
                        </button>
                      ))}
                      <div />
                      <button
                        type="button"
                        onClick={() => {
                          if (isSoundEnabled) playKeypadClick();
                          if (otpInput.length < 6) {
                            setOtpInput(otpInput + '0');
                            setOtpError('');
                          }
                        }}
                        className="h-14 rounded-2xl bg-[var(--surf)] border border-[var(--dv)] text-2xl font-bold text-[var(--tx)] grid place-items-center active:bg-[var(--acs)] active:scale-95 transition-all shadow-xs"
                      >
                        0
                      </button>
                      <button
                        type="button"
                        onClick={() => {
                          if (isSoundEnabled) playKeypadClick();
                          setOtpInput(otpInput.slice(0, -1));
                          setOtpError('');
                        }}
                        className="h-14 rounded-2xl bg-[var(--surf)] border border-[var(--dv)] text-[var(--tx2)] grid place-items-center active:bg-[var(--acs)] active:scale-95 transition-all shadow-xs"
                        aria-label="Delete"
                      >
                        <Delete className="w-6 h-6" />
                      </button>
                    </div>

                    <button
                      type="button"
                      disabled={otpInput.length < 6}
                      onClick={() => {
                        const res = store.verifyOtp(job.id, otpInput);
                        if (res.isSuccess) {
                          onShowToast('Delivered successfully!');
                          setOtpInput('');
                          setOtpError('');
                        } else {
                          setOtpShake(true);
                          setTimeout(() => setOtpShake(false), 400);
                          setOtpError(res.errorMsg || 'Wrong OTP entered.');
                          setOtpInput('');
                        }
                      }}
                      className="h-14 rounded-2xl bg-[var(--ac)] text-white font-bold text-lg grid place-items-center shadow-sm disabled:opacity-40 disabled:pointer-events-none active:scale-97 transition-all mt-2"
                    >
                      {t('Confirm delivery')}
                    </button>
                  </>
                )}
              </div>
            )}

            {/* Status: DELIVERED */}
            {job.status === 'delivered' && (
              <div className="p-4 rounded-2xl bg-[var(--greens)] text-[var(--green)] flex items-center justify-center gap-2 font-bold text-base">
                <Check className="w-6 h-6 stroke-[2.5]" />
                {lang === 'ml' ? 'എത്തിച്ചു. നല്ല പ്രവർത്തനം.' : 'Delivered. Good work.'}
              </div>
            )}
          </div>

          {/* Timeline and Office Call (only when not in Arriving OTP view) */}
          {job.status !== 'arriving' && (
            <>
              <div className="bg-[var(--surf)] rounded-2xl p-4 border border-[var(--dv)]">
                <b className="block text-sm font-bold mb-3">{t('Timeline')}</b>
                <div className="flex flex-col">
                  {job.events.map((ev, idx) => (
                    <div
                      key={idx}
                      className="grid grid-cols-[20px_1fr_auto] gap-3 relative pb-4 last:pb-0"
                    >
                      {idx < job.events.length - 1 && (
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

              <button
                type="button"
                onClick={() => onShowToast('Calling Office (9446000001)…')}
                className="h-13 rounded-2xl bg-[var(--acs)] text-[var(--ac)] font-bold text-sm flex items-center justify-center gap-2 active:scale-97 transition-transform"
              >
                <Phone className="w-5 h-5" />
                {t('Call office')}
              </button>
            </>
          )}
        </div>
      </div>
    );
  }

  /* ---------------- SCREEN 7: PROFILE & SETTINGS ---------------- */
  if (activeTab === 'profile') {
    return (
      <div className="flex-1 flex flex-col bg-[var(--bg)] anim-fade">
        <div className="h-14 flex items-center px-4 border-b border-[var(--dv)] bg-[var(--surf)]">
          <h1 className="text-xl font-bold">{t('Profile')}</h1>
        </div>

        <div className="flex-1 p-4 overflow-y-auto flex flex-col gap-4 no-scrollbar">
          {/* Driver Card */}
          <div className="bg-[var(--surf)] p-4 rounded-2xl border border-[var(--dv)] flex items-center gap-3.5">
            <div className="w-16 h-16 rounded-full bg-[var(--acs)] text-[var(--ac)] font-bold text-2xl grid place-items-center flex-none">
              {currentUser.name
                .split(' ')
                .map((w) => w[0])
                .slice(0, 2)
                .join('')}
            </div>
            <div>
              <b className="text-lg font-bold text-[var(--tx)] block">
                {currentUser.name}
              </b>
              <span className="text-sm text-[var(--tx2)] font-mono">
                {currentUser.vehicle}
              </span>
            </div>
          </div>

          {/* Account Details Group */}
          <span className="text-xs font-bold text-[var(--tx2)] uppercase tracking-wider ml-1">
            {t('Account')}
          </span>
          <div className="bg-[var(--surf)] rounded-2xl border border-[var(--dv)] overflow-hidden divide-y divide-[var(--dv)]">
            <button
              type="button"
              onClick={() => {
                setEditName(currentUser.name);
                setEditVehicle(currentUser.vehicle || '');
                setEditLicence(currentUser.licence || '');
                onOpenBottomSheet(
                  t('Personal details'),
                  <div className="flex flex-col gap-3 mt-2">
                    <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
                      Full name
                      <input
                        type="text"
                        value={editName}
                        onChange={(e) => setEditName(e.target.value)}
                        className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--bg)] px-3 text-sm text-[var(--tx)]"
                      />
                    </label>
                    <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
                      Vehicle number
                      <input
                        type="text"
                        value={editVehicle}
                        onChange={(e) => setEditVehicle(e.target.value)}
                        className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--bg)] px-3 text-sm text-[var(--tx)] uppercase"
                      />
                    </label>
                    <label className="flex flex-col gap-1 text-xs font-semibold text-[var(--tx2)]">
                      Licence number
                      <input
                        type="text"
                        value={editLicence}
                        onChange={(e) => setEditLicence(e.target.value)}
                        className="h-12 rounded-xl border border-[var(--dv)] bg-[var(--bg)] px-3 text-sm text-[var(--tx)]"
                        placeholder="Optional"
                      />
                    </label>
                    <button
                      type="button"
                      onClick={() => {
                        store.updateUserProfile(currentUser.id, {
                          name: editName,
                          vehicle: editVehicle,
                          licence: editLicence,
                        });
                        setCurrentUser({
                          ...currentUser,
                          name: editName,
                          vehicle: editVehicle,
                          licence: editLicence,
                        });
                        onCloseBottomSheet();
                        onShowToast('Profile saved');
                      }}
                      className="h-12 rounded-xl bg-[var(--ac)] text-white font-bold text-sm grid place-items-center mt-2"
                    >
                      {t('Save changes')}
                    </button>
                  </div>
                );
              }}
              className="w-full h-14 px-4 flex items-center justify-between text-left hover:bg-[var(--dv)]/40 transition-colors"
            >
              <div className="flex items-center gap-3">
                <div className="w-8 h-8 rounded-lg bg-[var(--acs)] text-[var(--ac)] grid place-items-center">
                  <User className="w-4 h-4" />
                </div>
                <span className="font-semibold text-sm">
                  {t('Personal details')}
                </span>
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
                  <b className="font-semibold text-sm block">
                    {lang === 'ml' ? 'സ്വാഗത ഗൈഡ്' : 'Welcome Tour & Guide'}
                  </b>
                  <span className="text-xs text-[var(--tx2)]">
                    {lang === 'ml' ? 'ആപ്പ് ഉപയോഗ വിവരണം' : 'View Driver Onboarding Slides'}
                  </span>
                </div>
              </div>
              <ChevronRight className="w-4 h-4 text-[var(--tx2)]" />
            </button>
          </div>

          {/* Preferences Group */}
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

            {/* Large Text Switch */}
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

            {/* Sound Switch */}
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
                  description:
                    'You will need your PIN or phone number to sign in again.',
                  confirmText: t('Sign out'),
                  isDestructive: true,
                  onConfirm: () => {
                    setCurrentUser(null);
                    setScreen('login');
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
          <button
            type="button"
            onClick={() => setActiveTab('home')}
            className="flex-1 flex flex-col items-center justify-center gap-1 text-xs font-semibold text-[var(--tx2)] hover:text-[var(--ac)]"
          >
            <div className="w-12 h-7 rounded-full grid place-items-center">
              <Box className="w-5 h-5" />
            </div>
            <span>{t('Jobs')}</span>
          </button>
          <button
            type="button"
            onClick={() => setActiveTab('profile')}
            className="flex-1 flex flex-col items-center justify-center gap-1 text-xs font-semibold text-[var(--ac)]"
          >
            <div className="w-12 h-7 rounded-full bg-[var(--acs)] grid place-items-center">
              <User className="w-5 h-5" />
            </div>
            <span>{t('Profile')}</span>
          </button>
        </div>
      </div>
    );
  }

  /* ---------------- SCREEN 4: DRIVER HOME ---------------- */
  const myJobs = store.shipments.filter((s) => s.driverId === currentUser.id);
  const newJobs = myJobs.filter((s) => s.status === 'assigned');
  const activeJobs = myJobs.filter((s) =>
    ['accepted', 'loading', 'transit', 'arriving'].includes(s.status)
  );
  const doneJobs = myJobs.filter((s) =>
    ['delivered', 'cancelled'].includes(s.status)
  );

  const displayedJobs =
    jobSegment === 'new'
      ? newJobs
      : jobSegment === 'active'
      ? activeJobs
      : doneJobs;

  const unreadCount = store.notifications.filter(
    (n) => !n.read && n.to === currentUser.id
  ).length;

  return (
    <div className="flex-1 flex flex-col bg-[var(--bg)] anim-fade">
      {/* Top Header */}
      <div className="h-14 flex items-center justify-between px-4 border-b border-[var(--dv)] bg-[var(--surf)] flex-none">
        <div>
          <h1 className="text-xl font-bold tracking-tight">{t('Jobs')}</h1>
          <p className="text-xs text-[var(--tx2)] -mt-0.5">
            {t('Hello')}, {currentUser.name.split(' ')[0]}
          </p>
        </div>
        <button
          type="button"
          onClick={() => setScreen('notifications')}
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

      {/* Main Body */}
      <div className="flex-1 p-4 overflow-y-auto flex flex-col gap-3 no-scrollbar">
        {/* Segmented Control */}
        <div className="flex p-1 rounded-2xl bg-[var(--dv)] text-xs font-semibold">
          {[
            { key: 'new', label: t('New'), count: newJobs.length },
            { key: 'active', label: t('Active'), count: activeJobs.length },
            { key: 'done', label: t('Done'), count: doneJobs.length },
          ].map((tab) => (
            <button
              key={tab.key}
              type="button"
              onClick={() => setJobSegment(tab.key as 'new' | 'active' | 'done')}
              className={`flex-1 py-2.5 rounded-xl font-bold flex items-center justify-center gap-1.5 transition-all ${
                jobSegment === tab.key
                  ? 'bg-[var(--surf)] text-[var(--tx)] shadow-xs'
                  : 'text-[var(--tx2)] hover:text-[var(--tx)]'
              }`}
            >
              <span>{tab.label}</span>
              {tab.count > 0 && (
                <span
                  className={`text-[10px] px-1.5 py-0.2 rounded-full font-bold ${
                    jobSegment === tab.key
                      ? 'bg-[var(--acs)] text-[var(--ac)]'
                      : 'bg-black/10'
                  }`}
                >
                  {tab.count}
                </span>
              )}
            </button>
          ))}
        </div>

        {/* Job Cards */}
        {displayedJobs.length > 0 ? (
          displayedJobs.map((job) => (
            <div
              key={job.id}
              className="bg-[var(--surf)] rounded-2xl p-4 border border-[var(--dv)] shadow-xs flex flex-col gap-3"
            >
              <div
                onClick={() => {
                  setActiveJobId(job.id);
                  setScreen('job');
                }}
                className="cursor-pointer flex flex-col gap-2.5"
              >
                <div className="flex justify-between items-center">
                  <b className="text-base font-bold text-[var(--tx)] tracking-tight">
                    {job.code}
                  </b>
                  {getStatusChip(job.status)}
                </div>

                {/* Route Diagram */}
                <div className="grid grid-cols-[18px_1fr] gap-x-2.5 text-sm">
                  <div className="flex flex-col items-center pt-1">
                    <div className="w-2.5 h-2.5 rounded-full border-2 border-[var(--ac)] flex-none" />
                    <div className="w-0.5 flex-1 bg-[var(--dv)] my-0.5 min-h-[14px]" />
                    <div className="w-2.5 h-2.5 rounded-xs bg-[var(--ac)] flex-none" />
                  </div>
                  <div className="flex flex-col gap-1.5">
                    <div>
                      <small className="text-[var(--tx2)] text-[10px] uppercase font-bold block">
                        {t('From')}
                      </small>
                      <span className="font-bold">{job.from}</span>
                    </div>
                    <div>
                      <small className="text-[var(--tx2)] text-[10px] uppercase font-bold block">
                        {t('To')}
                      </small>
                      <span className="font-bold">{job.to}</span>
                    </div>
                  </div>
                </div>

                <div className="flex gap-3 text-xs text-[var(--tx2)] pt-1 border-t border-[var(--dv)]">
                  <span>{job.goods}</span>
                  <span>·</span>
                  <span>{job.weight}</span>
                </div>
              </div>

              {/* LOUD ACCEPT BUTTON ON NEW JOBS (Right on the home card) */}
              {job.status === 'assigned' && (
                <button
                  type="button"
                  onClick={() => {
                    store.acceptJob(job.id, currentUser);
                    onShowToast(t('Accept job'));
                  }}
                  className="h-12 rounded-xl bg-[var(--ac)] text-white font-bold text-sm flex items-center justify-center gap-2 hover:opacity-95 active:scale-97 transition-all mt-1"
                >
                  <Check className="w-5 h-5 stroke-[2.5]" />
                  {t('Accept job')}
                </button>
              )}
            </div>
          ))
        ) : (
          <div className="flex-1 flex flex-col items-center justify-center p-8 text-center text-[var(--tx2)] gap-2">
            <div className="w-16 h-16 rounded-2xl bg-[var(--surf)] border border-[var(--dv)] grid place-items-center text-[var(--tx2)] mb-1">
              <Box className="w-8 h-8 stroke-1" />
            </div>
            <b className="text-base font-semibold text-[var(--tx)]">
              {t('No jobs here')}
            </b>
            <span className="text-xs max-w-[200px]">
              {lang === 'ml'
                ? 'ഓഫീസിൽ നിന്നുള്ള പുതിയ ജോലികൾ ഇവിടെ കാണാം.'
                : 'New dispatch orders from the office will appear here.'}
            </span>
          </div>
        )}
      </div>

      {/* Bottom Navigation */}
      <div className="h-16 flex border-t border-[var(--dv)] bg-[var(--surf)] flex-none">
        <button
          type="button"
          onClick={() => setActiveTab('home')}
          className="flex-1 flex flex-col items-center justify-center gap-1 text-xs font-semibold text-[var(--ac)]"
        >
          <div className="w-12 h-7 rounded-full bg-[var(--acs)] grid place-items-center">
            <Box className="w-5 h-5" />
          </div>
          <span>{t('Jobs')}</span>
        </button>
        <button
          type="button"
          onClick={() => setActiveTab('profile')}
          className="flex-1 flex flex-col items-center justify-center gap-1 text-xs font-semibold text-[var(--tx2)] hover:text-[var(--ac)]"
        >
          <div className="w-12 h-7 rounded-full grid place-items-center">
            <User className="w-5 h-5" />
          </div>
          <span>{t('Profile')}</span>
        </button>
      </div>
    </div>
  );
};
