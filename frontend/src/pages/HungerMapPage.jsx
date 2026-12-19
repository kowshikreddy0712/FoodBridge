import React, { useEffect, useMemo, useRef, useState } from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { Link } from 'react-router-dom';
import api, { extractErrorMessage } from '../api/client';
import Icon from '../components/Icon';
import PageHeader from '../components/PageHeader';
import StatusBadge from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

const AREA_DEFAULT_COORDS = {
  Downtown: [16.5062, 80.6480],
  Central: [16.5150, 80.6320],
  Northside: [16.5320, 80.6420],
  Eastside: [16.5080, 80.6710],
  Westside: [16.5020, 80.6180],
  Midtown: [16.5151, 80.6650]
};

const ZONE_META = {
  red: {
    key: 'red',
    label: 'Red Zone',
    title: 'High Unmet Demand',
    color: '#dc2626',
    fill: '#ef4444',
    soft: '#fee2e2',
    text: '#991b1b'
  },
  amber: {
    key: 'amber',
    label: 'Amber Zone',
    title: 'Moderate Need',
    color: '#d97706',
    fill: '#f59e0b',
    soft: '#fef3c7',
    text: '#92400e'
  },
  green: {
    key: 'green',
    label: 'Green Zone',
    title: 'Well-Served / Addressed',
    color: '#15803d',
    fill: '#22c55e',
    soft: '#dcfce7',
    text: '#166534'
  }
};

const ZONE_ORDER = ['red', 'amber', 'green'];

// Demo zones shown automatically when the backend has no reports for a zone category,
// so every default account always sees Red, Amber, and Green zones on the map.
const DEMO_ZONES = [
  {
    id: 'demo-red',
    isDemoZone: true,
    areaName: 'Northside',
    latitude: '16.5320000',
    longitude: '80.6420000',
    estimatedPeople: 65,
    urgency: 'HIGH',
    status: 'OPEN',
    notes: 'Demo Red Zone: high unmet demand in Northside'
  },
  {
    id: 'demo-amber',
    isDemoZone: true,
    areaName: 'Eastside',
    latitude: '16.5080000',
    longitude: '80.6710000',
    estimatedPeople: 38,
    urgency: 'MEDIUM',
    status: 'OPEN',
    notes: 'Demo Amber Zone: moderate need in Eastside'
  },
  {
    id: 'demo-green',
    isDemoZone: true,
    areaName: 'Westside',
    latitude: '16.5020000',
    longitude: '80.6180000',
    estimatedPeople: 52,
    urgency: 'LOW',
    status: 'ADDRESSED',
    notes: 'Demo Green Zone: need covered by partnered donors in Westside'
  }
];

function mergeDemoZones(apiReports) {
  const reports = Array.isArray(apiReports) ? apiReports : [];
  const presentZones = new Set(reports.map(classifyZone));
  const missingDemoZones = DEMO_ZONES.filter((zone) => !presentZones.has(classifyZone(zone)));
  return [...reports, ...missingDemoZones];
}

function classifyZone(report) {
  if (report.status === 'ADDRESSED') return 'green';
  if (report.urgency === 'CRITICAL' || report.urgency === 'HIGH') return 'red';
  if (report.urgency === 'MEDIUM') return 'amber';
  return 'green';
}

function escapeHtml(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function buildPopupHtml(report, zone) {
  const meta = ZONE_META[zone];
  return `
    <div class="fb-zone-popup-body">
      <div class="fb-zone-popup-kicker" style="color:${meta.text}">
        <span class="fb-zone-popup-dot" style="background:${meta.fill}"></span>
        ${meta.label} · ${meta.title}
      </div>
      <div class="fb-zone-popup-title">${escapeHtml(report.areaName)}</div>
      <div class="fb-zone-popup-meta">~${escapeHtml(report.estimatedPeople)} people · Urgency: ${escapeHtml(report.urgency)}</div>
      <div class="fb-zone-popup-meta">Status: ${escapeHtml(report.status)}</div>
      ${report.notes ? `<div class="fb-zone-popup-notes">${escapeHtml(report.notes)}</div>` : ''}
    </div>
  `;
}

export default function HungerMapPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [reports, setReports] = useState([]);
  const [listings, setListings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [zoneFilter, setZoneFilter] = useState('all');
  const mapContainerRef = useRef(null);
  const mapInstanceRef = useRef(null);
  const markersByReportIdRef = useRef(new Map());
  const pendingFocusIdRef = useRef(null);
  const [form, setForm] = useState({
    areaName: 'Downtown',
    latitude: '16.5062',
    longitude: '80.6480',
    estimatedPeople: '40',
    urgency: 'HIGH',
    notes: ''
  });

  const loadData = async () => {
    try {
      const [repRes, listRes] = await Promise.all([
        api.get('/need-reports'),
        api.get('/listings', { params: { size: 50 } }).catch(() => ({ data: { content: [] } }))
      ]);
      setReports(mergeDemoZones(repRes.data));
      setListings(listRes.data?.content || []);
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const zoneSummary = useMemo(() => {
    const summary = {
      red: { zones: 0, people: 0 },
      amber: { zones: 0, people: 0 },
      green: { zones: 0, people: 0 }
    };
    reports.forEach((report) => {
      const zone = classifyZone(report);
      summary[zone].zones += 1;
      summary[zone].people += Number(report.estimatedPeople || 0);
    });
    return summary;
  }, [reports]);

  useEffect(() => {
    if (!mapContainerRef.current) return;
    if (mapInstanceRef.current) {
      mapInstanceRef.current.remove();
      mapInstanceRef.current = null;
    }
    markersByReportIdRef.current = new Map();

    const withCoords = reports.filter(
      (r) => r.latitude != null && r.longitude != null && !Number.isNaN(Number(r.latitude)) && !Number.isNaN(Number(r.longitude))
    );
    const visibleReports = zoneFilter === 'all'
      ? withCoords
      : withCoords.filter((r) => classifyZone(r) === zoneFilter);

    const center = withCoords.length > 0
      ? [Number(withCoords[0].latitude), Number(withCoords[0].longitude)]
      : [16.5062, 80.6480];

    const map = L.map(mapContainerRef.current, {
      zoomControl: false,
      scrollWheelZoom: true
    }).setView(center, 12);

    L.control.zoom({ position: 'bottomright' }).addTo(map);

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      subdomains: 'abc',
      maxZoom: 19,
      attribution: '&copy; OpenStreetMap contributors'
    }).addTo(map);

    map.on('click', (e) => {
      setForm((prev) => ({
        ...prev,
        latitude: e.latlng.lat.toFixed(4),
        longitude: e.latlng.lng.toFixed(4)
      }));
    });

    const bounds = [];

    // Plot green well-served supply zones for areas that have donations and no open demand
    const openNeedAreas = new Set(
      withCoords.filter((r) => r.status === 'OPEN').map((r) => (r.areaName || '').toLowerCase())
    );
    const reportedAreas = new Set(
      withCoords.map((r) => (r.areaName || '').toLowerCase())
    );
    const supplyByArea = listings.reduce((acc, l) => {
      const area = l.pickupArea || 'Downtown';
      acc[area] = (acc[area] || 0) + Number(l.availableQty || 0);
      return acc;
    }, {});

    if (zoneFilter === 'all' || zoneFilter === 'green') {
      Object.entries(supplyByArea).forEach(([area, qty]) => {
        if (qty <= 0) return;
        const coords = AREA_DEFAULT_COORDS[area];
        if (!coords) return;
        const areaKey = area.toLowerCase();
        if (reportedAreas.has(areaKey) || openNeedAreas.has(areaKey)) return;
        bounds.push(coords);
        const zone = ZONE_META.green;
        const wellServedCircle = L.circle(coords, {
          radius: 950,
          color: zone.color,
          fillColor: zone.fill,
          fillOpacity: 0.22,
          weight: 2
        })
          .bindPopup(
            `<div class="fb-zone-popup-body">
              <div class="fb-zone-popup-kicker" style="color:${zone.text}">
                <span class="fb-zone-popup-dot" style="background:${zone.fill}"></span>
                ${zone.label} · ${zone.title}
              </div>
              <div class="fb-zone-popup-title">${escapeHtml(area)}</div>
              <div class="fb-zone-popup-meta">${escapeHtml(qty)} units currently available for rescue.</div>
            </div>`
          )
          .addTo(map);
        L.marker(coords, {
          icon: L.divIcon({
            className: 'fb-map-marker',
            html: `<span class="fb-map-pulse fb-map-pulse-green"></span>`,
            iconSize: [18, 18],
            iconAnchor: [9, 9]
          })
        })
          .bindTooltip(`${escapeHtml(area)} · Well-Served`, {
            permanent: true,
            direction: 'top',
            offset: [0, -10],
            className: 'fb-zone-tooltip fb-zone-tooltip-green'
          })
          .on('click', () => wellServedCircle.openPopup())
          .addTo(map);
      });
    }

    // Plot red/amber/green zones from reported needs
    visibleReports.forEach((r) => {
      const lat = Number(r.latitude);
      const lng = Number(r.longitude);
      const zoneKey = classifyZone(r);
      const zone = ZONE_META[zoneKey];
      const people = Math.max(10, Number(r.estimatedPeople || 20));
      const baseRadius = Math.min(1500, 380 + people * 9);
      bounds.push([lat, lng]);

      // Outer glow halo
      L.circle([lat, lng], {
        radius: baseRadius * 1.55,
        color: 'transparent',
        fillColor: zone.fill,
        fillOpacity: 0.13,
        interactive: false
      }).addTo(map);

      // Mid ring
      L.circle([lat, lng], {
        radius: baseRadius * 1.12,
        color: 'transparent',
        fillColor: zone.fill,
        fillOpacity: 0.18,
        interactive: false
      }).addTo(map);

      // Main hotspot zone with popup
      const mainCircle = L.circle([lat, lng], {
        radius: baseRadius * 0.78,
        color: zone.color,
        fillColor: zone.fill,
        fillOpacity: zoneKey === 'red' ? 0.42 : 0.32,
        weight: 2.5
      })
        .bindPopup(buildPopupHtml(r, zoneKey), { className: 'fb-zone-popup' })
        .addTo(map);

      const marker = L.marker([lat, lng], {
        icon: L.divIcon({
          className: 'fb-map-marker',
          html: `<span class="fb-map-pulse fb-map-pulse-${zoneKey}"></span>`,
          iconSize: [18, 18],
          iconAnchor: [9, 9]
        })
      })
        .bindTooltip(`${escapeHtml(r.areaName)} · ${zone.label}`, {
          permanent: true,
          direction: 'top',
          offset: [0, -10],
          className: `fb-zone-tooltip fb-zone-tooltip-${zoneKey}`
        })
        .on('click', () => mainCircle.openPopup())
        .addTo(map);

      if (r.id != null) {
        markersByReportIdRef.current.set(r.id, { lat, lng, circle: mainCircle });
      }
    });

    if (bounds.length > 1) {
      map.fitBounds(bounds, { padding: [54, 54], maxZoom: 14 });
    } else if (bounds.length === 1) {
      map.setView(bounds[0], 14);
    }

    mapInstanceRef.current = map;

    if (pendingFocusIdRef.current != null) {
      const pending = markersByReportIdRef.current.get(pendingFocusIdRef.current);
      pendingFocusIdRef.current = null;
      if (pending) {
        map.setView([pending.lat, pending.lng], 14);
        pending.circle.openPopup();
      }
    }

    const sizeTimer = window.setTimeout(() => {
      if (mapInstanceRef.current) mapInstanceRef.current.invalidateSize();
    }, 120);

    return () => {
      window.clearTimeout(sizeTimer);
      if (mapInstanceRef.current) {
        mapInstanceRef.current.remove();
        mapInstanceRef.current = null;
      }
    };
  }, [reports, listings, zoneFilter]);

  const focusReportOnMap = (report) => {
    const entry = markersByReportIdRef.current.get(report.id);
    if (!entry || !mapInstanceRef.current) {
      if (zoneFilter !== 'all') {
        pendingFocusIdRef.current = report.id;
        setZoneFilter('all');
      }
      return;
    }
    mapInstanceRef.current.flyTo([entry.lat, entry.lng], 14, { duration: 0.6 });
    entry.circle.openPopup();
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    try {
      await api.post('/need-reports', {
        ...form,
        latitude: Number(form.latitude),
        longitude: Number(form.longitude),
        estimatedPeople: Number(form.estimatedPeople)
      });
      showToast('Reported community food need.');
      setForm({ ...form, notes: '' });
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleMarkAddressed = async (id) => {
    try {
      await api.patch(`/need-reports/${id}/address`);
      showToast('Need report marked addressed (zone updated to well-served).');
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  return (
    <div className="fb-page">
      <div className="fb-container">
        <PageHeader
          eyebrow="Community Need Zones"
          icon="mapPin"
          title="Hunger Map &amp; Unmet Demand"
          lead="Live view of high-need red zones, moderate amber zones, and well-served green zones across the city."
          actions={
            user?.role === 'DONOR' && (
              <Link className="fb-btn fb-btn-primary fb-btn-sm" to="/donor">
                <Icon name="heart" size={15} />
                Donate to Underserved Zone
              </Link>
            )
          }
        />

        <div className="zone-cards">
          {ZONE_ORDER.map((zoneKey) => {
            const zone = ZONE_META[zoneKey];
            const stats = zoneSummary[zoneKey];
            const active = zoneFilter === zoneKey;
            return (
              <button
                key={zoneKey}
                type="button"
                onClick={() => setZoneFilter(active ? 'all' : zoneKey)}
                className={`zone-card zone-card-${zoneKey}${active ? ' active' : ''}`}
                aria-pressed={active}
              >
                <span className="zone-card-icon" style={{ background: zone.soft, color: zone.text }}>
                  <Icon name={zoneKey === 'red' ? 'alert' : zoneKey === 'amber' ? 'activity' : 'check'} size={18} />
                </span>
                <div className="zone-card-copy">
                  <div className="zone-card-label" style={{ color: zone.text }}>{zone.label}</div>
                  <div className="zone-card-title">{zone.title}</div>
                  <div className="zone-card-stats">
                    {stats.zones} {stats.zones === 1 ? 'zone' : 'zones'} · ~{stats.people} people
                  </div>
                </div>
                <span className="zone-card-dot" style={{ background: zone.fill }} />
              </button>
            );
          })}
        </div>

        <section className="fb-card map-card">
          <div className="fb-card-body">
            <div className="map-head">
              <div className="zone-legend" role="list" aria-label="Map zone legend">
                {ZONE_ORDER.map((zoneKey) => {
                  const zone = ZONE_META[zoneKey];
                  return (
                    <span className="zone-legend-item" role="listitem" key={zoneKey}>
                      <span className="zone-legend-dot" style={{ background: zone.fill }} />
                      <span><strong>{zone.label}:</strong> {zone.title} ({zoneSummary[zoneKey].zones})</span>
                    </span>
                  );
                })}
              </div>
              <div className="map-actions">
                {zoneFilter !== 'all' && (
                  <button
                    type="button"
                    className="fb-btn fb-btn-outline fb-btn-sm"
                    onClick={() => setZoneFilter('all')}
                  >
                    Show all zones
                  </button>
                )}
                <span className="map-hint">
                  <Icon name="mapPin" size={14} /> Click on the map to set coordinates
                </span>
              </div>
            </div>

            <div className="map-shell">
              <div ref={mapContainerRef} className="fb-hunger-map" />
              <div className="map-legend-overlay" aria-hidden="true">
                <div className="map-legend-title">Zone Legend</div>
                {ZONE_ORDER.map((zoneKey) => {
                  const zone = ZONE_META[zoneKey];
                  return (
                    <div className="map-legend-row" key={zoneKey}>
                      <span className="map-legend-swatch" style={{ background: zone.fill }} />
                      <span>
                        <strong>{zone.label}</strong>
                        <small>{zone.title}</small>
                      </span>
                    </div>
                  );
                })}
              </div>
              <div className="map-pin-hint">
                <span className="map-pin-dot" />
                Pinned report: {form.latitude}, {form.longitude}
              </div>
            </div>
          </div>
        </section>

        <div className="fb-grid-2" style={{ alignItems: 'start' }}>
          <section className="panel">
            <div className="panel-head">
              <div>
                <div className="fb-eyebrow">Need report</div>
                <h2 className="panel-title">Report Daily Food Requirement</h2>
              </div>
              <span className="stat-icon tone-accent"><Icon name="inbox" size={18} /></span>
            </div>
            <form onSubmit={handleSubmit} className="form-stack">
              <div className="fb-grid-2" style={{ gap: '0.65rem' }}>
                <div className="fb-field">
                  <label className="fb-label">Area Name</label>
                  <input
                    className="fb-input"
                    required
                    placeholder="Area Name"
                    value={form.areaName}
                    onChange={(e) => setForm({ ...form, areaName: e.target.value })}
                  />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Estimated People</label>
                  <input
                    type="number"
                    min="1"
                    className="fb-input"
                    required
                    placeholder="Estimated People"
                    value={form.estimatedPeople}
                    onChange={(e) => setForm({ ...form, estimatedPeople: e.target.value })}
                  />
                </div>
              </div>
              <div className="fb-grid-2" style={{ gap: '0.65rem' }}>
                <div className="fb-field">
                  <label className="fb-label">Latitude</label>
                  <input
                    type="number"
                    step="0.0001"
                    className="fb-input"
                    required
                    placeholder="Latitude"
                    value={form.latitude}
                    onChange={(e) => setForm({ ...form, latitude: e.target.value })}
                  />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Longitude</label>
                  <input
                    type="number"
                    step="0.0001"
                    className="fb-input"
                    required
                    placeholder="Longitude"
                    value={form.longitude}
                    onChange={(e) => setForm({ ...form, longitude: e.target.value })}
                  />
                </div>
              </div>
              <div className="fb-field">
                <label className="fb-label">Urgency</label>
                <select
                  className="fb-select"
                  value={form.urgency}
                  onChange={(e) => setForm({ ...form, urgency: e.target.value })}
                >
                  <option value="LOW">LOW (Green Zone)</option>
                  <option value="MEDIUM">MEDIUM (Amber Zone)</option>
                  <option value="HIGH">HIGH (Red Zone)</option>
                  <option value="CRITICAL">CRITICAL (Red Zone)</option>
                </select>
              </div>
              <div className="fb-field">
                <label className="fb-label">Context Notes</label>
                <textarea
                  className="fb-textarea"
                  rows="2"
                  placeholder="Context or timing notes..."
                  value={form.notes}
                  onChange={(e) => setForm({ ...form, notes: e.target.value })}
                />
              </div>
              <button className="fb-btn fb-btn-primary" type="submit">
                <Icon name="send" size={15} /> Submit Need Report
              </button>
            </form>
          </section>

          <div style={{ display: 'flex', flexDirection: 'column', gap: '0.85rem' }}>
            {loading ? (
              <div className="fb-skeleton" style={{ height: 180 }} />
            ) : reports.map((r) => {
              const zoneKey = classifyZone(r);
              const zone = ZONE_META[zoneKey];
              return (
                <article key={r.id} className={`report-card zone-border-${zoneKey}`}>
                  <div className="report-body">
                    <div className="report-main">
                      <div className="report-badges">
                        <span className="fb-pill" style={{ background: zone.soft, color: zone.text, borderColor: 'transparent' }}>
                          {zone.label} · {zone.title}
                        </span>
                        {r.isDemoZone && <span className="fb-pill fb-pill-neutral">Demo</span>}
                        <StatusBadge status={r.urgency} />
                        <StatusBadge status={r.status} />
                      </div>
                      <div className="report-title">
                        {r.areaName} — ~{r.estimatedPeople} people · Urgency: {r.urgency}
                      </div>
                      <div className="report-meta">
                        Coords: {r.latitude}, {r.longitude} {r.notes ? `· ${r.notes}` : ''}
                      </div>
                    </div>
                    <div className="report-actions">
                      <button className="fb-btn fb-btn-outline fb-btn-sm" onClick={() => focusReportOnMap(r)}>
                        <Icon name="mapPin" size={14} /> Show on map
                      </button>
                      {!r.isDemoZone && r.status === 'OPEN' && (
                        <button className="fb-btn fb-btn-outline fb-btn-sm" onClick={() => handleMarkAddressed(r.id)}>
                          <Icon name="check" size={14} /> Mark Addressed
                        </button>
                      )}
                    </div>
                  </div>
                </article>
              );
            })}
            {!loading && reports.length === 0 && (
              <div className="empty-state">
                <span className="empty-icon"><Icon name="mapPin" size={24} /></span>
                <div className="empty-title">No need reports yet</div>
                <p className="empty-text">Submit the first report to help donors see where demand is highest.</p>
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
