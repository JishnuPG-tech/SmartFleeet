import { create } from 'zustand';
import { Language } from '../i18n/translations';
import { ThemeMode } from '../design/tokens';

export type UserRole = 'admin' | 'driver';
export type DriverStatus = 'available' | 'on_trip' | 'offline' | 'pending' | 'blocked';
export type ShipmentStatus = 'assigned' | 'accepted' | 'declined' | 'loading' | 'transit' | 'arriving' | 'delivered' | 'cancelled';

export interface User {
  id: string;
  role: UserRole;
  name: string;
  phone: string;
  company?: string;
  hub?: string;
  vehicle?: string;
  licence?: string;
  status: DriverStatus;
  pin: string;
}

export interface ShipmentEvent {
  type: string;
  text: string;
  time: string;
}

export interface Shipment {
  id: string;
  code: string;
  from: string;
  to: string;
  goods: string;
  weight: string;
  receiver: string;
  rphone: string;
  notes: string;
  driverId: string | null;
  driverName?: string;
  truckPlate?: string;
  status: ShipmentStatus;
  progress: number;
  otp: string;
  attempts: number;
  locked: boolean;
  lat: number;
  lng: number;
  bata: number;
  events: ShipmentEvent[];
  declineReason?: string;
  overrideReason?: string;
}

export interface AppState {
  language: Language;
  themeMode: ThemeMode;
  largeText: boolean;
  hasSeenOnboarding: boolean;
  currentUser: User | null;
  users: User[];
  shipments: Shipment[];
  offline: boolean;
  
  setLanguage: (lang: Language) => void;
  setThemeMode: (theme: ThemeMode) => void;
  setLargeText: (enabled: boolean) => void;
  setHasSeenOnboarding: (seen: boolean) => void;
  setOffline: (offline: boolean) => void;
  login: (phone: string, pin: string) => User | null;
  logout: () => void;
  registerDriver: (name: string, phone: string, vehicle: string, licence: string, pin: string) => User;
  approveDriver: (driverId: string) => void;
  blockDriver: (driverId: string) => void;
  updateAdminProfile: (data: { name: string; company: string; hub: string; phone: string }) => void;
  
  createShipment: (data: Omit<Shipment, 'id' | 'code' | 'progress' | 'otp' | 'attempts' | 'locked' | 'events' | 'lat' | 'lng' | 'status'>) => void;
  acceptShipment: (shipmentId: string) => void;
  declineShipment: (shipmentId: string, reason: string) => void;
  setLoadingShipment: (shipmentId: string) => void;
  startTrip: (shipmentId: string) => void;
  setArrivingShipment: (shipmentId: string) => void;
  verifyOtp: (shipmentId: string, otp: string) => { success: boolean; locked: boolean };
  overrideOtp: (shipmentId: string, reason: string) => void;
  reassignShipment: (shipmentId: string, newDriverId: string) => void;
  cancelShipment: (shipmentId: string, reason: string) => void;
}

const INITIAL_USERS: User[] = [
  {
    id: 'a1',
    role: 'admin',
    name: 'Anil Menon',
    phone: '9446000001',
    company: 'Menon Freight Carriers Kerala',
    hub: 'Willingdon Island Port Hub, Kochi',
    status: 'available',
    pin: '1234',
  },
  {
    id: 'd1',
    role: 'driver',
    name: 'Raju Kurian',
    phone: '9847012345',
    vehicle: 'KL 07 AB 1234',
    licence: 'KL0720110045678',
    status: 'on_trip',
    pin: '1234',
  },
  {
    id: 'd2',
    role: 'driver',
    name: 'Suresh Nair',
    phone: '9946023456',
    vehicle: 'KL 08 CD 5521',
    licence: 'KL0820090011223',
    status: 'available',
    pin: '1234',
  },
  {
    id: 'd3',
    role: 'driver',
    name: 'Mohanan P',
    phone: '9895034567',
    vehicle: 'KL 01 EF 9087',
    licence: 'KL0120050099871',
    status: 'available',
    pin: '1234',
  },
  {
    id: 'd4',
    role: 'driver',
    name: 'Abdul Salam',
    phone: '9744045678',
    vehicle: 'KL 11 GH 3342',
    licence: 'KL1120200044122',
    status: 'pending',
    pin: '1234',
  },
];

const INITIAL_SHIPMENTS: Shipment[] = [
  {
    id: 's1',
    code: 'SH-1042',
    from: 'Kochi Port Hub',
    to: 'Kozhikode Warehouse',
    goods: 'Containerized Cement & Tiles',
    weight: '14 tonnes',
    receiver: 'Hari Traders (Kozhikode)',
    rphone: '9847555101',
    notes: 'Unload at Gate 2 bay. Forklift on site.',
    driverId: 'd1',
    driverName: 'Raju Kurian',
    truckPlate: 'KL 07 AB 1234',
    status: 'transit',
    progress: 0.65,
    otp: '482917',
    attempts: 0,
    locked: false,
    lat: 10.5276,
    lng: 76.2144,
    bata: 1500,
    events: [
      { type: 'assigned', text: 'Job assigned by Anil Menon', time: '08:30 AM' },
      { type: 'accepted', text: 'Raju Kurian accepted assignment', time: '08:38 AM' },
      { type: 'loading', text: 'Cargo loaded at Kochi Port Dock', time: '09:15 AM' },
      { type: 'transit', text: 'Highway transit started via NH-66', time: '09:40 AM' },
    ],
  },
  {
    id: 's2',
    code: 'SH-1043',
    from: 'Palakkad Industrial Area',
    to: 'Kochi Willingdon Hub',
    goods: 'Steel Rods & Fabrication Plates',
    weight: '22 tonnes',
    receiver: 'Cochin Shipyard Logistics',
    rphone: '9947555202',
    notes: 'Deliver before 5:00 PM security cutoff.',
    driverId: 'd2',
    driverName: 'Suresh Nair',
    truckPlate: 'KL 08 CD 5521',
    status: 'assigned',
    progress: 0,
    otp: '318942',
    attempts: 0,
    locked: false,
    lat: 10.7867,
    lng: 76.6548,
    bata: 1800,
    events: [
      { type: 'assigned', text: 'Job assigned to Suresh Nair', time: '11:15 AM' },
    ],
  },
  {
    id: 's3',
    code: 'SH-1039',
    from: 'Kollam Cashew Depot',
    to: 'Alappuzha Food Park',
    goods: 'Processed Cashew Export Cartons',
    weight: '8 tonnes',
    receiver: 'Coastal Foods India',
    rphone: '9895555303',
    notes: 'Keep tarp secure against rain.',
    driverId: 'd3',
    driverName: 'Mohanan P',
    truckPlate: 'KL 01 EF 9087',
    status: 'delivered',
    progress: 1.0,
    otp: '918234',
    attempts: 0,
    locked: false,
    lat: 9.4981,
    lng: 76.3388,
    bata: 1200,
    events: [
      { type: 'assigned', text: 'Job assigned', time: 'Yesterday 02:00 PM' },
      { type: 'accepted', text: 'Driver accepted', time: 'Yesterday 02:10 PM' },
      { type: 'transit', text: 'Trip started', time: 'Yesterday 02:45 PM' },
      { type: 'arriving', text: 'Arrived at delivery point', time: 'Yesterday 04:30 PM' },
      { type: 'delivered', text: 'Delivered & OTP 918234 verified', time: 'Yesterday 04:45 PM' },
    ],
  },
];

export const useAppStore = create<AppState>((set, get) => ({
  language: 'en',
  themeMode: 'light',
  largeText: false,
  hasSeenOnboarding: false,
  currentUser: null,
  users: INITIAL_USERS,
  shipments: INITIAL_SHIPMENTS,
  offline: false,

  setLanguage: (language) => set({ language }),
  setThemeMode: (themeMode) => set({ themeMode }),
  setLargeText: (largeText) => set({ largeText }),
  setHasSeenOnboarding: (hasSeenOnboarding) => set({ hasSeenOnboarding }),
  setOffline: (offline) => set({ offline }),

  login: (phone, pin) => {
    const cleanPhone = phone.replace(/\D/g, '');
    const user = get().users.find((u) => u.phone === cleanPhone && u.pin === pin);
    if (user) {
      set({ currentUser: user });
      return user;
    }
    return null;
  },

  logout: () => set({ currentUser: null }),

  registerDriver: (name, phone, vehicle, licence, pin) => {
    const cleanPhone = phone.replace(/\D/g, '');
    const newUser: User = {
      id: `d${Date.now()}`,
      role: 'driver',
      name,
      phone: cleanPhone,
      vehicle: vehicle.toUpperCase(),
      licence: licence.toUpperCase(),
      status: 'pending',
      pin,
    };
    set((state) => ({ users: [...state.users, newUser], currentUser: newUser }));
    return newUser;
  },

  approveDriver: (driverId) => {
    set((state) => ({
      users: state.users.map((u) => (u.id === driverId ? { ...u, status: 'available' } : u)),
    }));
  },

  blockDriver: (driverId) => {
    set((state) => ({
      users: state.users.map((u) => (u.id === driverId ? { ...u, status: 'blocked' } : u)),
    }));
  },

  updateAdminProfile: ({ name, company, hub, phone }) => {
    set((state) => ({
      users: state.users.map((u) =>
        u.role === 'admin'
          ? { ...u, name, company, hub, phone: phone.replace(/\D/g, '') }
          : u
      ),
      currentUser: state.currentUser && state.currentUser.role === 'admin'
        ? { ...state.currentUser, name, company, hub, phone: phone.replace(/\D/g, '') }
        : state.currentUser,
    }));
  },

  createShipment: (data) => {
    const randomOtp = Math.floor(100000 + Math.random() * 900000).toString();
    const newId = `s${Date.now()}`;
    const code = `SH-${Math.floor(1000 + Math.random() * 9000)}`;
    const driver = get().users.find((u) => u.id === data.driverId);
    const now = new Date();
    const timeStr = now.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });

    const newShipment: Shipment = {
      ...data,
      id: newId,
      code,
      driverName: driver ? driver.name : undefined,
      truckPlate: driver ? driver.vehicle : undefined,
      status: 'assigned',
      progress: 0,
      otp: randomOtp,
      attempts: 0,
      locked: false,
      lat: 9.9312,
      lng: 76.2673,
      events: [{ type: 'assigned', text: `Job assigned to ${driver ? driver.name : 'driver'}`, time: timeStr }],
    };

    set((state) => ({
      shipments: [newShipment, ...state.shipments],
      users: state.users.map((u) => (u.id === data.driverId ? { ...u, status: 'on_trip' } : u)),
    }));
  },

  acceptShipment: (shipmentId) => {
    const timeStr = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    set((state) => ({
      shipments: state.shipments.map((s) =>
        s.id === shipmentId
          ? {
              ...s,
              status: 'accepted',
              events: [...s.events, { type: 'accepted', text: 'Driver accepted assignment', time: timeStr }],
            }
          : s
      ),
    }));
  },

  declineShipment: (shipmentId, reason) => {
    const timeStr = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    set((state) => ({
      shipments: state.shipments.map((s) =>
        s.id === shipmentId
          ? {
              ...s,
              status: 'declined',
              declineReason: reason,
              events: [...s.events, { type: 'declined', text: `Driver declined: ${reason}`, time: timeStr }],
            }
          : s
      ),
    }));
  },

  setLoadingShipment: (shipmentId) => {
    const timeStr = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    set((state) => ({
      shipments: state.shipments.map((s) =>
        s.id === shipmentId
          ? {
              ...s,
              status: 'loading',
              events: [...s.events, { type: 'loading', text: 'Goods loading in progress', time: timeStr }],
            }
          : s
      ),
    }));
  },

  startTrip: (shipmentId) => {
    const timeStr = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    set((state) => ({
      shipments: state.shipments.map((s) =>
        s.id === shipmentId
          ? {
              ...s,
              status: 'transit',
              progress: 0.1,
              events: [...s.events, { type: 'transit', text: 'Trip started. Location sharing active.', time: timeStr }],
            }
          : s
      ),
    }));
  },

  setArrivingShipment: (shipmentId) => {
    const timeStr = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    set((state) => ({
      shipments: state.shipments.map((s) =>
        s.id === shipmentId
          ? {
              ...s,
              status: 'arriving',
              progress: 0.95,
              events: [...s.events, { type: 'arriving', text: 'Arriving at delivery point (< 2km)', time: timeStr }],
            }
          : s
      ),
    }));
  },

  verifyOtp: (shipmentId, enteredOtp) => {
    const shipment = get().shipments.find((s) => s.id === shipmentId);
    if (!shipment) return { success: false, locked: false };

    if (shipment.locked) {
      return { success: false, locked: true };
    }

    if (shipment.otp === enteredOtp.trim()) {
      const timeStr = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
      set((state) => ({
        shipments: state.shipments.map((s) =>
          s.id === shipmentId
            ? {
                ...s,
                status: 'delivered',
                progress: 1.0,
                events: [...s.events, { type: 'delivered', text: `Delivered! Receiver OTP verified.`, time: timeStr }],
              }
            : s
        ),
        users: state.users.map((u) => (u.id === shipment.driverId ? { ...u, status: 'available' } : u)),
      }));
      return { success: true, locked: false };
    } else {
      const newAttempts = shipment.attempts + 1;
      const isNowLocked = newAttempts >= 5;
      set((state) => ({
        shipments: state.shipments.map((s) =>
          s.id === shipmentId
            ? {
                ...s,
                attempts: newAttempts,
                locked: isNowLocked,
              }
            : s
        ),
      }));
      return { success: false, locked: isNowLocked };
    }
  },

  overrideOtp: (shipmentId, reason) => {
    const shipment = get().shipments.find((s) => s.id === shipmentId);
    if (!shipment) return;
    const timeStr = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    set((state) => ({
      shipments: state.shipments.map((s) =>
        s.id === shipmentId
          ? {
              ...s,
              status: 'delivered',
              progress: 1.0,
              overrideReason: reason,
              events: [
                ...s.events,
                { type: 'delivered', text: `Admin OTP Override: ${reason}`, time: timeStr },
              ],
            }
          : s
      ),
      users: state.users.map((u) => (u.id === shipment.driverId ? { ...u, status: 'available' } : u)),
    }));
  },

  reassignShipment: (shipmentId, newDriverId) => {
    const newDriver = get().users.find((u) => u.id === newDriverId);
    const timeStr = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    set((state) => ({
      shipments: state.shipments.map((s) =>
        s.id === shipmentId
          ? {
              ...s,
              driverId: newDriverId,
              driverName: newDriver ? newDriver.name : undefined,
              truckPlate: newDriver ? newDriver.vehicle : undefined,
              status: 'assigned',
              events: [
                ...s.events,
                { type: 'reassigned', text: `Reassigned to ${newDriver ? newDriver.name : 'driver'}`, time: timeStr },
              ],
            }
          : s
      ),
    }));
  },

  cancelShipment: (shipmentId, reason) => {
    const timeStr = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    const shipment = get().shipments.find((s) => s.id === shipmentId);
    set((state) => ({
      shipments: state.shipments.map((s) =>
        s.id === shipmentId
          ? {
              ...s,
              status: 'cancelled',
              events: [
                ...s.events,
                { type: 'cancelled', text: `Cancelled by admin: ${reason}`, time: timeStr },
              ],
            }
          : s
      ),
      users: shipment && shipment.driverId
        ? state.users.map((u) => (u.id === shipment.driverId ? { ...u, status: 'available' } : u))
        : state.users,
    }));
  },
}));
