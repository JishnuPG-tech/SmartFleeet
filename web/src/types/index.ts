export type Role = 'admin' | 'driver';

export type UserStatus = 'active' | 'pending' | 'blocked';

export interface User {
  id: string;
  role: Role;
  name: string;
  phone: string;
  email?: string;
  company?: string;
  hub?: string;
  pin?: string;
  pw?: string;
  vehicle?: string;
  licence?: string;
  status: UserStatus;
  online?: boolean;
}

export type ShipmentStatus =
  | 'assigned'
  | 'accepted'
  | 'declined'
  | 'loading'
  | 'transit'
  | 'arriving'
  | 'delivered'
  | 'cancelled';

export interface ShipmentEvent {
  type: string;
  text: string;
  t: number; // timestamp ms
}

export interface Shipment {
  id: number;
  code: string;
  from: string;
  to: string;
  goods: string;
  weight: string;
  receiver: string;
  rphone: string;
  notes: string;
  driverId: string | null;
  status: ShipmentStatus;
  p: number; // progress 0 to 1
  otp: string | null;
  attempts: number;
  locked: boolean;
  seen: number;
  loc: [number, number] | null;
  events: ShipmentEvent[];
  fromC: [number, number];
  toC: [number, number];
  declinedBy?: string | null;
  override?: boolean;
}

export interface NotificationItem {
  id: number;
  to: string; // user id or 'a1' (all admins)
  title: string;
  body: string;
  ts: number;
  read: boolean;
  ship?: number;
}

export interface SMSMessage {
  id: string;
  code: string;
  otp: string;
  to: string;
  receiver: string;
  t: number;
}

export type ThemeMode = 'light' | 'dark' | 'system';
export type Language = 'en' | 'ml';
