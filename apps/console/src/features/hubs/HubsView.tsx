import React, { useState } from "react";
import { fleetStore } from "../../shared/api/client";
import { HubLocation } from "../../shared/api/types";
import { Modal } from "../../shared/ui/Modal";
import { useToast } from "../../shared/ui/Toast";
import { useLanguage } from "../../shared/i18n/LanguageContext";
import { PlusIcon, SearchIcon, MapPinIcon } from "../../shared/icons";

export const HubsView: React.FC = () => {
  const { showToast } = useToast();
  const { isMalayalam } = useLanguage();

  const [hubs, setHubs] = useState<HubLocation[]>(() => fleetStore.getAllHubs());
  const [search, setSearch] = useState("");
  const [filterState, setFilterState] = useState("all");
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingHub, setEditingHub] = useState<HubLocation | null>(null);

  // Form State
  const [name, setName] = useState("");
  const [nameMl, setNameMl] = useState("");
  const [code, setCode] = useState("");
  const [state, setState] = useState("Kerala");
  const [lat, setLat] = useState("");
  const [lng, setLng] = useState("");
  const [address, setAddress] = useState("");

  const refresh = () => {
    setHubs([...fleetStore.getAllHubs()]);
  };

  const handleOpenAdd = () => {
    setEditingHub(null);
    setName("");
    setNameMl("");
    setCode("");
    setState("Kerala");
    setLat("");
    setLng("");
    setAddress("");
    setIsModalOpen(true);
  };

  const handleOpenEdit = (hub: HubLocation) => {
    setEditingHub(hub);
    setName(hub.name);
    setNameMl(hub.nameMl || "");
    setCode(hub.code);
    setState(hub.state);
    setLat(String(hub.lat));
    setLng(String(hub.lng));
    setAddress(hub.address || "");
    setIsModalOpen(true);
  };

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || !code.trim()) {
      showToast(isMalayalam ? "സ്ഥലപ്പേരും കോഡും നൽകണം" : "Name and code are required.");
      return;
    }

    const parsedLat = parseFloat(lat) || 10.0;
    const parsedLng = parseFloat(lng) || 76.0;

    if (editingHub) {
      fleetStore.updateHub(editingHub.id, {
        name: name.trim(),
        nameMl: nameMl.trim(),
        code: code.trim().toUpperCase(),
        state: state.trim(),
        lat: parsedLat,
        lng: parsedLng,
        address: address.trim() || `${name.trim()} Logistics Terminal`,
      });
      showToast(isMalayalam ? "ഹബ്ബ് വിജയകരമായി പുതുക്കി!" : `Hub ${code.toUpperCase()} updated successfully!`);
    } else {
      fleetStore.addHub({
        name: name.trim(),
        nameMl: nameMl.trim(),
        code: code.trim().toUpperCase(),
        state: state.trim(),
        lat: parsedLat,
        lng: parsedLng,
        address: address.trim() || `${name.trim()} Logistics Terminal`,
        isActive: true,
      });
      showToast(isMalayalam ? "പുതിയ ഹബ്ബ് ചേർത്തു! ആപ്പിൽ ലഭ്യമാണ്." : `New location ${name} (${code.toUpperCase()}) added! Synced to APK.`);
    }

    setIsModalOpen(false);
    refresh();
  };

  const handleDelete = (id: string, hubName: string) => {
    if (confirm(isMalayalam ? `${hubName} ഒഴിവാക്കണോ?` : `Remove ${hubName} hub from enterprise directory?`)) {
      fleetStore.deleteHub(id);
      showToast(isMalayalam ? "ഹബ്ബ് നീക്കം ചെയ്തു" : "Hub removed from directory.");
      refresh();
    }
  };

  const filteredHubs = hubs.filter((h) => {
    const q = search.trim().toLowerCase();
    const matchesSearch =
      !q ||
      h.name.toLowerCase().includes(q) ||
      h.code.toLowerCase().includes(q) ||
      (h.nameMl && h.nameMl.includes(q)) ||
      h.state.toLowerCase().includes(q);
    const matchesState = filterState === "all" || (filterState === "Kerala" ? h.state === "Kerala" : h.state !== "Kerala");
    return matchesSearch && matchesState;
  });

  const states = Array.from(new Set(hubs.map((h) => h.state)));

  return (
    <div className="page-wrap" style={{ padding: "24px 28px" }}>
      {/* Top Header */}
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", marginBottom: 24 }}>
        <div>
          <h1 style={{ fontSize: 24, fontWeight: 800, margin: 0, color: "var(--text)" }}>
            {isMalayalam ? "ലോജിസ്റ്റിക്സ് ഹബ്ബുകളും കേന്ദ്രങ്ങളും" : "Locations & Hubs Management"}
          </h1>
          <p style={{ margin: "4px 0 0", color: "var(--text-2)", fontSize: 13.5 }}>
            {isMalayalam
              ? "എന്റർപ്രൈസ് റൂട്ട് കേന്ദ്രങ്ങൾ ഡൈനാമിക്കായി ചേർക്കുക. ഇവിടെ മാറ്റം വരുത്തിയാൽ ആൻഡ്രോയ്ഡ് ആപ്പിലും തത്സമയം അപ്ഡേറ്റ് ആകും."
              : "Dynamically configure origin and destination gateways. All changes sync in realtime to the Android APK."}
          </p>
        </div>
        <button
          className="btn btn-primary"
          onClick={handleOpenAdd}
          style={{
            display: "inline-flex",
            alignItems: "center",
            gap: 8,
            padding: "9px 18px",
            fontWeight: 700,
            borderRadius: 10,
          }}
        >
          <PlusIcon />
          {isMalayalam ? "+ പുതിയ ഹബ്ബ് ചേർക്കുക" : "+ Add New Location"}
        </button>
      </div>

      {/* KPI Stats Strip */}
      <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(200px, 1fr))", gap: 14, marginBottom: 24 }}>
        <div className="card" style={{ padding: 18 }}>
          <div style={{ fontSize: 12, fontWeight: 700, color: "var(--muted)", textTransform: "uppercase", letterSpacing: "0.05em" }}>
            {isMalayalam ? "ആകെ കേന്ദ്രങ്ങൾ" : "Total Gateways"}
          </div>
          <div style={{ fontSize: 28, fontWeight: 900, color: "var(--text)", marginTop: 6 }}>{hubs.length}</div>
        </div>
        <div className="card" style={{ padding: 18 }}>
          <div style={{ fontSize: 12, fontWeight: 700, color: "var(--ok)", textTransform: "uppercase", letterSpacing: "0.05em" }}>
            {isMalayalam ? "സജീവ കേന്ദ്രങ്ങൾ" : "Active Hubs"}
          </div>
          <div style={{ fontSize: 28, fontWeight: 900, color: "var(--ok)", marginTop: 6 }}>
            {hubs.filter((h) => h.isActive).length}
          </div>
        </div>
        <div className="card" style={{ padding: 18 }}>
          <div style={{ fontSize: 12, fontWeight: 700, color: "var(--accent)", textTransform: "uppercase", letterSpacing: "0.05em" }}>
            {isMalayalam ? "റീജിയണൽ / അന്തർസംസ്ഥാന" : "Interstate Corridors"}
          </div>
          <div style={{ fontSize: 28, fontWeight: 900, color: "var(--accent)", marginTop: 6 }}>
            {hubs.filter((h) => h.state !== "Kerala").length}
          </div>
        </div>
      </div>

      {/* Filter and Search Bar */}
      <div className="card" style={{ padding: 14, marginBottom: 20, display: "flex", gap: 12, alignItems: "center" }}>
        <div style={{ position: "relative", flex: 1 }}>
          <input
            type="text"
            className="input"
            placeholder={isMalayalam ? "സ്ഥലം, കോഡ്, അല്ലെങ്കിൽ സംസ്ഥാനം തിരയുക..." : "Search by location, 3-letter code, or state (e.g. Assam, Delhi, DEL)..."}
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            style={{ width: "100%", paddingLeft: 34 }}
          />
          <span style={{ position: "absolute", left: 10, top: "50%", transform: "translateY(-50%)", color: "var(--muted)" }}>
            <SearchIcon />
          </span>
        </div>
        <select className="input" value={filterState} onChange={(e) => setFilterState(e.target.value)} style={{ width: 170 }}>
          <option value="all">{isMalayalam ? "എല്ലാ സംസ്ഥാനങ്ങളും" : "All Corridors"}</option>
          <option value="Kerala">{isMalayalam ? "കേരളം മാത്രം" : "Kerala Intrastate"}</option>
          <option value="Regional">{isMalayalam ? "അന്തർസംസ്ഥാനം (Delhi, Assam...)" : "Interstate / Regional"}</option>
        </select>
      </div>

      {/* Data Table */}
      <div className="card" style={{ overflow: "hidden", padding: 0 }}>
        <table style={{ width: "100%", borderCollapse: "collapse", textAlign: "left", fontSize: 13.5 }}>
          <thead>
            <tr style={{ background: "var(--surface-2)", borderBottom: "1px solid var(--border)" }}>
              <th style={{ padding: "14px 18px", fontWeight: 700, color: "var(--muted)" }}>CODE</th>
              <th style={{ padding: "14px 18px", fontWeight: 700, color: "var(--muted)" }}>LOCATION / CITY</th>
              <th style={{ padding: "14px 18px", fontWeight: 700, color: "var(--muted)" }}>MALAYALAM</th>
              <th style={{ padding: "14px 18px", fontWeight: 700, color: "var(--muted)" }}>STATE</th>
              <th style={{ padding: "14px 18px", fontWeight: 700, color: "var(--muted)" }}>GPS COORDINATES</th>
              <th style={{ padding: "14px 18px", fontWeight: 700, color: "var(--muted)" }}>STATUS</th>
              <th style={{ padding: "14px 18px", fontWeight: 700, color: "var(--muted)", textAlign: "right" }}>ACTIONS</th>
            </tr>
          </thead>
          <tbody>
            {filteredHubs.length === 0 ? (
              <tr>
                <td colSpan={7} style={{ padding: 36, textAlign: "center", color: "var(--muted)" }}>
                  {isMalayalam ? "സ്ഥലങ്ങൾ ഒന്നും കണ്ടെത്തിയില്ല" : "No locations found matching your search."}
                </td>
              </tr>
            ) : (
              filteredHubs.map((hub) => (
                <tr key={hub.id} style={{ borderBottom: "1px solid var(--border)" }}>
                  <td style={{ padding: "14px 18px" }}>
                    <span
                      style={{
                        padding: "3px 8px",
                        borderRadius: 6,
                        background: "var(--accent-soft)",
                        color: "var(--accent)",
                        fontWeight: 800,
                        fontSize: 12,
                        letterSpacing: "0.04em",
                      }}
                    >
                      {hub.code}
                    </span>
                  </td>
                  <td style={{ padding: "14px 18px", fontWeight: 700, color: "var(--text)" }}>{hub.name}</td>
                  <td style={{ padding: "14px 18px", color: "var(--text-2)" }}>{hub.nameMl || "—"}</td>
                  <td style={{ padding: "14px 18px", color: "var(--text-2)" }}>{hub.state}</td>
                  <td style={{ padding: "14px 18px", color: "var(--muted)", fontFamily: "monospace", fontSize: 12 }}>
                    {hub.lat.toFixed(4)}, {hub.lng.toFixed(4)}
                  </td>
                  <td style={{ padding: "14px 18px" }}>
                    <span
                      style={{
                        padding: "2px 8px",
                        borderRadius: 999,
                        background: hub.isActive ? "color-mix(in srgb, var(--ok) 15%, transparent)" : "var(--surface-2)",
                        color: hub.isActive ? "var(--ok)" : "var(--muted)",
                        fontWeight: 700,
                        fontSize: 11,
                      }}
                    >
                      ● {hub.isActive ? (isMalayalam ? "സജീവം" : "Active") : isMalayalam ? "നിഷ്ക്രിയം" : "Inactive"}
                    </span>
                  </td>
                  <td style={{ padding: "14px 18px", textAlign: "right" }}>
                    <button
                      className="btn btn-outline"
                      style={{ padding: "4px 10px", fontSize: 12, marginRight: 8 }}
                      onClick={() => handleOpenEdit(hub)}
                    >
                      {isMalayalam ? "മാറ്റുക" : "Edit"}
                    </button>
                    <button
                      className="btn btn-outline"
                      style={{ padding: "4px 10px", fontSize: 12, color: "var(--crit)", borderColor: "color-mix(in srgb, var(--crit) 30%, transparent)" }}
                      onClick={() => handleDelete(hub.id, hub.name)}
                    >
                      {isMalayalam ? "ഒഴിവാക്കുക" : "Delete"}
                    </button>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {/* Add / Edit Hub Modal */}
      <Modal
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        title={editingHub ? (isMalayalam ? "ഹബ്ബ് മാറ്റുക" : `Edit Hub: ${editingHub.name}`) : isMalayalam ? "പുതിയ കേന്ദ്രം / ഹബ്ബ് ചേർക്കുക" : "Add Enterprise Gateway"}
      >
        <form onSubmit={handleSave} style={{ display: "flex", flexDirection: "column", gap: 14 }}>
          <div>
            <label className="label">{isMalayalam ? "സ്ഥലത്തിന്റെ പേര് (City/State Name)" : "City / Location Name *"}</label>
            <input
              type="text"
              className="input"
              placeholder="e.g. Assam, Delhi, Mumbai, Kozhikode"
              value={name}
              onChange={(e) => {
                setName(e.target.value);
                if (!code && e.target.value.length >= 3) {
                  setCode(e.target.value.slice(0, 3).toUpperCase());
                }
              }}
              required
            />
          </div>

          <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 12 }}>
            <div>
              <label className="label">{isMalayalam ? "3-അക്ഷര കോഡ് (Hub Code) *" : "3-Letter Code *"}</label>
              <input
                type="text"
                className="input"
                placeholder="e.g. ASM, DEL, BOM"
                maxLength={4}
                value={code}
                onChange={(e) => setCode(e.target.value.toUpperCase())}
                required
              />
            </div>
            <div>
              <label className="label">{isMalayalam ? "സംസ്ഥാനം (State) *" : "State / Region *"}</label>
              <input
                type="text"
                className="input"
                placeholder="e.g. Assam, Delhi, Kerala"
                value={state}
                onChange={(e) => setState(e.target.value)}
                required
              />
            </div>
          </div>

          <div>
            <label className="label">{isMalayalam ? "മലയാളം പേര് (Malayalam Translation)" : "Malayalam Name (Optional)"}</label>
            <input
              type="text"
              className="input"
              placeholder="e.g. അസം, ഡൽഹി, മുംബൈ"
              value={nameMl}
              onChange={(e) => setNameMl(e.target.value)}
            />
          </div>

          <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 12 }}>
            <div>
              <label className="label">{isMalayalam ? "Latitude (അക്ഷാംശം)" : "Latitude *"}</label>
              <input
                type="number"
                step="0.0001"
                className="input"
                placeholder="e.g. 26.1445"
                value={lat}
                onChange={(e) => setLat(e.target.value)}
                required
              />
            </div>
            <div>
              <label className="label">{isMalayalam ? "Longitude (രേഖാംശം)" : "Longitude *"}</label>
              <input
                type="number"
                step="0.0001"
                className="input"
                placeholder="e.g. 91.7362"
                value={lng}
                onChange={(e) => setLng(e.target.value)}
                required
              />
            </div>
          </div>

          <div>
            <label className="label">{isMalayalam ? "ടെർമിനൽ വിലാസം (Terminal Address)" : "Terminal / Logistics Address"}</label>
            <input
              type="text"
              className="input"
              placeholder="e.g. Express Inland Freight Depot"
              value={address}
              onChange={(e) => setAddress(e.target.value)}
            />
          </div>

          <div style={{ display: "flex", justifyContent: "flex-end", gap: 10, marginTop: 12 }}>
            <button type="button" className="btn btn-outline" onClick={() => setIsModalOpen(false)}>
              {isMalayalam ? "റദ്ദാക്കുക" : "Cancel"}
            </button>
            <button type="submit" className="btn btn-primary" style={{ fontWeight: 700 }}>
              {isMalayalam ? "സേവ് ചെയ്യുക" : "Save Location"}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
};
