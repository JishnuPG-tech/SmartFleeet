import React from 'react';
import {
  Truck,
  Box,
  MapPin,
  Clock,
  CheckCircle,
  AlertTriangle,
  ExternalLink,
  Navigation,
  Shield,
  Activity,
} from 'lucide-react';
import { useVahanStore } from '../services/store';
import { calculateDistanceKm } from '../data/seedData';

interface DesktopDispatchDashboardProps {
  onSelectShipment: (id: number) => void;
}

export const DesktopDispatchDashboard: React.FC<DesktopDispatchDashboardProps> = ({
  onSelectShipment,
}) => {
  const store = useVahanStore();

  const activeShipments = store.shipments.filter((s) =>
    ['transit', 'arriving'].includes(s.status)
  );
  const waitingShipments = store.shipments.filter(
    (s) => s.status === 'assigned'
  );
  const deliveredShipments = store.shipments.filter(
    (s) => s.status === 'delivered'
  );

  return (
    <div className="flex-1 flex flex-col gap-6 max-w-6xl mx-auto w-full anim-fade pb-10">
      {/* Top Banner KPI Grid */}
      <div className="grid grid-cols-1 md:grid-cols-4 gap-4">
        <div className="bg-[var(--surf)] p-5 rounded-3xl border border-[var(--dv)] shadow-sm flex items-center gap-4">
          <div className="w-13 h-13 rounded-2xl bg-[var(--acs)] text-[var(--ac)] grid place-items-center">
            <Truck className="w-7 h-7" />
          </div>
          <div>
            <span className="text-xs text-[var(--tx2)] font-semibold uppercase tracking-wider block">
              Active in Transit
            </span>
            <b className="text-3xl font-extrabold text-[var(--tx)] font-mono">
              {activeShipments.length}
            </b>
          </div>
        </div>

        <div className="bg-[var(--surf)] p-5 rounded-3xl border border-[var(--dv)] shadow-sm flex items-center gap-4">
          <div className="w-13 h-13 rounded-2xl bg-[var(--ambers)] text-[var(--amber)] grid place-items-center">
            <Clock className="w-7 h-7" />
          </div>
          <div>
            <span className="text-xs text-[var(--tx2)] font-semibold uppercase tracking-wider block">
              Waiting for Driver
            </span>
            <b className="text-3xl font-extrabold text-[var(--tx)] font-mono">
              {waitingShipments.length}
            </b>
          </div>
        </div>

        <div className="bg-[var(--surf)] p-5 rounded-3xl border border-[var(--dv)] shadow-sm flex items-center gap-4">
          <div className="w-13 h-13 rounded-2xl bg-[var(--greens)] text-[var(--green)] grid place-items-center">
            <CheckCircle className="w-7 h-7" />
          </div>
          <div>
            <span className="text-xs text-[var(--tx2)] font-semibold uppercase tracking-wider block">
              Delivered Today
            </span>
            <b className="text-3xl font-extrabold text-[var(--tx)] font-mono">
              {deliveredShipments.length}
            </b>
          </div>
        </div>

        <div className="bg-[var(--surf)] p-5 rounded-3xl border border-[var(--dv)] shadow-sm flex items-center gap-4">
          <div className="w-13 h-13 rounded-2xl bg-[#EFE9DF] text-[var(--tx)] grid place-items-center">
            <Activity className="w-7 h-7" />
          </div>
          <div>
            <span className="text-xs text-[var(--tx2)] font-semibold uppercase tracking-wider block">
              Registered Lorries
            </span>
            <b className="text-3xl font-extrabold text-[var(--tx)] font-mono">
              {store.getDrivers().length}
            </b>
          </div>
        </div>
      </div>

      {/* Kerala Highway Live Telematics Section */}
      <div className="bg-[var(--surf)] rounded-3xl border border-[var(--dv)] p-6 shadow-sm flex flex-col gap-5">
        <div className="flex justify-between items-center flex-wrap gap-2">
          <div>
            <h2 className="text-xl font-extrabold text-[var(--tx)] flex items-center gap-2">
              <Navigation className="w-5 h-5 text-[var(--ac)]" />
              Kerala Highway Live Fleet Telematics (NH 66 / NH 544)
            </h2>
            <p className="text-xs text-[var(--tx2)] mt-0.5">
              Real-time vehicle breadcrumbs interpolated every 2 seconds across Kerala transport corridors
            </p>
          </div>
          <span className="inline-flex items-center gap-2 px-3 py-1 rounded-full text-xs font-bold bg-[var(--acs)] text-[var(--ac)]">
            <span className="w-2 h-2 rounded-full bg-[var(--ac)] anim-pulse" />
            Live Highway Tracking Active
          </span>
        </div>

        {/* Visual Route Strip for Each Active Shipment */}
        {activeShipments.length > 0 ? (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {activeShipments.map((s) => {
              const d = store.getUser(s.driverId);
              const totalKm = calculateDistanceKm(s.fromC, s.toC);
              const distRemaining = Math.max(0, Math.round(totalKm * (1 - s.p)));

              return (
                <div
                  key={s.id}
                  className="bg-[var(--bg)] rounded-2xl p-4 border border-[var(--dv)] flex flex-col gap-3 hover:border-[var(--ac)]/60 transition-colors shadow-xs"
                >
                  <div className="flex justify-between items-start">
                    <div>
                      <div className="flex items-center gap-2">
                        <b className="text-base font-bold text-[var(--tx)]">{s.code}</b>
                        <span className="text-xs font-semibold px-2 py-0.5 rounded-full bg-[var(--acs)] text-[var(--ac)]">
                          {s.goods} ({s.weight})
                        </span>
                      </div>
                      <span className="text-xs text-[var(--tx2)] block mt-0.5">
                        Driver: <b>{d?.name}</b> · {d?.vehicle}
                      </span>
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        const target = s.loc || s.fromC;
                        window.open(
                          `https://www.google.com/maps/search/?api=1&query=${target[0]},${target[1]}`,
                          '_blank',
                          'noopener'
                        );
                      }}
                      className="text-xs font-bold text-[var(--ac)] flex items-center gap-1 hover:underline p-1"
                    >
                      <ExternalLink className="w-3.5 h-3.5" />
                      Google Maps Pin
                    </button>
                  </div>

                  {/* Highway Track Progress */}
                  <div className="relative my-2">
                    <div className="h-2 rounded-full bg-[var(--dv)] relative">
                      <div
                        className="absolute left-0 top-0 bottom-0 rounded-full bg-[var(--ac)] transition-all duration-700"
                        style={{ width: `${s.p * 100}%` }}
                      />
                      <div
                        className="absolute top-1/2 -translate-y-1/2 -ml-3.5 w-7 h-7 rounded-full bg-[var(--surf)] border-2 border-[var(--ac)] text-[var(--ac)] grid place-items-center shadow-md transition-all duration-700"
                        style={{ left: `${s.p * 100}%` }}
                      >
                        <Truck className="w-3.5 h-3.5" />
                      </div>
                    </div>
                    <div className="flex justify-between text-xs text-[var(--tx2)] mt-3 font-semibold">
                      <span>{s.from}</span>
                      <span className="text-[var(--ac)] font-bold">
                        {distRemaining} km remaining
                      </span>
                      <span>{s.to}</span>
                    </div>
                  </div>

                  <div className="flex justify-between items-center text-xs text-[var(--tx2)] pt-2 border-t border-[var(--dv)]">
                    <span>Receiver: <b>{s.receiver}</b> ({s.rphone})</span>
                    <span>Last updated: just now</span>
                  </div>
                </div>
              );
            })}
          </div>
        ) : (
          <div className="p-8 text-center bg-[var(--bg)] rounded-2xl border border-[var(--dv)] text-[var(--tx2)] flex flex-col items-center gap-2">
            <Truck className="w-10 h-10 stroke-1 opacity-50" />
            <b className="text-base text-[var(--tx)]">No lorries currently on trip</b>
            <span className="text-xs">
              Go to the Driver phone to start a trip, or dispatch a job from the Admin phone.
            </span>
          </div>
        )}
      </div>

      {/* Freight Dispatch Roster Table */}
      <div className="bg-[var(--surf)] rounded-3xl border border-[var(--dv)] p-6 shadow-sm flex flex-col gap-4">
        <h3 className="text-lg font-bold text-[var(--tx)]">Complete Freight Order Ledger</h3>

        <div className="overflow-x-auto no-scrollbar">
          <table className="w-full text-left text-sm">
            <thead>
              <tr className="border-b border-[var(--dv)] text-xs text-[var(--tx2)] uppercase tracking-wider font-semibold">
                <th className="pb-3 pl-2">Shipment</th>
                <th className="pb-3">Route</th>
                <th className="pb-3">Load Info</th>
                <th className="pb-3">Assigned Driver</th>
                <th className="pb-3">Status</th>
                <th className="pb-3 pr-2 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--dv)]">
              {store.shipments.map((s) => {
                const d = store.getUser(s.driverId);
                return (
                  <tr key={s.id} className="hover:bg-[var(--bg)]/50 transition-colors">
                    <td className="py-3.5 pl-2 font-mono font-bold text-[var(--tx)]">
                      {s.code}
                    </td>
                    <td className="py-3.5 font-semibold">
                      {s.from} ➔ {s.to}
                    </td>
                    <td className="py-3.5 text-xs text-[var(--tx2)]">
                      {s.goods} ({s.weight})
                    </td>
                    <td className="py-3.5">
                      <span className="text-xs font-semibold block">
                        {d ? d.name : 'Unassigned'}
                      </span>
                      <span className="text-[10px] text-[var(--tx2)] font-mono">
                        {d?.vehicle}
                      </span>
                    </td>
                    <td className="py-3.5">
                      <span
                        className={`inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-bold capitalize ${
                          s.status === 'delivered'
                            ? 'bg-[var(--greens)] text-[var(--green)]'
                            : s.status === 'assigned'
                            ? 'bg-[var(--ambers)] text-[var(--amber)]'
                            : s.status === 'declined' || s.status === 'cancelled'
                            ? 'bg-[var(--ers)] text-[var(--er)]'
                            : 'bg-[var(--acs)] text-[var(--ac)]'
                        }`}
                      >
                        {s.status}
                      </span>
                    </td>
                    <td className="py-3.5 pr-2 text-right">
                      <button
                        type="button"
                        onClick={() => onSelectShipment(s.id)}
                        className="text-xs font-bold text-[var(--ac)] hover:underline"
                      >
                        Inspect ➔
                      </button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
};
