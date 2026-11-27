import React, { useState } from 'react';
import {
  Truck,
  Navigation,
  ShieldCheck,
  Zap,
  BatteryCharging,
  Clock,
  ArrowRight,
  Check,
  Layers,
} from 'lucide-react';
import { Role, Language } from '../types';
import { translate } from '../i18n/translations';

interface OnboardingScreenProps {
  role: Role;
  lang: Language;
  onComplete: () => void;
}

export const OnboardingScreen: React.FC<OnboardingScreenProps> = ({
  role,
  lang,
  onComplete,
}) => {
  const [slide, setSlide] = useState(0);

  const driverSlides = [
    {
      badge: <Zap className="w-8 h-8 text-[var(--ac)]" />,
      badgeBg: 'bg-[var(--acs)]',
      title: lang === 'ml' ? 'തൽക്ഷണ ജോലി വിതരണം' : 'Instant Job Dispatch',
      desc:
        lang === 'ml'
          ? 'ഫോൺ വിളികൾ ആവശ്യമില്ല. പുതിയ ലോറി ജോലികൾ നേരിട്ട് നിങ്ങളുടെ ഫോണിലേക്ക് നിമിഷങ്ങൾക്കകം എത്തുന്നു.'
          : 'No phone calls needed. New lorry loads are dispatched straight to your smartphone in under 30 seconds.',
      highlight:
        lang === 'ml'
          ? 'വലിയ ബട്ടൺ ടാപ്പിലൂടെ ജോലി സ്വീകരിക്കുക അല്ലെങ്കിൽ നിരസിക്കുക'
          : 'One-tap Accept or Decline with clear cargo details and drop-off point',
    },
    {
      badge: <Navigation className="w-8 h-8 text-[var(--ac)]" />,
      badgeBg: 'bg-[var(--acs)]',
      title: lang === 'ml' ? 'ഗൂഗിൾ മാപ്സ് വഴി ലൊക്കേഷൻ' : 'Google Maps Route & Live Tracking',
      desc:
        lang === 'ml'
          ? 'യാത്ര തുടങ്ങുമ്പോൾ ഗൂഗിൾ മാപ്സ് റൂട്ട് തയ്യാറാകും. നിങ്ങൾ യാത്ര ചെയ്യുമ്പോൾ മാത്രം ലൊക്കേഷൻ ഓഫീസിലേക്ക് പങ്കിടുന്നു.'
          : 'Start your trip and Google Maps opens immediately with turn-by-turn guidance. Location is shared only while In Transit.',
      note: (
        <div className="flex items-start gap-2 p-2.5 rounded-xl bg-[var(--ambers)]/70 text-[var(--amber)] text-xs text-left">
          <BatteryCharging className="w-4 h-4 flex-none mt-0.5" />
          <span>
            <b>Android Tip:</b> Please disable battery optimization for Vahan to ensure continuous highway GPS tracking.
          </span>
        </div>
      ),
    },
    {
      badge: <ShieldCheck className="w-8 h-8 text-[var(--green)]" />,
      badgeBg: 'bg-[var(--greens)]',
      title: lang === 'ml' ? 'സുരക്ഷിത ഒടിപി ഡെലിവറി' : 'Simple Receiver OTP Closeout',
      desc:
        lang === 'ml'
          ? 'സാധനങ്ങൾ കൈമാറുമ്പോൾ സ്വീകർത്താവിൽ നിന്നുള്ള 6 അക്ക കോഡ് നൽകുക. പേപ്പർ ബില്ലുകൾ ആവശ്യമില്ല.'
          : 'Enter the customer’s 6-digit receiver code upon delivery to close the trip instantly without paper slips.',
      highlight:
        lang === 'ml'
          ? '5 തെറ്റായ ശ്രമങ്ങളിൽ സ്വയം ലോക്കാകുന്ന സുരക്ഷിത സംവിധാനം'
          : '5-attempt rate-limiting protection with instant office notification',
    },
  ];

  const adminSlides = [
    {
      badge: <Layers className="w-8 h-8 text-[var(--ac)]" />,
      badgeBg: 'bg-[var(--acs)]',
      title: 'Unified Fleet Control',
      desc: 'Real-time visibility over every truck, driver, and active shipment across all Kerala national highways.',
      highlight: 'Live status counts (Waiting, On trip, Delivered) with instant search and filter chips',
    },
    {
      badge: <Clock className="w-8 h-8 text-[var(--ac)]" />,
      badgeBg: 'bg-[var(--acs)]',
      title: '30-Second Freight Dispatch',
      desc: 'Assign freight loads with origin, destination, weight, and driver in one fast form with zero phone calls.',
      highlight: 'Instant high-priority push notification delivered to driver phone under 5 seconds',
    },
    {
      badge: <ShieldCheck className="w-8 h-8 text-[var(--green)]" />,
      badgeBg: 'bg-[var(--greens)]',
      title: 'Verifiable Delivery & Telematics',
      desc: 'Track live Google Maps positions, remaining distance, and close deliveries with receiver OTP or logged audit override.',
      highlight: 'Resend OTP via SMS or override with mandatory reason recorded permanently in timeline',
    },
  ];

  const slides = role === 'driver' ? driverSlides : adminSlides;
  const current = slides[slide];

  return (
    <div className="flex-1 flex flex-col justify-between p-6 bg-[var(--bg)] anim-fade">
      {/* Top Bar with Skip */}
      <div className="flex justify-between items-center h-8">
        <span className="text-xs font-bold text-[var(--tx2)] uppercase tracking-wider">
          Step {slide + 1} of {slides.length}
        </span>
        <button
          type="button"
          onClick={onComplete}
          className="text-xs font-bold text-[var(--tx2)] hover:text-[var(--ac)] px-2 py-1"
        >
          {lang === 'ml' ? 'ഒഴിവാക്കുക' : 'Skip'}
        </button>
      </div>

      {/* Main Slide Content */}
      <div className="flex flex-col items-center text-center gap-4 my-auto max-w-[320px] mx-auto">
        <div
          className={`w-20 h-20 rounded-3xl ${current.badgeBg} grid place-items-center shadow-sm anim-pulse`}
        >
          {current.badge}
        </div>

        <h2 className="text-2xl font-extrabold tracking-tight text-[var(--tx)]">
          {current.title}
        </h2>

        <p className="text-sm text-[var(--tx2)] leading-relaxed">
          {current.desc}
        </p>

        {current.highlight && (
          <div className="p-3 rounded-xl bg-[var(--surf)] border border-[var(--dv)] text-xs font-semibold text-[var(--tx)] shadow-2xs">
            {current.highlight}
          </div>
        )}

        {current.note && current.note}
      </div>

      {/* Bottom Navigation & Indicator */}
      <div className="flex flex-col gap-4">
        {/* Pagination Dots */}
        <div className="flex justify-center gap-1.5">
          {slides.map((_, idx) => (
            <div
              key={idx}
              className={`h-2 rounded-full transition-all duration-300 ${
                idx === slide
                  ? 'w-6 bg-[var(--ac)]'
                  : 'w-2 bg-[var(--dv)]'
              }`}
            />
          ))}
        </div>

        {/* Action Button */}
        {slide < slides.length - 1 ? (
          <button
            type="button"
            onClick={() => setSlide(slide + 1)}
            className="h-14 rounded-2xl bg-[var(--ac)] text-white font-bold text-base flex items-center justify-center gap-2 hover:opacity-95 active:scale-97 transition-all shadow-sm"
          >
            <span>{lang === 'ml' ? 'അടുത്തത്' : 'Next'}</span>
            <ArrowRight className="w-5 h-5" />
          </button>
        ) : (
          <button
            type="button"
            onClick={onComplete}
            className="h-14 rounded-2xl bg-[var(--ac)] text-white font-bold text-base flex items-center justify-center gap-2 hover:opacity-95 active:scale-97 transition-all shadow-sm"
          >
            <Check className="w-5 h-5 stroke-[2.5]" />
            <span>{lang === 'ml' ? 'തുടങ്ങുക' : 'Get Started'}</span>
          </button>
        )}
      </div>
    </div>
  );
};
