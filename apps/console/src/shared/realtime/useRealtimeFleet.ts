import { useEffect, useState } from 'react';
import { fleetStore } from '../api/client';

export function useRealtimeFleet() {
  const [connectionStatus, setConnectionStatus] = useState<'connected' | 'connecting' | 'offline'>('connecting');

  useEffect(() => {
    let active = true;
    const refresh = async () => {
      setConnectionStatus('connecting');
      try {
        await fleetStore.syncAllFromBackendAndDatabase();
        if (active) setConnectionStatus('connected');
      } catch {
        if (active) setConnectionStatus('offline');
      }
    };
    void refresh();
    const intervalId = window.setInterval(() => void refresh(), 30_000);

    return () => {
      active = false;
      window.clearInterval(intervalId);
    };
  }, []);

  return { connectionStatus };
}
