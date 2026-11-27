import { useState, useEffect } from 'react';
import {
  User,
  Shipment,
  NotificationItem,
  SMSMessage,
  ShipmentStatus,
} from '../types';
import {
  INITIAL_USERS,
  getInitialShipments,
  getGeo,
  lerpCoord,
} from '../data/seedData';
import { playNotificationChime } from './sound';

let globalUsers: User[] = JSON.parse(JSON.stringify(INITIAL_USERS));
let globalShipments: Shipment[] = getInitialShipments();
let globalNotifications: NotificationItem[] = [
  {
    id: 1,
    to: 'a1',
    title: 'Delivered',
    body: 'SH-1039 delivered by Mohanan P',
    ts: Date.now() - 205 * 60000,
    read: true,
    ship: 1039,
  },
  {
    id: 2,
    to: 'a1',
    title: 'Trip started',
    body: 'SH-1041 left Thrissur with Suresh Nair',
    ts: Date.now() - 96 * 60000,
    read: false,
    ship: 1041,
  },
  {
    id: 3,
    to: 'd1',
    title: 'New job',
    body: 'SH-1042 · Kochi to Kozhikode',
    ts: Date.now() - 3 * 60000,
    read: false,
    ship: 1042,
  },
];
let globalSMS: SMSMessage[] = [];
let isOfflineMode = false;
let pendingQueue: Array<() => void> = [];
let nextNotificationId = 4;
let nextShipmentId = 1043;

const listeners: Set<() => void> = new Set();
const notifySubscribers = () => {
  listeners.forEach((fn) => fn());
};

// Push notification helper
export const pushNotification = (
  to: string,
  title: string,
  body: string,
  shipId?: number
) => {
  const notif: NotificationItem = {
    id: nextNotificationId++,
    to,
    title,
    body,
    ts: Date.now(),
    read: false,
    ship: shipId,
  };
  globalNotifications.unshift(notif);
  playNotificationChime();
  notifySubscribers();
  return notif;
};

// Dispatch with offline queueing
export const executeAction = (action: () => void, onQueued?: () => void) => {
  if (isOfflineMode) {
    pendingQueue.push(action);
    if (onQueued) onQueued();
    notifySubscribers();
    return;
  }
  action();
  notifySubscribers();
};

export const setOffline = (offline: boolean) => {
  isOfflineMode = offline;
  if (!offline && pendingQueue.length > 0) {
    const queueToFlush = [...pendingQueue];
    pendingQueue = [];
    queueToFlush.forEach((fn) => fn());
  }
  notifySubscribers();
};

export const resetStore = () => {
  globalUsers = JSON.parse(JSON.stringify(INITIAL_USERS));
  globalShipments = getInitialShipments();
  globalNotifications = [
    {
      id: 1,
      to: 'a1',
      title: 'Delivered',
      body: 'SH-1039 delivered by Mohanan P',
      ts: Date.now() - 205 * 60000,
      read: true,
      ship: 1039,
    },
    {
      id: 2,
      to: 'a1',
      title: 'Trip started',
      body: 'SH-1041 left Thrissur with Suresh Nair',
      ts: Date.now() - 96 * 60000,
      read: false,
      ship: 1041,
    },
    {
      id: 3,
      to: 'd1',
      title: 'New job',
      body: 'SH-1042 · Kochi to Kozhikode',
      ts: Date.now() - 3 * 60000,
      read: false,
      ship: 1042,
    },
  ];
  globalSMS = [];
  pendingQueue = [];
  isOfflineMode = false;
  nextNotificationId = 4;
  nextShipmentId = 1043;
  notifySubscribers();
};

// Live simulation interval (running in background)
if (typeof window !== 'undefined') {
  setInterval(() => {
    if (!isOfflineMode) {
      let changed = false;
      globalShipments.forEach((s) => {
        if (s.status === 'transit') {
          s.p = Math.min(1.0, s.p + 0.035);
          s.loc = lerpCoord(s.fromC, s.toC, s.p);
          s.seen = Date.now();
          changed = true;

          // Auto-trigger arriving state when vehicle reaches >= 85% of distance
          if (s.p >= 0.85) {
            s.status = 'arriving';
            s.events.push({
              type: 'arriving',
              text: 'Arriving at delivery point',
              t: Date.now(),
            });
            pushNotification('a1', 'Arriving', `${s.code} is near ${s.to}`, s.id);
            if (s.driverId) {
              pushNotification(
                s.driverId,
                'Near destination point',
                'Ask receiver for delivery OTP',
                s.id
              );
            }
          }
        }
      });
      if (changed) {
        notifySubscribers();
      }
    }
  }, 2000);
}

// React Hook for connecting to state
export const useVahanStore = () => {
  const [, setTick] = useState(0);

  useEffect(() => {
    const onChange = () => setTick((t) => t + 1);
    listeners.add(onChange);
    return () => {
      listeners.delete(onChange);
    };
  }, []);

  const getUser = (id: string | null) =>
    globalUsers.find((u) => u.id === id) || null;
  const getShipment = (id: number) =>
    globalShipments.find((s) => s.id === id) || null;
  const getDrivers = () => globalUsers.filter((u) => u.role === 'driver');

  return {
    users: globalUsers,
    shipments: globalShipments,
    notifications: globalNotifications,
    smsList: globalSMS,
    isOffline: isOfflineMode,
    pendingQueueCount: pendingQueue.length,
    getUser,
    getShipment,
    getDrivers,

    // Store operations
    login: (identifier: string, secret: string) => {
      const clean = identifier.trim().toLowerCase();
      const user = globalUsers.find(
        (u) =>
          (u.email && u.email.toLowerCase() === clean) || u.phone === clean
      );
      if (!user) {
        return { error: 'Account not found. Check the number and try again.' };
      }
      const expected = user.role === 'admin' ? user.pw : user.pin;
      if (expected !== secret) {
        return { error: 'Wrong PIN or password.' };
      }
      if (user.status === 'blocked') {
        return { error: 'This account is blocked. Call the office.' };
      }
      user.online = true;
      notifySubscribers();
      return { user };
    },

    registerDriver: (name: string, phone: string, vehicle: string, pin: string) => {
      if (globalUsers.some((u) => u.phone === phone)) {
        return { error: 'This phone number is already registered.' };
      }
      const newDriver: User = {
        id: 'd' + (globalUsers.length + 1),
        role: 'driver',
        name,
        phone,
        vehicle: vehicle.toUpperCase(),
        pin,
        status: 'pending',
        online: true,
      };
      globalUsers.push(newDriver);
      pushNotification(
        'a1',
        'New driver registered',
        `${name} · ${vehicle} is waiting for approval`
      );
      notifySubscribers();
      return { user: newDriver };
    },

    acceptJob: (shipmentId: number, driver: User) => {
      executeAction(() => {
        const ship = globalShipments.find((s) => s.id === shipmentId);
        if (ship) {
          ship.status = 'accepted';
          ship.events.push({
            type: 'accepted',
            text: 'Driver accepted',
            t: Date.now(),
          });
          pushNotification(
            'a1',
            'Job accepted',
            `${driver.name} accepted ${ship.code}`,
            ship.id
          );
        }
      });
    },

    declineJob: (shipmentId: number, reason: string) => {
      executeAction(() => {
        const ship = globalShipments.find((s) => s.id === shipmentId);
        if (ship) {
          ship.status = 'declined';
          ship.declinedBy = ship.driverId;
          ship.driverId = null;
          ship.events.push({
            type: 'declined',
            text: `Driver declined: ${reason}`,
            t: Date.now(),
          });
          pushNotification(
            'a1',
            'Job declined',
            `${ship.code} declined (${reason}). Assign another driver.`,
            ship.id
          );
        }
      });
    },

    markLoading: (shipmentId: number) => {
      executeAction(() => {
        const ship = globalShipments.find((s) => s.id === shipmentId);
        if (ship) {
          ship.status = 'loading';
          ship.events.push({
            type: 'loading',
            text: 'Loading goods',
            t: Date.now(),
          });
        }
      });
    },

    startTrip: (shipmentId: number, driver: User) => {
      executeAction(() => {
        const ship = globalShipments.find((s) => s.id === shipmentId);
        if (ship) {
          ship.status = 'transit';
          ship.p = 0;
          ship.loc = [...ship.fromC];
          ship.seen = Date.now();
          ship.attempts = 0;
          ship.locked = false;
          ship.otp = String(Math.floor(100000 + Math.random() * 900000));
          ship.events.push({
            type: 'started',
            text: 'Trip started',
            t: Date.now(),
          });

          // Send SMS to receiver
          globalSMS.unshift({
            id: 'sms-' + Date.now(),
            code: ship.code,
            otp: ship.otp,
            to: ship.rphone,
            receiver: ship.receiver,
            t: Date.now(),
          });

          pushNotification(
            'a1',
            'Trip started',
            `${ship.code} left ${ship.from} with ${driver.name}`,
            ship.id
          );
        }
      });
    },

    markArrived: (shipmentId: number) => {
      executeAction(() => {
        const ship = globalShipments.find((s) => s.id === shipmentId);
        if (ship) {
          ship.status = 'arriving';
          ship.p = Math.max(ship.p, 0.95);
          ship.events.push({
            type: 'arriving',
            text: 'Arriving at delivery point',
            t: Date.now(),
          });
          pushNotification('a1', 'Arriving', `${ship.code} is near ${ship.to}`, ship.id);
        }
      });
    },

    verifyOtp: (shipmentId: number, enteredOtp: string) => {
      let isSuccess = false;
      let errorMsg = '';

      executeAction(() => {
        const ship = globalShipments.find((s) => s.id === shipmentId);
        if (!ship) return;

        if (enteredOtp === ship.otp) {
          ship.status = 'delivered';
          ship.p = 1.0;
          ship.events.push({
            type: 'delivered',
            text: 'Delivered, OTP verified',
            t: Date.now(),
          });
          pushNotification(
            'a1',
            'Delivered',
            `${ship.code} delivered to ${ship.receiver}`,
            ship.id
          );
          isSuccess = true;
        } else {
          ship.attempts += 1;
          if (ship.attempts >= 5) {
            ship.locked = true;
            errorMsg = 'Too many wrong codes. OTP is locked for 10 minutes.';
            pushNotification(
              'a1',
              'OTP locked',
              `${ship.code}: 5 wrong codes entered`,
              ship.id
            );
          } else {
            errorMsg = `Wrong code. ${5 - ship.attempts} ${
              5 - ship.attempts === 1 ? 'try' : 'tries'
            } left.`;
          }
        }
      });

      return { isSuccess, errorMsg };
    },

    createJob: (jobData: {
      from: string;
      to: string;
      goods: string;
      weight: string;
      receiver: string;
      rphone: string;
      driverId: string;
      notes: string;
    }) => {
      const id = nextShipmentId++;
      const code = `SH-${id}`;
      const fromC = getGeo(jobData.from);
      const toC = getGeo(jobData.to);

      const newShipment: Shipment = {
        id,
        code,
        from: jobData.from,
        to: jobData.to,
        goods: jobData.goods,
        weight: jobData.weight,
        receiver: jobData.receiver,
        rphone: jobData.rphone,
        notes: jobData.notes,
        driverId: jobData.driverId,
        status: 'assigned',
        p: 0,
        otp: null,
        attempts: 0,
        locked: false,
        seen: 0,
        loc: null,
        fromC,
        toC,
        events: [{ type: 'assigned', text: 'Job assigned', t: Date.now() }],
      };

      executeAction(() => {
        globalShipments.unshift(newShipment);
        const drv = globalUsers.find((u) => u.id === jobData.driverId);
        if (drv) {
          pushNotification(
            drv.id,
            'New job',
            `${code} · ${jobData.from} to ${jobData.to}`,
            id
          );
        }
      });

      return newShipment;
    },

    reassignDriver: (shipmentId: number, newDriverId: string) => {
      executeAction(() => {
        const ship = globalShipments.find((s) => s.id === shipmentId);
        const newDrv = globalUsers.find((u) => u.id === newDriverId);
        if (ship && newDrv) {
          const oldDriverId = ship.driverId;
          ship.driverId = newDriverId;
          ship.status = 'assigned';
          ship.p = 0;
          ship.events.push({
            type: 'assigned',
            text: `Job assigned to ${newDrv.name}`,
            t: Date.now(),
          });
          pushNotification(
            newDriverId,
            'New job',
            `${ship.code} · ${ship.from} to ${ship.to}`,
            ship.id
          );
          if (oldDriverId) {
            pushNotification(
              oldDriverId,
              'Job removed',
              `${ship.code} was given to another driver`,
              ship.id
            );
          }
        }
      });
    },

    cancelShipment: (shipmentId: number, reason: string) => {
      executeAction(() => {
        const ship = globalShipments.find((s) => s.id === shipmentId);
        if (ship) {
          ship.status = 'cancelled';
          ship.events.push({
            type: 'cancelled',
            text: `Cancelled: ${reason}`,
            t: Date.now(),
          });
          if (ship.driverId) {
            pushNotification(
              ship.driverId,
              'Job cancelled',
              `${ship.code} was cancelled by the office`,
              ship.id
            );
          }
        }
      });
    },

    overrideOtp: (shipmentId: number, reason: string) => {
      executeAction(() => {
        const ship = globalShipments.find((s) => s.id === shipmentId);
        if (ship) {
          ship.status = 'delivered';
          ship.p = 1.0;
          ship.override = true;
          ship.locked = false;
          ship.events.push({
            type: 'delivered',
            text: `Delivered, OTP overridden: ${reason}`,
            t: Date.now(),
          });
          if (ship.driverId) {
            pushNotification(
              ship.driverId,
              'Delivery closed',
              `${ship.code} was closed by the office`,
              ship.id
            );
          }
        }
      });
    },

    resendOtp: (shipmentId: number) => {
      executeAction(() => {
        const ship = globalShipments.find((s) => s.id === shipmentId);
        if (ship) {
          ship.attempts = 0;
          ship.locked = false;
          globalSMS.unshift({
            id: 'sms-' + Date.now(),
            code: ship.code,
            otp: ship.otp || '592814',
            to: ship.rphone,
            receiver: ship.receiver,
            t: Date.now(),
          });
        }
      });
    },

    approveDriver: (driverId: string) => {
      executeAction(() => {
        const d = globalUsers.find((u) => u.id === driverId);
        if (d) {
          d.status = 'active';
        }
      });
    },

    blockDriver: (driverId: string) => {
      executeAction(() => {
        const d = globalUsers.find((u) => u.id === driverId);
        if (d) {
          d.status = 'blocked';
        }
      });
    },

    unblockDriver: (driverId: string) => {
      executeAction(() => {
        const d = globalUsers.find((u) => u.id === driverId);
        if (d) {
          d.status = 'active';
        }
      });
    },

    markAllNotificationsRead: (userId: string, isAdmin: boolean) => {
      globalNotifications.forEach((n) => {
        if (isAdmin ? n.to === 'a1' : n.to === userId) {
          n.read = true;
        }
      });
      notifySubscribers();
    },

    updateUserProfile: (
      userId: string,
      updates: { name: string; vehicle?: string; licence?: string }
    ) => {
      const u = globalUsers.find((user) => user.id === userId);
      if (u) {
        u.name = updates.name;
        if (updates.vehicle) u.vehicle = updates.vehicle.toUpperCase();
        if (updates.licence !== undefined) u.licence = updates.licence;
        notifySubscribers();
      }
    },

    updateAdminProfile: (
      userId: string,
      updates: {
        name: string;
        email?: string;
        phone?: string;
        company?: string;
        hub?: string;
      }
    ) => {
      const u = globalUsers.find((user) => user.id === userId);
      if (u) {
        u.name = updates.name;
        if (updates.email) u.email = updates.email;
        if (updates.phone) u.phone = updates.phone;
        if (updates.company) u.company = updates.company;
        if (updates.hub) u.hub = updates.hub;
        notifySubscribers();
      }
    },
  };
};
