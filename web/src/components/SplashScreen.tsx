import React, { useEffect } from 'react';
import { Truck } from 'lucide-react';
import { Role, Language } from '../types';
import { translate } from '../i18n/translations';

interface SplashScreenProps {
  role: Role;
  lang: Language;
  onFinish: () => void;
}

export const SplashScreen: React.FC<SplashScreenProps> = ({
  role,
  lang,
  onFinish,
}) => {
  useEffect(() => {
    const timer = setTimeout(() => {
      onFinish();
    }, 1800);
    return () => clearTimeout(timer);
  }, [onFinish]);

  const t = (k: string) => translate(lang, k);

  return (
    <div
      onClick={onFinish}
      className="flex-1 flex flex-col items-center justify-between p-8 bg-[var(--bg)] cursor-pointer select-none anim-fade"
      role="banner"
    >
      <div />

      <div className="flex flex-col items-center gap-4 text-center">
        <div className="w-22 h-22 rounded-3xl bg-[var(--ac)] text-white grid place-items-center shadow-xl anim-pulse">
          <Truck className="w-12 h-12 stroke-[2.2]" />
        </div>
        <div>
          <h1 className="text-4xl font-extrabold tracking-tight text-[var(--tx)]">
            Vahan
          </h1>
          <p className="text-sm font-semibold text-[var(--ac)] mt-1 tracking-wide uppercase">
            {role === 'driver' ? 'Driver Edition' : 'Dispatch Hub'}
          </p>
          <p className="text-xs text-[var(--tx2)] mt-1 max-w-[220px]">
            {lang === 'ml'
              ? 'കേരള ലോറി സർവീസ് ഡിസ്പാച്ച്'
              : 'Kerala Truck Fleet Dispatch'}
          </p>
        </div>
      </div>

      <div className="flex flex-col items-center gap-1.5 text-center">
        <div className="flex items-center gap-1.5 text-xs text-[var(--tx2)] font-semibold">
          <span className="w-2 h-2 rounded-full bg-[var(--green)] animate-ping" />
          <span>v2.6.1 · Ready</span>
        </div>
        <small className="text-[10px] text-[var(--tx2)] opacity-70">
          Tap anywhere to continue
        </small>
      </div>
    </div>
  );
};
