/**
 * SmartFleet Unified Storage Layer
 * Supports:
 *  1. Supabase JS Client (@supabase/supabase-js) via SUPABASE_URL & SUPABASE_KEY
 *  2. Direct PostgreSQL Pool (pg) via DATABASE_URL
 *  3. Zero-Config Embedded Transactional Memory Store (instant offline / CI / local development fallback)
 */

const { hashPin } = require("./auth");

// Check available drivers
let supabaseClient = null;
let pgPool = null;

if (process.env.SUPABASE_URL && process.env.SUPABASE_KEY) {
  try {
    const { createClient } = require("@supabase/supabase-js");
    supabaseClient = createClient(process.env.SUPABASE_URL, process.env.SUPABASE_KEY);
    console.log("[SmartFleet Store] Connected to Supabase:", process.env.SUPABASE_URL);
  } catch (err) {
    console.warn("[SmartFleet Store] Supabase client init warning:", err.message);
  }
} else if (process.env.DATABASE_URL) {
  try {
    const { Pool } = require("pg");
    pgPool = new Pool({ connectionString: process.env.DATABASE_URL });
    console.log("[SmartFleet Store] Connected to PostgreSQL Pool");
  } catch (err) {
    console.warn("[SmartFleet Store] PG Pool init warning:", err.message);
  }
}

// -----------------------------------------------------------------------------
// Embedded In-Memory Store (Mirror of Supabase & Android Room Database Schema)
// -----------------------------------------------------------------------------
const memoryStore = {
  users: [
    {
      id: "c0000000-0000-0000-0000-000000000001",
      role: "admin",
      name: "Jishnu PG (Admin)",
      phone: "9847012345",
      email: "jishnupg2005@gmail.com",
      pin_hash: null,
      status: "active",
      company: "SmartFleet Global",
      plate: null,
      license: null,
      created_at: new Date().toISOString(),
    },
    {
      id: "b0000000-0000-0000-0000-000000000001",
      role: "driver",
      name: "Jishnu",
      phone: "9876543210",
      email: "jishnu.driver@smartfleet.io",
      pin_hash: null,
      status: "active",
      plate: "KL-07-CD-5678",
      license: "DL-KL07-202400999",
      created_at: new Date().toISOString(),
    },
  ],

  drivers: [
    {
      user_id: "b0000000-0000-0000-0000-000000000001",
      name: "Jishnu",
      phone: "9876543210",
      vehicle_plate: "KL-07-CD-5678",
      license_no: "DL-KL07-202400999",
      status: "active",
      availability: "available",
      current_lat: 9.9312,
      current_lng: 76.2673,
      speed_kmh: 0.0,
      last_seen_at: new Date().toISOString(),
    },
  ],

  shipments: [
    {
      id: "SHP-2026-001",
      origin: "Cochin Marine Terminal",
      destination: "Bangalore Whitefield Logistics Hub",
      goods_type: "Container Electronics & Components",
      weight_tons: 18.5,
      distance_km: 542.0,
      status: "assigned",
      reporting_time: new Date(Date.now() + 3600000 * 4).toISOString(),
      pickup_address: "Wharf Road, Willingdon Island, Kochi, Kerala 682003",
      drop_address: "EPIP Zone, Whitefield, Bengaluru, Karnataka 560066",
      assigned_driver_id: "b0000000-0000-0000-0000-000000000001",
      assigned_driver_name: "Rahul Nair",
      assigned_driver_phone: "9876543210",
      assigned_vehicle_reg: "KL-07-CD-5678",
      current_milestone: "assigned",
      is_offline_queued: false,
      created_at: new Date().toISOString(),
      updated_at: new Date().toISOString(),
    },
    {
      id: "SHP-2026-002",
      origin: "Chennai Port Terminal",
      destination: "Coimbatore Industrial Area",
      goods_type: "Automotive Machinery Parts",
      weight_tons: 22.0,
      distance_km: 508.0,
      status: "created",
      reporting_time: new Date(Date.now() + 3600000 * 8).toISOString(),
      pickup_address: "Rajaji Salai, Chennai Port, Chennai, Tamil Nadu 600001",
      drop_address: "Peelamedu, Coimbatore, Tamil Nadu 641004",
      assigned_driver_id: null,
      assigned_driver_name: null,
      assigned_driver_phone: null,
      assigned_vehicle_reg: null,
      current_milestone: "created",
      is_offline_queued: false,
      created_at: new Date().toISOString(),
      updated_at: new Date().toISOString(),
    },
    {
      id: "SHP-2026-003",
      origin: "Trivandrum Central Depot",
      destination: "Kozhikode Distribution Center",
      goods_type: "FMCG Packaged Goods",
      weight_tons: 12.4,
      distance_km: 395.0,
      status: "transit",
      reporting_time: new Date(Date.now() - 3600000 * 2).toISOString(),
      pickup_address: "Thampanoor, Thiruvananthapuram, Kerala 695001",
      drop_address: "Mavoor Road, Kozhikode, Kerala 673004",
      assigned_driver_id: "b0000000-0000-0000-0000-000000000002",
      assigned_driver_name: "Anand Kumar",
      assigned_driver_phone: "9876543211",
      assigned_vehicle_reg: "KL-01-AB-1234",
      current_milestone: "transit",
      is_offline_queued: false,
      created_at: new Date().toISOString(),
      updated_at: new Date().toISOString(),
    },
  ],

  location_pings: [],
  proof_of_delivery: [],
  notifications: [],
};

// Helper to format shipment to match Android Room ShipmentEntity
function formatShipment(s) {
  if (!s) return null;
  return {
    id: s.id,
    origin: s.origin,
    destination: s.destination,
    goodsType: s.goods_type || s.goodsType || "General Freight",
    goods_type: s.goods_type || s.goodsType || "General Freight",
    weightTons: Number(s.weight_tons != null ? s.weight_tons : s.weightTons || 0),
    weight_tons: Number(s.weight_tons != null ? s.weight_tons : s.weightTons || 0),
    distanceKm: Number(s.distance_km != null ? s.distance_km : s.distanceKm || 0),
    distance_km: Number(s.distance_km != null ? s.distance_km : s.distanceKm || 0),
    status: s.status,
    reportingTime: s.reporting_time || s.reportingTime || null,
    reporting_time: s.reporting_time || s.reportingTime || null,
    pickupAddress: s.pickup_address || s.pickupAddress || null,
    pickup_address: s.pickup_address || s.pickupAddress || null,
    dropAddress: s.drop_address || s.dropAddress || null,
    drop_address: s.drop_address || s.dropAddress || null,
    assignedDriverId: s.assigned_driver_id || s.assignedDriverId || null,
    assigned_driver_id: s.assigned_driver_id || s.assignedDriverId || null,
    assignedDriverName: s.assigned_driver_name || s.assignedDriverName || null,
    assigned_driver_name: s.assigned_driver_name || s.assignedDriverName || null,
    assignedDriverPhone: s.assigned_driver_phone || s.assignedDriverPhone || null,
    assigned_driver_phone: s.assigned_driver_phone || s.assignedDriverPhone || null,
    recipientPhone: s.recipient_phone || s.recipientPhone || null,
    assignedVehicleReg: s.assigned_vehicle_reg || s.assignedVehicleReg || null,
    assigned_vehicle_reg: s.assigned_vehicle_reg || s.assignedVehicleReg || null,
    driver: (s.assigned_driver_id || s.assignedDriverId)
      ? {
          id: s.assigned_driver_id || s.assignedDriverId,
          name: s.assigned_driver_name || s.assignedDriverName,
          phone: s.assigned_driver_phone || s.assignedDriverPhone,
          plate: s.assigned_vehicle_reg || s.assignedVehicleReg,
        }
      : null,
    currentMilestone: s.current_milestone || s.currentMilestone || s.status || "created",
    current_milestone: s.current_milestone || s.currentMilestone || s.status || "created",
    isOfflineQueued: Boolean(s.is_offline_queued || s.isOfflineQueued),
    is_offline_queued: Boolean(s.is_offline_queued || s.isOfflineQueued),
    updatedAt: s.updated_at ? new Date(s.updated_at).getTime() : Date.now(),
    updated_at: s.updated_at || new Date().toISOString(),
    createdAt: s.created_at ? new Date(s.created_at).getTime() : Date.now(),
    created_at: s.created_at || new Date().toISOString(),
  };
}

// -----------------------------------------------------------------------------
// Store API Implementation
// -----------------------------------------------------------------------------
const store = {
  // 1. User operations
  async findUserByPhone(phone) {
    const cleanPhone = String(phone).trim();
    if (supabaseClient) {
      try {
        const { data, error } = await supabaseClient
          .from("users")
          .select("*")
          .eq("phone", cleanPhone)
          .maybeSingle();
        if (!error && data) return data;
      } catch (e) {
        console.warn("[Store] Supabase findUserByPhone error, falling back to memory:", e.message);
      }
    }
    return memoryStore.users.find((u) => u.phone === cleanPhone) || null;
  },

  async findUserByEmail(email) {
    const cleanEmail = String(email).trim().toLowerCase();
    if (supabaseClient) {
      try {
        const { data, error } = await supabaseClient
          .from("users")
          .select("*")
          .ilike("email", cleanEmail)
          .maybeSingle();
        if (!error && data) return data;
      } catch (e) {
        console.warn("[Store] Supabase findUserByEmail error, falling back to memory:", e.message);
      }
    }
    return memoryStore.users.find((u) => u.email && u.email.toLowerCase() === cleanEmail) || null;
  },

  async getHubs() {
    if (supabaseClient) {
      try {
        const { data, error } = await supabaseClient.from("hubs").select("*").eq("is_active", true);
        if (!error && data && data.length > 0) return data;
      } catch (_) {}
    }
    return memoryStore.hubs || [];
  },

  async createHub(hubData) {
    const newHub = {
      id: "HUB-" + (hubData.code || "HUB").toUpperCase(),
      ...hubData,
      created_at: new Date().toISOString(),
    };
    if (supabaseClient) {
      try {
        await supabaseClient.from("hubs").upsert(newHub);
      } catch (_) {}
    }
    if (!memoryStore.hubs) memoryStore.hubs = [];
    memoryStore.hubs.push(newHub);
    return newHub;
  },

  async updateHub(id, updates) {
    if (supabaseClient) {
      try {
        await supabaseClient.from("hubs").update(updates).eq("id", id);
      } catch (_) {}
    }
    const idx = (memoryStore.hubs || []).findIndex(h => h.id === id);
    if (idx !== -1) {
      memoryStore.hubs[idx] = { ...memoryStore.hubs[idx], ...updates };
      return memoryStore.hubs[idx];
    }
    return null;
  },

  async deleteHub(id) {
    if (supabaseClient) {
      try {
        await supabaseClient.from("hubs").delete().eq("id", id);
      } catch (_) {}
    }
    if (memoryStore.hubs) {
      memoryStore.hubs = memoryStore.hubs.filter(h => h.id !== id);
    }
    return true;
  },

  async createUser({ name, phone, plate, license, pin, role = "driver", status = "pending_verification" }) {
    const id = `usr-${Date.now()}-${Math.floor(Math.random() * 1000)}`;
    const pinHash = hashPin(pin);
    const userRecord = {
      id,
      role,
      name: name.trim(),
      phone: phone.trim(),
      email: `${phone.trim()}@smartfleet.local`,
      pin_hash: pinHash,
      status,
      plate: plate ? plate.trim() : null,
      license: license ? license.trim() : null,
      created_at: new Date().toISOString(),
      updated_at: new Date().toISOString(),
    };

    if (supabaseClient) {
      try {
        const { data, error } = await supabaseClient.from("users").insert(userRecord).select().maybeSingle();
        if (!error && data) {
          // Also create driver entry if role === driver
          if (role === "driver") {
            await supabaseClient.from("drivers").insert({
              user_id: data.id,
              name: data.name,
              phone: data.phone,
              vehicle_plate: plate,
              license_no: license,
              status: status,
              availability: "available",
            });
          }
          return data;
        }
      } catch (e) {
        console.warn("[Store] Supabase createUser error, falling back to memory:", e.message);
      }
    }

    // In memory store
    memoryStore.users.push(userRecord);
    if (role === "driver") {
      memoryStore.drivers.push({
        user_id: id,
        name: userRecord.name,
        phone: userRecord.phone,
        vehicle_plate: userRecord.plate,
        license_no: userRecord.license,
        status: userRecord.status,
        availability: "available",
        current_lat: null,
        current_lng: null,
        speed_kmh: 0.0,
        last_seen_at: new Date().toISOString(),
      });
    }

    return userRecord;
  },

  // 2. Shipments operations
  async listShipments({ status, driverId } = {}) {
    if (supabaseClient) {
      try {
        let query = supabaseClient.from("shipments").select("*").order("created_at", { ascending: false });
        if (status) query = query.eq("status", status);
        if (driverId) query = query.eq("assigned_driver_id", driverId);
        const { data, error } = await query;
        if (!error && data) return data.map(formatShipment);
      } catch (e) {
        console.warn("[Store] Supabase listShipments error, falling back to memory:", e.message);
      }
    }

    let list = [...memoryStore.shipments];
    if (status) {
      list = list.filter((s) => s.status.toLowerCase() === status.toLowerCase());
    }
    if (driverId) {
      list = list.filter((s) => s.assigned_driver_id === driverId);
    }
    return list.map(formatShipment);
  },

  async findShipmentById(id) {
    if (supabaseClient) {
      try {
        const { data, error } = await supabaseClient.from("shipments").select("*").eq("id", id).maybeSingle();
        if (!error && data) return formatShipment(data);
      } catch (e) {
        console.warn("[Store] Supabase findShipmentById error, falling back to memory:", e.message);
      }
    }
    const found = memoryStore.shipments.find((s) => s.id === id);
    return found ? formatShipment(found) : null;
  },

  async dispatchShipment(shipmentId, driverId, vehicleReg) {
    // Look up driver
    let driver = memoryStore.drivers.find((d) => d.user_id === driverId || d.phone === driverId);
    if (!driver) {
      const user = memoryStore.users.find((u) => u.id === driverId || u.phone === driverId);
      if (user) {
        driver = {
          user_id: user.id,
          name: user.name,
          phone: user.phone,
          vehicle_plate: vehicleReg || user.plate,
        };
      }
    }

    const driverName = driver ? driver.name : "Assigned Driver";
    const driverPhone = driver ? driver.phone : null;
    const finalReg = vehicleReg || (driver ? driver.vehicle_plate : null) || "KL-07-FLEET";

    const updates = {
      status: "assigned",
      assigned_driver_id: driver ? driver.user_id : driverId,
      assigned_driver_name: driverName,
      assigned_driver_phone: driverPhone,
      assigned_vehicle_reg: finalReg,
      current_milestone: "assigned",
      updated_at: new Date().toISOString(),
    };

    if (supabaseClient) {
      try {
        const { data, error } = await supabaseClient.from("shipments").update(updates).eq("id", shipmentId).select().maybeSingle();
        if (!error && data) {
          // Trigger notification in Supabase
          await supabaseClient.from("notifications").insert({
            user_id: updates.assigned_driver_id,
            shipment_id: shipmentId,
            title: "New Shipment Dispatched",
            message: `You have been assigned trip ${shipmentId} from ${data.origin} to ${data.destination}`,
            type: "dispatch",
          });
          return formatShipment(data);
        }
      } catch (e) {
        console.warn("[Store] Supabase dispatch error, falling back to memory:", e.message);
      }
    }

    const idx = memoryStore.shipments.findIndex((s) => s.id === shipmentId);
    if (idx === -1) {
      throw new Error(`Shipment ${shipmentId} not found`);
    }

    memoryStore.shipments[idx] = {
      ...memoryStore.shipments[idx],
      ...updates,
    };

    // Add notification
    const notification = {
      id: `notif-${Date.now()}`,
      user_id: updates.assigned_driver_id,
      shipment_id: shipmentId,
      title: "New Shipment Dispatched",
      message: `You have been assigned trip ${shipmentId} to ${memoryStore.shipments[idx].destination}`,
      type: "dispatch",
      read: false,
      created_at: new Date().toISOString(),
    };
    memoryStore.notifications.push(notification);

    return {
      shipment: formatShipment(memoryStore.shipments[idx]),
      notification,
    };
  },

  async updateShipmentStatus(shipmentId, status, note = null) {
    const validStatuses = ["created", "assigned", "accepted", "loading", "transit", "arriving", "delivered", "cancelled", "rejected"];
    const normalizedStatus = String(status).toLowerCase().trim();
    if (!validStatuses.includes(normalizedStatus)) {
      throw new Error(`Invalid status: ${status}. Must be one of: ${validStatuses.join(", ")}`);
    }

    const updates = {
      status: normalizedStatus,
      current_milestone: normalizedStatus,
      updated_at: new Date().toISOString(),
    };

    if (supabaseClient) {
      try {
        const { data, error } = await supabaseClient.from("shipments").update(updates).eq("id", shipmentId).select().maybeSingle();
        if (!error && data) return formatShipment(data);
      } catch (e) {
        console.warn("[Store] Supabase updateStatus error, falling back to memory:", e.message);
      }
    }

    const idx = memoryStore.shipments.findIndex((s) => s.id === shipmentId);
    if (idx === -1) {
      throw new Error(`Shipment ${shipmentId} not found`);
    }

    memoryStore.shipments[idx] = {
      ...memoryStore.shipments[idx],
      ...updates,
      statusNote: note || undefined,
    };

    return formatShipment(memoryStore.shipments[idx]);
  },

  // 3. Telemetry operations
  async recordTelemetry(shipmentId, telemetryData) {
    const { lat, lng, speed, speedKmh, speed_kmh, bearing, accuracy, timestamp, driverId } = telemetryData;
    const finalSpeed = Number(speed != null ? speed : (speedKmh != null ? speedKmh : (speed_kmh || 0)));
    const finalLat = Number(lat);
    const finalLng = Number(lng);

    const ping = {
      id: memoryStore.location_pings.length + 1,
      local_id: Date.now(),
      shipment_id: shipmentId,
      driver_id: driverId || null,
      lat: finalLat,
      lng: finalLng,
      speed_kmh: finalSpeed,
      bearing: Number(bearing || 0),
      accuracy: Number(accuracy || 5.0),
      recorded_at: timestamp ? new Date(timestamp).toISOString() : new Date().toISOString(),
      is_synced: true,
      created_at: new Date().toISOString(),
    };

    if (supabaseClient) {
      try {
        await supabaseClient.from("location_pings").insert(ping);
        // Also update driver current location
        if (driverId) {
          await supabaseClient
            .from("drivers")
            .update({
              current_lat: finalLat,
              current_lng: finalLng,
              speed_kmh: finalSpeed,
              last_seen_at: new Date().toISOString(),
            })
            .eq("user_id", driverId);
        }
      } catch (e) {
        console.warn("[Store] Supabase telemetry error, falling back to memory:", e.message);
      }
    }

    memoryStore.location_pings.push(ping);

    // Update driver in memory
    if (driverId) {
      const driver = memoryStore.drivers.find((d) => d.user_id === driverId);
      if (driver) {
        driver.current_lat = finalLat;
        driver.current_lng = finalLng;
        driver.speed_kmh = finalSpeed;
        driver.last_seen_at = new Date().toISOString();
      }
    }

    return ping;
  },

  // 4. Proof of Delivery (POD)
  async submitPod(shipmentId, podData) {
    const { photo, photos, signature, receiverName, lat, lng } = podData;
    const photoUrls = [];
    if (photo) photoUrls.push(photo);
    if (Array.isArray(photos)) photoUrls.push(...photos);
    if (photoUrls.length === 0) photoUrls.push("https://smartfleet.local/pod/default_photo.jpg");

    const podRecord = {
      id: `pod-${Date.now()}`,
      shipment_id: shipmentId,
      receiver_name: receiverName || "Consignee Manager",
      receiver_otp: null,
      photo_urls: photoUrls,
      signature_url: signature || null,
      lat: lat ? Number(lat) : null,
      lng: lng ? Number(lng) : null,
      delivered_at: new Date().toISOString(),
      is_synced: true,
      created_at: new Date().toISOString(),
    };

    if (supabaseClient) {
      try {
        await supabaseClient.from("proof_of_delivery").upsert(podRecord);
        await supabaseClient.from("shipments").update({
          status: "delivered",
          current_milestone: "delivered",
          updated_at: new Date().toISOString(),
        }).eq("id", shipmentId);
      } catch (e) {
        console.warn("[Store] Supabase POD error, falling back to memory:", e.message);
      }
    }

    memoryStore.proof_of_delivery.push(podRecord);

    // Update shipment status to delivered
    const idx = memoryStore.shipments.findIndex((s) => s.id === shipmentId);
    if (idx !== -1) {
      memoryStore.shipments[idx].status = "delivered";
      memoryStore.shipments[idx].current_milestone = "delivered";
      memoryStore.shipments[idx].updated_at = new Date().toISOString();
    }

    return {
      pod: podRecord,
      shipment: idx !== -1 ? formatShipment(memoryStore.shipments[idx]) : null,
    };
  },

  // 5. Drivers operations
  async listDrivers({ status, availability } = {}) {
    if (supabaseClient) {
      try {
        let query = supabaseClient.from("drivers").select("*");
        if (status) query = query.eq("status", status);
        if (availability) query = query.eq("availability", availability);
        const { data, error } = await query;
        if (!error && data) return data;
      } catch (e) {
        console.warn("[Store] Supabase listDrivers error, falling back to memory:", e.message);
      }
    }

    let list = [...memoryStore.drivers];
    if (status) {
      list = list.filter((d) => d.status.toLowerCase() === status.toLowerCase());
    }
    if (availability) {
      list = list.filter((d) => d.availability.toLowerCase() === availability.toLowerCase());
    }
    return list;
  },

  // Notifications
  async listNotifications(userId) {
    if (userId) {
      return memoryStore.notifications.filter((n) => n.user_id === userId);
    }
    return memoryStore.notifications;
  },
};

module.exports = store;
