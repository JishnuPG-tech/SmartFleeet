import { Shipment, User } from '../types';

export const PLACES: Record<string, [number, number]> = {
  Kochi: [9.9312, 76.2673],
  Kozhikode: [11.2588, 75.7804],
  Thrissur: [10.5276, 76.2144],
  Kannur: [11.8745, 75.3704],
  Kollam: [8.8932, 76.6141],
  Alappuzha: [9.4981, 76.3388],
  Kottayam: [9.5916, 76.5222],
  Thiruvananthapuram: [8.5241, 76.9366],
  Palakkad: [10.7867, 76.6548],
  Kasaragod: [12.4996, 74.9869],
  Malappuram: [11.051, 76.0711],
  Wayanad: [11.6854, 76.1320],
  Idukki: [9.8494, 76.9805],
  Pathanamthitta: [9.2648, 76.7870],
};

export const getGeo = (name: string): [number, number] => {
  const key = Object.keys(PLACES).find((c) =>
    name.toLowerCase().includes(c.toLowerCase())
  );
  return key ? PLACES[key] : [10.5, 76.3];
};

export const calculateDistanceKm = (
  a: [number, number],
  b: [number, number]
): number => {
  const rad = (x: number) => (x * Math.PI) / 180;
  const dLat = rad(b[0] - a[0]);
  const dLon = rad(b[1] - a[1]);
  const h =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(rad(a[0])) * Math.cos(rad(b[0])) * Math.sin(dLon / 2) ** 2;
  return Math.round(2 * 6371 * Math.asin(Math.sqrt(h)) * 1.25);
};

export const lerpCoord = (
  a: [number, number],
  b: [number, number],
  p: number
): [number, number] => [
  a[0] + (b[0] - a[0]) * p,
  a[1] + (b[1] - a[1]) * p,
];

export const INITIAL_USERS: User[] = [
  {
    id: 'a1',
    role: 'admin',
    name: 'Anil Menon',
    email: 'admin@vahan.in',
    pw: 'admin123',
    phone: '9446000001',
    company: 'Menon Freight Carriers Kerala',
    hub: 'Willingdon Island Port Hub, Kochi',
    status: 'active',
    online: true,
  },
  {
    id: 'd1',
    role: 'driver',
    name: 'Raju Kurian',
    phone: '9847012345',
    pin: '1234',
    vehicle: 'KL 07 AB 1234',
    licence: 'KL0720110045678',
    status: 'active',
    online: true,
  },
  {
    id: 'd2',
    role: 'driver',
    name: 'Suresh Nair',
    phone: '9946023456',
    pin: '1234',
    vehicle: 'KL 08 CD 5521',
    licence: 'KL0820090011223',
    status: 'active',
    online: true,
  },
  {
    id: 'd3',
    role: 'driver',
    name: 'Mohanan P',
    phone: '9895034567',
    pin: '1234',
    vehicle: 'KL 01 EF 9087',
    licence: 'KL0120050099871',
    status: 'active',
    online: false,
  },
  {
    id: 'd4',
    role: 'driver',
    name: 'Abdul Salam',
    phone: '9744045678',
    pin: '1234',
    vehicle: 'KL 11 GH 3342',
    licence: '',
    status: 'pending',
    online: false,
  },
];

export const getInitialShipments = (): Shipment[] => {
  const now = Date.now();
  const m = 60000;

  return [
    {
      id: 1042,
      code: 'SH-1042',
      from: 'Kochi',
      to: 'Kozhikode',
      goods: 'Cement bags',
      weight: '12 tonnes',
      receiver: 'Hari Traders',
      rphone: '9847555101',
      notes: 'Unload at rear gate warehouse',
      driverId: 'd1',
      status: 'assigned',
      p: 0,
      otp: null,
      attempts: 0,
      locked: false,
      seen: 0,
      loc: null,
      fromC: getGeo('Kochi'),
      toC: getGeo('Kozhikode'),
      events: [
        { type: 'assigned', text: 'Job assigned', t: now - 3 * m },
      ],
    },
    {
      id: 1041,
      code: 'SH-1041',
      from: 'Thrissur',
      to: 'Kannur',
      goods: 'Rice sacks',
      weight: '9 tonnes',
      receiver: 'Malabar Stores',
      rphone: '9947555202',
      notes: 'Fragile dry load',
      driverId: 'd2',
      status: 'transit',
      p: 0.42,
      otp: '482917',
      attempts: 0,
      locked: false,
      seen: now - 4000,
      loc: lerpCoord(getGeo('Thrissur'), getGeo('Kannur'), 0.42),
      fromC: getGeo('Thrissur'),
      toC: getGeo('Kannur'),
      events: [
        { type: 'assigned', text: 'Job assigned', t: now - 130 * m },
        { type: 'accepted', text: 'Driver accepted', t: now - 122 * m },
        { type: 'started', text: 'Trip started', t: now - 96 * m },
      ],
    },
    {
      id: 1039,
      code: 'SH-1039',
      from: 'Kollam',
      to: 'Alappuzha',
      goods: 'Ceramic tiles',
      weight: '8 tonnes',
      receiver: 'Coastal Tiles',
      rphone: '9895555303',
      notes: '',
      driverId: 'd3',
      status: 'delivered',
      p: 1.0,
      otp: '918234',
      attempts: 0,
      locked: false,
      seen: now - 200 * m,
      loc: getGeo('Alappuzha'),
      fromC: getGeo('Kollam'),
      toC: getGeo('Alappuzha'),
      events: [
        { type: 'assigned', text: 'Job assigned', t: now - 300 * m },
        { type: 'accepted', text: 'Driver accepted', t: now - 290 * m },
        { type: 'started', text: 'Trip started', t: now - 270 * m },
        { type: 'arriving', text: 'Arriving at delivery point', t: now - 215 * m },
        { type: 'delivered', text: 'Delivered, OTP verified', t: now - 205 * m },
      ],
    },
    {
      id: 1038,
      code: 'SH-1038',
      from: 'Kottayam',
      to: 'Kochi',
      goods: 'Rubber sheets',
      weight: '5 tonnes',
      receiver: 'Latex Co.',
      rphone: '9847555404',
      notes: '',
      driverId: 'd1',
      status: 'delivered',
      p: 1.0,
      otp: '674312',
      attempts: 0,
      locked: false,
      seen: now - 1390 * m,
      loc: getGeo('Kochi'),
      fromC: getGeo('Kottayam'),
      toC: getGeo('Kochi'),
      events: [
        { type: 'assigned', text: 'Job assigned', t: now - 1500 * m },
        { type: 'accepted', text: 'Driver accepted', t: now - 1490 * m },
        { type: 'started', text: 'Trip started', t: now - 1450 * m },
        { type: 'arriving', text: 'Arriving at delivery point', t: now - 1400 * m },
        { type: 'delivered', text: 'Delivered, OTP verified', t: now - 1390 * m },
      ],
    },
  ];
};
