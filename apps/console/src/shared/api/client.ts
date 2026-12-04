import {
  Driver,
  Vehicle,
  Shipment,
  FleetAlert,
  AuditLogItem,
  PendingApproval,
  AppRelease,
  TeamMember,
  UserSession,
  ShipmentStatus,
  DriverStatus,
  CITY_NAMES,
  HubLocation,
} from './types';
import {
  clearAuthToken,
  fetchLiveShipments,
  createShipmentApi,
  assignShipmentApi,
  fetchLiveDrivers,
  fetchLiveVehicles,
  fetchPendingApprovalsApi,
  approveDriverApi,
  rejectDriverApi,
  publishApkRelease,
  fetchLiveReleases,
} from './supabase';

function toFrontendStatus(dbStatus: string): ShipmentStatus {
  const s = (dbStatus || '').toLowerCase();
  const map: Record<string, ShipmentStatus> = {
    created: 'Created',
    assigned: 'Assigned',
    accepted: 'Accepted',
    reached_pickup: 'Reached Pickup',
    loaded: 'Loaded',
    in_transit: 'In Transit',
    reached_drop: 'Reached Drop',
    delivered: 'Delivered',
    cancelled: 'Cancelled',
    rejected: 'Rejected',
    failed: 'Failed',
  };
  return map[s] || 'Created';
}

function toDriverStatus(dbAvailability: string): DriverStatus {
  const a = (dbAvailability || '').toLowerCase();
  const map: Record<string, DriverStatus> = {
    available: 'Available',
    on_trip: 'On Trip',
    on_leave: 'On Leave',
    offline: 'Offline',
  };
  return map[a] || 'Inactive';
}

function toVehicleType(dbType: string): 'Lorry' | 'Mini truck' | 'Container' | 'Pickup' {
  const t = (dbType || '').toLowerCase();
  if (t.includes('container')) return 'Container';
  if (t.includes('mini')) return 'Mini truck';
  if (t.includes('pickup')) return 'Pickup';
  return 'Lorry';
}

function extractCity(address: string, fallback: string): string {
  if (!address) return fallback;
  for (const city of CITY_NAMES) {
    if (address.toLowerCase().includes(city.toLowerCase())) {
      return city;
    }
  }
  return fallback;
}

class FleetStore {
  drivers: Driver[] = [];

  hubs: HubLocation[] = (() => {
    try {
      const saved = localStorage.getItem("sf_custom_hubs");
      if (saved) return JSON.parse(saved);
    } catch (_) {}
    return [
      { id: "HUB-COK", name: "Kochi", nameMl: "കൊച്ചി", code: "COK", state: "Kerala", lat: 9.9312, lng: 76.2673, isActive: true },
      { id: "HUB-KKD", name: "Kozhikode", nameMl: "കോഴിക്കോട്", code: "KKD", state: "Kerala", lat: 11.2588, lng: 75.7804, isActive: true },
      { id: "HUB-TVM", name: "Thiruvananthapuram", nameMl: "തിരുവനന്തപുരം", code: "TVM", state: "Kerala", lat: 8.5241, lng: 76.9366, isActive: true },
      { id: "HUB-PKD", name: "Palakkad", nameMl: "പാലക്കാട്", code: "PKD", state: "Kerala", lat: 10.7867, lng: 76.6548, isActive: true },
      { id: "HUB-TCR", name: "Thrissur", nameMl: "തൃശ്ശൂർ", code: "TCR", state: "Kerala", lat: 10.5276, lng: 76.2144, isActive: true },
      { id: "HUB-KNR", name: "Kannur", nameMl: "കണ്ണൂർ", code: "KNR", state: "Kerala", lat: 11.8745, lng: 75.3704, isActive: true },
      { id: "HUB-DEL", name: "Delhi", nameMl: "ഡൽഹി", code: "DEL", state: "Delhi", lat: 28.6139, lng: 77.2090, isActive: true },
      { id: "HUB-ASM", name: "Assam", nameMl: "അസം", code: "ASM", state: "Assam", lat: 26.1445, lng: 91.7362, isActive: true },
      { id: "HUB-BLR", name: "Bengaluru", nameMl: "ബെംഗളൂരു", code: "BLR", state: "Karnataka", lat: 12.9716, lng: 77.5946, isActive: true },
      { id: "HUB-CJB", name: "Coimbatore", nameMl: "കോയമ്പത്തൂർ", code: "CJB", state: "Tamil Nadu", lat: 11.0168, lng: 76.9558, isActive: true },
      { id: "HUB-MAA", name: "Chennai", nameMl: "ചെന്നൈ", code: "MAA", state: "Tamil Nadu", lat: 13.0827, lng: 80.2707, isActive: true },
      { id: "HUB-BOM", name: "Mumbai", nameMl: "മുംബൈ", code: "BOM", state: "Maharashtra", lat: 19.0760, lng: 72.8777, isActive: true },
    ];
  })();

  getHubs(): HubLocation[] {
    return this.hubs.filter(h => h.isActive);
  }

  getAllHubs(): HubLocation[] {
    return this.hubs;
  }

  addHub(hub: Omit<HubLocation, "id">): HubLocation {
    const id = "HUB-" + hub.code.toUpperCase();
    const newHub: HubLocation = {
      ...hub,
      id,
      code: hub.code.toUpperCase(),
      isActive: true,
      updatedAt: new Date().toISOString(),
    };
    this.hubs = [newHub, ...this.hubs.filter(h => h.id !== id)];
    try {
      localStorage.setItem("sf_custom_hubs", JSON.stringify(this.hubs));
    } catch (_) {}
    this.notify();
    return newHub;
  }

  updateHub(id: string, updates: Partial<HubLocation>): HubLocation | null {
    const idx = this.hubs.findIndex(h => h.id === id);
    if (idx === -1) return null;
    this.hubs[idx] = { ...this.hubs[idx], ...updates, updatedAt: new Date().toISOString() };
    try {
      localStorage.setItem("sf_custom_hubs", JSON.stringify(this.hubs));
    } catch (_) {}
    this.notify();
    return this.hubs[idx];
  }

  deleteHub(id: string): void {
    this.hubs = this.hubs.filter(h => h.id !== id);
    try {
      localStorage.setItem("sf_custom_hubs", JSON.stringify(this.hubs));
    } catch (_) {}
    this.notify();
  }

  vehicles: Vehicle[] = [];
  shipments: Shipment[] = [];
  alerts: FleetAlert[] = [];
  approvals: PendingApproval[] = [];
  auditLogs: AuditLogItem[] = [];
  releases: AppRelease[] = [];
  team: TeamMember[] = [];

  currentUser: UserSession | null = null;

  private listeners: Set<() => void> = new Set();
  private isSyncing = false;

  async syncAllFromBackendAndDatabase(): Promise<boolean> {
    if (this.isSyncing) return false;
    this.isSyncing = true;
    try {
      const [rawShipments, rawDrivers, rawVehicles, rawApprovals, rawReleases] = await Promise.all([
        fetchLiveShipments(),
        fetchLiveDrivers(),
        fetchLiveVehicles(),
        fetchPendingApprovalsApi(),
        fetchLiveReleases(),
      ]);

      if (Array.isArray(rawDrivers)) {
        this.drivers = rawDrivers.map((d: any) => {
          const status = toDriverStatus(d.availability);
          return {
            id: d.user_id || d.id,
            name: d.name || d.users?.name || 'Driver',
            phone: d.phone || d.users?.phone || '',
            status,
            lic: d.license_no || d.licence_no || '',
            licExp: d.licence_expiry || '',
            onTime: 0,
            trips: 0,
            vehicle: d.vehicle_plate || '',
            version: '',
            emergencyContact: d.emergency_contact_phone || undefined,
          };
        });
      }

      if (Array.isArray(rawVehicles)) {
        this.vehicles = rawVehicles.map((v: any) => ({
          id: v.id,
          reg: v.reg_no,
          type: toVehicleType(v.type),
          cap: v.capacity_kg ? +(v.capacity_kg / 1000).toFixed(1) : 0,
          status: (v.status === 'on_trip' ? 'On Trip' : 'Available') as Vehicle['status'],
          driver: v.default_driver_id || '',
          docExp: v.doc_expiry || '',
          km: 0,
        }));
      }

      if (Array.isArray(rawShipments)) {
        this.shipments = rawShipments.map((s: any) => {
          const fromCity = extractCity(s.pickup_address || s.origin, s.origin || '');
          const toCity = extractCity(s.drop_address || s.destination, s.destination || '');
          const frontendStatus = toFrontendStatus(s.status);
          const prog =
            frontendStatus === 'In Transit'
              ? 0.45
              : frontendStatus === 'Delivered'
              ? 1
              : frontendStatus === 'Reached Drop'
              ? 0.95
              : 0.1;
          return {
            id: s.code || s.id,
            from: fromCity,
            to: toCity,
            pAddr: s.pickup_address,
            dAddr: s.drop_address,
            goods: s.goods_description || s.goods_type || '',
            qty: 1,
            wt: Number(s.weight_tons ?? (s.weight_kg ? s.weight_kg / 1000 : 0)),
            status: frontendStatus,
            sched: s.reporting_time || s.scheduled_at || s.created_at || '',
            driver: s.assigned_driver_id || s.driver_id || s.driver?.id || null,
            vehicle: s.assigned_vehicle_reg || s.vehicle_id || s.vehicle?.id || null,
            prog,
            delayed: false,
            consignee: s.drop_contact_name || '',
            cphone: s.recipient_phone || s.drop_contact_phone || '',
            version: s.version || 1,
          };
        });
      }

      if (Array.isArray(rawApprovals)) {
        this.approvals = rawApprovals.map((p: any) => ({
          id: p.user_id || p.id,
          name: p.name || p.users?.name || 'Driver Applicant',
          phone: p.phone || p.users?.phone || '',
          lic: p.license_no || p.licence_no || '',
          type: p.licence_type || '',
          exp: p.licence_expiry || '',
          veh: p.vehicle_plate || p.vehicle_ownership || '',
          emg: p.emergency_contact_phone ? `${p.emergency_contact_name || ''} (${p.emergency_contact_phone})` : '',
          at: p.created_at || new Date().toISOString(),
        }));
      }

      if (Array.isArray(rawReleases)) {
        this.releases = rawReleases.map((r: any) => ({
          id: r.id,
          flavor: r.flavor,
          versionCode: r.version_code,
          versionName: r.version_name,
          minSupportedVersionCode: r.min_supported_version_code,
          fileSizeMb: +(r.file_size_bytes / (1024 * 1024)).toFixed(1),
          sha256: r.sha256_checksum,
          releaseNotesEn: r.release_notes_en || '',
          releaseNotesMl: r.release_notes_ml || '',
          rolloutPercentage: r.rollout_percentage ?? 0,
          isHalted: r.is_halted ?? false,
          createdAt: r.created_at,
        }));
      }

      // Compute dynamic real alerts
      const liveAlerts: FleetAlert[] = [];
      this.approvals.forEach((app) => {
        liveAlerts.push({
          id: 'alt-app-' + app.id,
          type: 'Pending',
          severity: 'warning',
          ic: 'doc',
          title: 'Driver KYC Verification Required',
          sub: `${app.name} (${app.lic}) submitted license for verification`,
          act: 'Verify Applicant',
        });
      });

      this.shipments
        .filter((s) => s.status === 'Created' && !s.driver)
        .forEach((s) => {
          liveAlerts.push({
            id: 'alt-unassigned-' + s.id,
            type: 'Critical',
            severity: 'serious',
            ic: 'warn',
            title: `Unassigned Shipment ${s.id}`,
            sub: `${s.from} → ${s.to} awaiting driver & vehicle assignment`,
            act: 'Assign Fleet',
            sid: s.id,
          });
        });

      const activeInTransit = this.shipments.filter((s) => s.status === 'In Transit');
      if (activeInTransit.length > 0) {
        const top = activeInTransit[0];
        const driverName = this.drivers.find((d) => d.id === top.driver)?.name || 'Driver';
        liveAlerts.push({
          id: 'alt-transit-' + top.id,
          type: 'Pending',
          severity: 'info',
          ic: 'clock',
          title: 'Active Shipment In Transit',
          sub: `${top.id} en route to ${top.to} (${driverName})`,
          act: 'Track Live',
          sid: top.id,
        });
      }

      this.alerts = liveAlerts;
      this.notify();
      return true;
    } catch (err) {
      console.warn('Sync all error:', err);
      throw err;
    } finally {
      this.isSyncing = false;
    }
  }

  subscribe(listener: () => void) {
    this.listeners.add(listener);
    return () => {
      this.listeners.delete(listener);
    };
  }

  notify() {
    this.listeners.forEach((l) => l());
  }

  log(action: string, entity: string, detail: string = '') {
    const item: AuditLogItem = {
      id: 'aud-' + Date.now(),
      t: new Date().toISOString(),
      who: this.currentUser ? this.currentUser.name : 'System',
      a: action,
      e: entity,
      d: detail,
    };
    this.auditLogs.unshift(item);
    this.notify();
  }

  // Auth
  login(user: UserSession): UserSession {
    this.currentUser = user;
    this.log('Signed in', 'Operations Console', `Role: ${user.roleTitle}`);
    this.notify();
    return user;
  }

  logout() {
    if (this.currentUser) {
      this.log('Signed out', 'Operations Console');
    }
    clearAuthToken();
    this.currentUser = null;
    this.notify();
  }

  // Shipments
  createShipment(data: Omit<Shipment, 'id' | 'prog' | 'version'>): Shipment {
    const tempCode = `TC-2026-${String(Math.floor(100000 + Math.random() * 900000))}`;
    const newShipment: Shipment = {
      ...data,
      id: tempCode,
      prog: 0,
      version: 1,
    };
    this.shipments.unshift(newShipment);
    this.log('Created shipment', tempCode, `${newShipment.from} → ${newShipment.to}, ${newShipment.wt} t`);
    this.notify();

    // Async push to backend & database
    createShipmentApi({
      from: newShipment.from,
      to: newShipment.to,
      pickupAddress: newShipment.pAddr || `${newShipment.from} Industrial Hub`,
      dropAddress: newShipment.dAddr || `${newShipment.to} Logistics Yard`,
      goods: newShipment.goods,
      wt: newShipment.wt,
      sched: newShipment.sched,
      consignee: newShipment.consignee,
      cphone: newShipment.cphone,
      driver: newShipment.driver,
      vehicle: newShipment.vehicle,
      status: newShipment.status,
    })
      .then((created) => {
        if (created?.code && created.code !== tempCode) {
          newShipment.id = created.code;
          this.notify();
        }
      })
      .catch((err) => {
        console.warn('Backend createShipment error:', err);
      });

    return newShipment;
  }

  updateShipment(id: string, updates: Partial<Shipment>, expectedVersion?: number): Shipment {
    const idx = this.shipments.findIndex((s) => s.id === id);
    if (idx === -1) throw new Error(`Shipment ${id} not found`);

    const current = this.shipments[idx];
    if (expectedVersion !== undefined && current.version !== expectedVersion) {
      const err: any = new Error('Conflict detected');
      err.status = 409;
      err.current = current;
      throw err;
    }

    const updated: Shipment = {
      ...current,
      ...updates,
      version: current.version + 1,
    };
    this.shipments[idx] = updated;

    this.log(
      'Updated shipment',
      id,
      Object.keys(updates)
        .map((k) => `${k}: ${(updates as any)[k]}`)
        .join(', ')
    );
    this.notify();
    return updated;
  }

  cancelShipment(id: string, reason: string): Shipment {
    const s = this.shipments.find((x) => x.id === id);
    if (!s) throw new Error(`Shipment ${id} not found`);
    s.status = 'Cancelled';
    s.note = reason;
    s.version += 1;
    this.log('Cancelled shipment', id, reason);
    this.notify();
    return s;
  }

  reassignShipment(id: string, driverId: string, vehicleId: string, reason?: string): Shipment {
    const s = this.shipments.find((x) => x.id === id);
    if (!s) throw new Error(`Shipment ${id} not found`);

    const prevDriver = s.driver;
    s.driver = driverId;
    s.vehicle = vehicleId;
    if (['Created', 'Rejected'].includes(s.status)) {
      s.status = 'Assigned';
    }
    s.version += 1;

    // Resolve any pending reject alert for this shipment
    const alert = this.alerts.find((a) => a.sid === id);
    if (alert) alert.done = true;

    this.log(
      'Reassigned shipment',
      id,
      `Driver: ${prevDriver || 'None'} → ${driverId}${reason ? ` (${reason})` : ''}`
    );
    this.notify();

    // Async push to backend & database
    assignShipmentApi(id, driverId, vehicleId).catch((err) => {
      console.warn('Backend assignShipment error:', err);
    });

    return s;
  }

  // Approvals
  approveDriver(applicantId: string, verificationNote: string): Driver {
    const pIdx = this.approvals.findIndex((p) => p.id === applicantId);
    const p = pIdx !== -1 ? this.approvals[pIdx] : null;

    const newDriver: Driver = {
      id: applicantId,
      name: p?.name || 'Approved Driver',
      phone: p?.phone || '',
      lic: p?.lic || '',
      licExp: p?.exp || new Date(Date.now() + 5 * 365 * 86400000).toISOString(),
      status: 'Available',
      onTime: 95,
      trips: 0,
      vehicle: '',
      version: '2.1.0',
      emergencyContact: p?.emg,
    };

    if (pIdx !== -1) {
      this.approvals.splice(pIdx, 1);
    }
    this.drivers.push(newDriver);
    this.log('Approved driver', newDriver.name, `Note: ${verificationNote || 'Licence verified'}`);
    this.notify();

    approveDriverApi(applicantId)
      .then(() => this.syncAllFromBackendAndDatabase())
      .catch((err) => console.warn('Backend approve driver error:', err));

    return newDriver;
  }

  rejectDriver(applicantId: string, reason: string) {
    const pIdx = this.approvals.findIndex((p) => p.id === applicantId);
    if (pIdx !== -1) {
      const p = this.approvals[pIdx];
      this.approvals.splice(pIdx, 1);
      this.log('Rejected driver', p.name, `Reason: ${reason}`);
      this.notify();
    }

    rejectDriverApi(applicantId, reason)
      .then(() => this.syncAllFromBackendAndDatabase())
      .catch((err) => console.warn('Backend reject driver error:', err));
  }

  // Credentials
  resetDriverPin(driverId: string): string {
    const d = this.drivers.find((x) => x.id === driverId);
    if (!d) throw new Error('Driver not found');
    const pin = Math.floor(1000 + Math.random() * 9000).toString();
    this.log('Reset driver PIN', d.name, `New PIN generated`);
    this.notify();
    return pin;
  }

  revokeDriverDevice(driverId: string) {
    const d = this.drivers.find((x) => x.id === driverId);
    if (!d) throw new Error('Driver not found');
    this.log('Revoked device session', d.name);
    this.notify();
  }

  // Releases: synced directly to Supabase and broadcasts to Android APK
  async publishNewApkRelease(rel: {
    flavor: 'direct' | 'play';
    versionCode: number;
    versionName: string;
    minSupportedVersionCode: number;
    apkUrl: string;
    sha256: string;
    fileSizeMb: number;
    releaseNotesEn: string;
    releaseNotesMl: string;
    rolloutPercentage: number;
  }) {
    const newRelease: AppRelease = {
      id: 'rel-' + Date.now(),
      flavor: rel.flavor,
      versionCode: rel.versionCode,
      versionName: rel.versionName,
      minSupportedVersionCode: rel.minSupportedVersionCode,
      fileSizeMb: rel.fileSizeMb,
      sha256: rel.sha256,
      releaseNotesEn: rel.releaseNotesEn,
      releaseNotesMl: rel.releaseNotesMl,
      rolloutPercentage: rel.rolloutPercentage,
      isHalted: false,
      createdAt: new Date().toISOString(),
    };

    this.releases.unshift(newRelease);
    this.log('Published APK release', rel.versionName, `Build: ${rel.versionCode}`);
    this.notify();

    // Push to Supabase app_releases table so Android devices detect it
    try {
      await publishApkRelease({
        flavor: rel.flavor,
        version_code: rel.versionCode,
        version_name: rel.versionName,
        min_supported_version_code: rel.minSupportedVersionCode,
        apk_url: rel.apkUrl,
        sha256_checksum: rel.sha256,
        file_size_bytes: Math.round(rel.fileSizeMb * 1024 * 1024),
        release_notes_en: rel.releaseNotesEn,
        release_notes_ml: rel.releaseNotesMl,
        rollout_percentage: rel.rolloutPercentage,
      });
    } catch (e) {
      console.warn('Could not sync to Supabase table:', e);
    }
  }

  updateRollout(releaseId: string, percentage: number) {
    const rel = this.releases.find((r) => r.id === releaseId);
    if (!rel) return;
    rel.rolloutPercentage = percentage;
    this.log('Updated app rollout', rel.versionName, `New target: ${percentage}%`);
    this.notify();
  }

  toggleHaltRelease(releaseId: string) {
    const rel = this.releases.find((r) => r.id === releaseId);
    if (!rel) return;
    rel.isHalted = !rel.isHalted;
    this.log(rel.isHalted ? 'Emergency halted release' : 'Resumed release', rel.versionName);
    this.notify();
  }

  // Team
  addTeamMember(member: Omit<TeamMember, 'id' | 'createdAt' | 'lastLogin'>) {
    const newMember: TeamMember = {
      ...member,
      id: 'user-' + (this.team.length + 1),
      createdAt: new Date().toISOString(),
      lastLogin: 'Never',
    };
    this.team.push(newMember);
    this.log('Created team member', newMember.name, `Role: ${newMember.role}`);
    this.notify();
  }

  toggleTeamMember(id: string) {
    const m = this.team.find((x) => x.id === id);
    if (!m) return;
    m.isActive = !m.isActive;
    this.log(m.isActive ? 'Activated team member' : 'Deactivated team member', m.name);
    this.notify();
  }
}

export const fleetStore = new FleetStore();
