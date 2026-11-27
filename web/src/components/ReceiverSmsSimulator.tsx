import React from 'react';
import { MessageSquare, WifiOff, RefreshCw, Smartphone } from 'lucide-react';
import { useVahanStore, setOffline, resetStore } from '../services/store';

interface ReceiverSmsSimulatorProps {
  onShowToast: (msg: string) => void;
}

export const ReceiverSmsSimulator: React.FC<ReceiverSmsSimulatorProps> = ({
  onShowToast,
}) => {
  const store = useVahanStore();
  const latestSms = store.smsList[0];

  return (
    <aside className="w-full md:w-[320px] flex flex-col gap-3.5 text-sm">
      {/* 1. Receiver SMS Mockup Box */}
      <div className="bg-[var(--surf)] rounded-2xl p-4 border border-[var(--dv)] shadow-sm flex flex-col gap-2.5">
        <div className="flex items-center gap-2 text-xs font-bold text-[var(--tx2)] uppercase tracking-wider">
          <MessageSquare className="w-4 h-4 text-[var(--ac)]" />
          <span>Receiver SMS Phone Box</span>
        </div>

        {latestSms ? (
          <div className="bg-[var(--acs)]/70 text-[#1d3b36] p-3 rounded-2xl rounded-bl-xs text-xs leading-relaxed border border-[var(--ac)]/20 shadow-xs anim-drop-down">
            <span className="font-semibold block mb-0.5">Vahan Freight Alert:</span>
            Your delivery <b>{latestSms.code}</b> is on the way. Delivery OTP:{' '}
            <b className="text-base text-[var(--ac)] font-mono tracking-widest px-1 py-0.5 bg-white/70 rounded-md">
              {latestSms.otp}
            </b>
            . Share this code with the driver only when you inspect and receive the goods.
            <div className="text-[10px] opacity-70 mt-1 text-right">
              Sent to +91 {latestSms.to} · just now
            </div>
          </div>
        ) : (
          <p className="text-xs text-[var(--tx2)] leading-relaxed italic">
            When a driver taps &apos;Start trip&apos;, the real-time 6-digit delivery OTP SMS will be generated and received here.
          </p>
        )}
      </div>

      {/* 2. Network Offline Simulator */}
      <div className="bg-[var(--surf)] rounded-2xl p-4 border border-[var(--dv)] shadow-sm flex flex-col gap-2">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <WifiOff
              className={`w-4 h-4 ${
                store.isOffline ? 'text-[var(--amber)]' : 'text-[var(--tx2)]'
              }`}
            />
            <span className="font-bold text-sm text-[var(--tx)]">
              Simulate Highway Dead Zone
            </span>
          </div>
          <button
            type="button"
            onClick={() => {
              const next = !store.isOffline;
              setOffline(next);
              onShowToast(
                next
                  ? 'Simulating No Network (Actions will queue locally)'
                  : 'Network Reconnected (Queued updates synced)'
              );
            }}
            className={`w-12 h-7 rounded-full p-0.5 transition-colors ${
              store.isOffline ? 'bg-[var(--amber)]' : 'bg-[var(--dv)]'
            }`}
            aria-label="Toggle offline mode"
          >
            <div
              className={`w-6 h-6 rounded-full bg-white shadow-xs transition-transform ${
                store.isOffline ? 'translate-x-5' : 'translate-x-0'
              }`}
            />
          </button>
        </div>
        <p className="text-xs text-[var(--tx2)] leading-relaxed">
          Tests offline resilience. Driver/Admin actions are queued in memory and immediately uploaded when reconnected.
        </p>
      </div>

      {/* 3. Interactive Walkthrough Guide */}
      <div className="bg-[var(--surf)] rounded-2xl p-4 border border-[var(--dv)] shadow-sm flex flex-col gap-2.5">
        <h3 className="font-bold text-sm text-[var(--tx)]">Quick Verification Steps</h3>
        <ol className="text-xs text-[var(--tx2)] space-y-1.5 pl-4 list-decimal leading-relaxed">
          <li>
            <b>Driver:</b> Tap <span className="text-[var(--ac)] font-semibold">Accept job</span> on SH-1042, then <span className="text-[var(--ac)] font-semibold">Start trip</span>.
          </li>
          <li>
            <b>Receiver SMS:</b> Watch the 6-digit OTP automatically appear in the box above.
          </li>
          <li>
            <b>Admin:</b> Notice the live highway progress bar move and tap <span className="text-[var(--ac)] font-semibold">Track live</span>.
          </li>
          <li>
            <b>Arrival & Delivery:</b> Tap <span className="text-[var(--ac)] font-semibold">I have arrived</span>, enter the OTP from above, and confirm.
          </li>
          <li>
            <b>Admin Dispatch:</b> Go to <span className="text-[var(--ac)] font-semibold">New job</span> tab and assign a shipment to trigger instant driver push alerts!
          </li>
        </ol>

        <div className="pt-2 border-t border-[var(--dv)] flex flex-col gap-2">
          <div className="text-[11px] text-[var(--tx2)]">
            <span className="font-semibold text-[var(--tx)]">Admin Login:</span> admin@vahan.in / admin123
            <br />
            <span className="font-semibold text-[var(--tx)]">Driver Login:</span> 9847012345 / 1234
          </div>
          <button
            type="button"
            onClick={() => {
              resetStore();
              onShowToast('Demo state reset to initial seed data');
            }}
            className="h-10 rounded-xl bg-[var(--acs)] text-[var(--ac)] font-bold text-xs flex items-center justify-center gap-1.5 hover:opacity-90 active:scale-97 transition-all mt-1"
          >
            <RefreshCw className="w-3.5 h-3.5" />
            Reset Demo Data
          </button>
        </div>
      </div>
    </aside>
  );
};
