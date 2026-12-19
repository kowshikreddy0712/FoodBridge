import React, { useEffect, useRef, useState } from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import api, { extractErrorMessage } from '../api/client';
import Icon from '../components/Icon';
import PageHeader from '../components/PageHeader';
import StatusBadge from '../components/StatusBadge';
import { useToast } from '../context/ToastContext';

export default function VolunteerRoutePage() {
  const { showToast } = useToast();
  const [routes, setRoutes] = useState([]);
  const [activePlan, setActivePlan] = useState(null);
  const [loading, setLoading] = useState(true);
  const [optimizing, setOptimizing] = useState(false);
  const mapContainerRef = useRef(null);
  const mapInstanceRef = useRef(null);

  const loadRoutes = async () => {
    try {
      const res = await api.get('/volunteers/me/routes');
      setRoutes(res.data || []);
      if (res.data?.length > 0) {
        setActivePlan(res.data[0]);
      }
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadRoutes();
  }, []);

  useEffect(() => {
    if (!mapContainerRef.current) return;
    if (mapInstanceRef.current) {
      mapInstanceRef.current.remove();
      mapInstanceRef.current = null;
    }

    const stopsWithCoords = (activePlan?.stops || []).filter((s) => s.latitude && s.longitude);
    const center = stopsWithCoords.length > 0
      ? [Number(stopsWithCoords[0].latitude), Number(stopsWithCoords[0].longitude)]
      : [16.5062, 80.6480];

    const map = L.map(mapContainerRef.current).setView(center, 13);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap contributors'
    }).addTo(map);

    if (stopsWithCoords.length > 0) {
      const latlngs = stopsWithCoords.map((s) => [Number(s.latitude), Number(s.longitude)]);
      stopsWithCoords.forEach((s) => {
        L.circleMarker([Number(s.latitude), Number(s.longitude)], {
          radius: 9,
          color: s.stopType === 'PICKUP' ? '#d24b22' : '#2f5d62',
          fillColor: s.stopType === 'PICKUP' ? '#d24b22' : '#2f5d62',
          fillOpacity: 0.9
        })
          .bindPopup(`<strong>#${s.stopOrder} ${s.stopType}</strong><br/>${s.label}`)
          .addTo(map);
      });
      if (latlngs.length > 1) {
        L.polyline(latlngs, { color: '#2f5d62', weight: 4, dashArray: activePlan?.estimatedOnly ? '6 6' : null }).addTo(map);
        map.fitBounds(latlngs, { padding: [30, 30] });
      }
    }

    mapInstanceRef.current = map;
    return () => {
      if (mapInstanceRef.current) {
        mapInstanceRef.current.remove();
        mapInstanceRef.current = null;
      }
    };
  }, [activePlan]);

  const handleOptimize = async () => {
    setOptimizing(true);
    try {
      const res = await api.post('/volunteers/me/routes/optimize');
      setActivePlan(res.data);
      showToast('Optimized route generated from your assigned pickups.');
      loadRoutes();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    } finally {
      setOptimizing(false);
    }
  };

  return (
    <div className="fb-page">
      <div className="fb-container">
        <PageHeader
          eyebrow="Volunteer Logistics"
          icon="route"
          title="Smart Route Optimization"
          lead="Sequence your assigned pickups and deliveries into the shortest feasible rescue route."
          actions={
            <button className="fb-btn fb-btn-primary" disabled={optimizing} onClick={handleOptimize}>
              <Icon name={optimizing ? 'refresh' : 'sparkles'} size={16} />
              {optimizing ? 'Optimizing...' : 'Optimize My Route'}
            </button>
          }
        />

        {activePlan && (
          <div className="stat-grid">
            <div className="stat-card">
              <span className="stat-icon tone-brand"><Icon name="route" size={18} /></span>
              <div className="stat-copy">
                <div className="stat-label">Optimized Distance</div>
                <div className="stat-value">{activePlan.totalDistanceKm} km</div>
              </div>
            </div>
            <div className="stat-card">
              <span className="stat-icon tone-success"><Icon name="target" size={18} /></span>
              <div className="stat-copy">
                <div className="stat-label">Distance Saved</div>
                <div className="stat-value" style={{ color: 'var(--fb-success)' }}>{activePlan.distanceSavedKm} km</div>
              </div>
            </div>
            <div className="stat-card">
              <span className="stat-icon tone-info"><Icon name="clock" size={18} /></span>
              <div className="stat-copy">
                <div className="stat-label">Estimated Duration</div>
                <div className="stat-value">{activePlan.estimatedDurationMin} min</div>
              </div>
            </div>
            <div className="stat-card">
              <span className="stat-icon tone-accent"><Icon name="compass" size={18} /></span>
              <div className="stat-copy">
                <div className="stat-label">Routing Provider</div>
                <div className="stat-value" style={{ color: 'var(--fb-accent)', fontSize: '1.05rem' }}>{activePlan.routingProvider}</div>
              </div>
            </div>
          </div>
        )}

        <div className="fb-grid-2" style={{ alignItems: 'start' }}>
          <section className="fb-card route-map-card">
            <div ref={mapContainerRef} className="route-map" />
          </section>

          <section className="fb-card">
            <div className="fb-card-body">
              <div className="panel-head" style={{ marginBottom: '0.85rem' }}>
                <h2 className="panel-title">Recommended Stop Sequence ({activePlan?.stops?.length || 0})</h2>
                <span className="fb-pill fb-pill-neutral"><Icon name="mapPin" size={13} /> Route plan</span>
              </div>
              {activePlan?.routingDisclaimer && (
                <div className="panel-note" style={{ marginBottom: '1rem' }}>
                  <Icon name="info" size={14} /> {activePlan.routingDisclaimer}
                </div>
              )}

              {loading ? (
                <div className="fb-skeleton" style={{ height: 180 }} />
              ) : activePlan?.stops?.length > 0 ? (
                <div className="stack-sm">
                  {activePlan.stops.map((s) => (
                    <div key={s.id} className="route-stop">
                      <span className={`route-stop-num stop-${(s.stopType || '').toLowerCase()}`}>{s.stopOrder}</span>
                      <div className="route-stop-copy">
                        <div className="route-stop-badges">
                          <StatusBadge status={s.stopType} />
                          {!s.feasible && <StatusBadge status="INFEASIBLE" />}
                        </div>
                        <div className="route-stop-label">{s.label}</div>
                        <div className="route-stop-meta">
                          <Icon name="clock" size={13} />
                          ETA: {s.estimatedArrival ? new Date(s.estimatedArrival).toLocaleTimeString() : '—'}
                          {s.infeasibleReason ? ` · ${s.infeasibleReason}` : ''}
                        </div>
                      </div>
                      {s.latitude && s.longitude && (
                        <a
                          className="fb-btn fb-btn-outline fb-btn-sm"
                          target="_blank"
                          rel="noreferrer"
                          href={`https://www.openstreetmap.org/directions?to=${s.latitude}%2C${s.longitude}`}
                        >
                          <Icon name="external" size={14} /> Navigate
                        </a>
                      )}
                    </div>
                  ))}
                </div>
              ) : (
                <div className="empty-state" style={{ padding: '2rem 1rem' }}>
                  <span className="empty-icon"><Icon name="route" size={24} /></span>
                  <div className="empty-title">No route generated yet</div>
                  <p className="empty-text">Click &ldquo;Optimize My Route&rdquo; to generate a stop sequence for your assigned pickups.</p>
                </div>
              )}
            </div>
          </section>
        </div>
      </div>
    </div>
  );
}
