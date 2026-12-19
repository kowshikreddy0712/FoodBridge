import React, { useEffect, useState } from 'react';
import api, { extractErrorMessage } from '../api/client';
import Icon from '../components/Icon';
import PageHeader from '../components/PageHeader';
import { useToast } from '../context/ToastContext';

const DEMAND_DISPLAY = {
  HIGH_SURPLUS_LIKELIHOOD: { label: 'High surplus likelihood', className: 'fb-pill-success' },
  MODERATE_SHORTFALL: { label: 'Moderate surplus signal', className: 'fb-pill-warning' },
  NORMAL_DEMAND: { label: 'Normal demand', className: 'fb-pill-info' },
  INSUFFICIENT_DATA: { label: 'Emerging opportunity', className: 'fb-pill-brand' }
};

function getDemandDisplay(indicator) {
  return DEMAND_DISPLAY[indicator] || { label: 'Opportunity snapshot', className: 'fb-pill-brand' };
}

function getContactInfo(value) {
  const clean = typeof value === 'string' ? value.trim() : '';
  if (!clean) return null;

  if (/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(clean)) {
    return {
      kind: 'email',
      label: 'Email',
      value: clean,
      href: `mailto:${clean}`,
      action: 'Email restaurant',
      icon: 'mail'
    };
  }

  const digits = clean.replace(/[^\d+]/g, '');
  if (digits) {
    return {
      kind: 'phone',
      label: 'Phone',
      value: clean,
      href: `tel:${digits}`,
      action: 'Call restaurant',
      icon: 'phone'
    };
  }

  return { kind: 'contact', label: 'Contact', value: clean, href: null, action: null, icon: 'message' };
}

export default function SmartDiscoveryPage() {
  const { showToast } = useToast();
  const [data, setData] = useState(null);
  const [filters, setFilters] = useState({ q: '', area: '', maxDistanceKm: '', sort: 'score' });
  const [loading, setLoading] = useState(true);

  const loadRestaurants = async () => {
    setLoading(true);
    try {
      const params = { sort: filters.sort };
      if (filters.q) params.q = filters.q;
      if (filters.area) params.area = filters.area;
      if (filters.maxDistanceKm) params.maxDistanceKm = filters.maxDistanceKm;
      const [discoveryRes, donorsRes] = await Promise.all([
        api.get('/discovery/restaurants', { params }),
        api.get('/organizations/donors').catch(() => ({ data: [] }))
      ]);

      const donors = Array.isArray(donorsRes.data) ? donorsRes.data : [];
      const donorsById = new Map(donors.map((org) => [org.id, org]));
      const restaurants = (discoveryRes.data?.restaurants || []).map((restaurant) => {
        const directoryOrg = donorsById.get(restaurant.id);
        const contactValue = restaurant.contactDisclosed && restaurant.contact
          ? restaurant.contact
          : directoryOrg?.contact || null;

        return {
          ...restaurant,
          displayLocation: restaurant.approximateLocation || directoryOrg?.serviceArea || 'Local area',
          displayContact: contactValue,
          contactSource: restaurant.contactDisclosed && restaurant.contact
            ? 'Shared by restaurant'
            : directoryOrg?.contact
              ? 'Donor directory'
              : null
        };
      });

      setData({ ...discoveryRes.data, restaurants });
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadRestaurants();
  }, []);

  return (
    <div className="fb-page">
      <div className="fb-container">
        <PageHeader
          eyebrow="Recipient-Only Insights"
          icon="compass"
          title="Smart Restaurant Discovery"
          lead="Identify surplus opportunities by demand shortfall, proximity, and closing time."
          actions={
            data?.weights && (
              <div className="weights-pill">
                <span><strong>{(data.weights.demandWeight * 100).toFixed(0)}%</strong> Demand</span>
                <span><strong>{(data.weights.proximityWeight * 100).toFixed(0)}%</strong> Proximity</span>
                <span><strong>{(data.weights.closingTimeWeight * 100).toFixed(0)}%</strong> Closing</span>
              </div>
            )
          }
        />

        <div className="notice warning section-gap-sm">
          <Icon name="info" size={17} />
          <span>{data?.disclaimer || 'Lower restaurant demand indicates a potential opportunity. Food availability is not confirmed.'}</span>
        </div>

        <section className="panel filter-panel">
          <div className="filter-grid">
            <div className="input-with-icon">
              <Icon name="search" size={16} />
              <input
                className="fb-input"
                placeholder="Search restaurant..."
                value={filters.q}
                onChange={(e) => setFilters({ ...filters, q: e.target.value })}
              />
            </div>
            <div className="input-with-icon">
              <Icon name="mapPin" size={16} />
              <input
                className="fb-input"
                placeholder="Area (e.g. Downtown)"
                value={filters.area}
                onChange={(e) => setFilters({ ...filters, area: e.target.value })}
              />
            </div>
            <input
              type="number"
              className="fb-input"
              placeholder="Max distance (km)"
              value={filters.maxDistanceKm}
              onChange={(e) => setFilters({ ...filters, maxDistanceKm: e.target.value })}
            />
            <div className="filter-actions">
              <select className="fb-select" value={filters.sort} onChange={(e) => setFilters({ ...filters, sort: e.target.value })}>
                <option value="score">Rank Score</option>
                <option value="shortfall">Demand Shortfall</option>
                <option value="distance">Proximity</option>
              </select>
              <button className="fb-btn fb-btn-primary fb-btn-sm" onClick={loadRestaurants}>Apply</button>
            </div>
          </div>
        </section>

        {loading ? (
          <div className="fb-grid-3">
            {[1, 2, 3].map((n) => <div key={n} className="fb-skeleton" style={{ height: 230 }} />)}
          </div>
        ) : data?.restaurants?.length > 0 ? (
          <div className="fb-grid-3">
            {data.restaurants.map((r) => {
              const demand = getDemandDisplay(r.demandIndicator);
              const contact = getContactInfo(r.displayContact);
              const isEarlyEstimate = r.demandIndicator === 'INSUFFICIENT_DATA' || !r.demandIndicator;

              return (
                <article key={r.id} className="fb-card fb-card-hover discovery-card">
                  <div className="fb-card-body discovery-body">
                    <div className="food-badges">
                      <span
                        className={`fb-pill ${demand.className}`}
                        title={isEarlyEstimate
                          ? 'Ranked from closing time, proximity, and available activity because order history is still building.'
                          : undefined}
                      >
                        <span className="fb-pill-dot" aria-hidden="true" />
                        {demand.label}
                      </span>
                      <span className="score-pill" title="Recommendation score out of 100">
                        <Icon name="sparkles" size={13} /> {r.recommendationScore} score
                      </span>
                    </div>
                    <h3 className="discovery-title">{r.name}</h3>
                    <div className="food-sub">
                      <Icon name="mapPin" size={14} />
                      {r.displayLocation || 'Local area'}
                      {r.distanceKm != null ? ` · ${r.distanceKm} km away` : ''}
                    </div>
                    <div className="discovery-metrics">
                      <div>
                        <span>{isEarlyEstimate ? 'Demand Baseline' : 'Demand Shortfall'}</span>
                        <strong>{isEarlyEstimate ? `${r.demandShortfallPct}% early estimate` : `${r.demandShortfallPct}%`}</strong>
                      </div>
                      <div><span>Closing Time</span><strong>{r.closingTime} UTC</strong></div>
                      <div><span>Last Updated</span><strong>{new Date(r.lastUpdatedAt).toLocaleString()}</strong></div>
                      {r.simulatedData && <div className="discovery-sim">Simulated demonstration dataset</div>}
                    </div>
                    <div className="discovery-contact">
                      <div className="discovery-contact-head">
                        <span className="discovery-contact-label">Contact details</span>
                        {r.contactSource && <span className="discovery-contact-source">{r.contactSource}</span>}
                      </div>
                      {contact ? (
                        contact.href ? (
                          <a className="discovery-contact-link" href={contact.href}>
                            <span className="discovery-contact-icon" aria-hidden="true">
                              <Icon name={contact.icon} size={15} />
                            </span>
                            <span className="discovery-contact-value">
                              <span>{contact.label}</span>
                              <strong>{contact.value}</strong>
                            </span>
                          </a>
                        ) : (
                          <div className="discovery-contact-link static">
                            <span className="discovery-contact-icon" aria-hidden="true">
                              <Icon name={contact.icon} size={15} />
                            </span>
                            <span className="discovery-contact-value">
                              <span>{contact.label}</span>
                              <strong>{contact.value}</strong>
                            </span>
                          </div>
                        )
                      ) : (
                        <span className="discovery-contact-empty">No contact details listed yet.</span>
                      )}
                    </div>
                    <div className="discovery-foot">
                      {contact?.href ? (
                        <a className="fb-btn fb-btn-primary fb-btn-sm" href={contact.href}>
                          <Icon name={contact.icon} size={14} />
                          {contact.action}
                        </a>
                      ) : (
                        <span className="muted" style={{ fontSize: '0.78rem' }}>Contact unavailable</span>
                      )}
                      {r.latitude && r.longitude && (
                        <a
                          className="fb-btn fb-btn-outline fb-btn-sm"
                          target="_blank"
                          rel="noreferrer"
                          href={`https://www.openstreetmap.org/?mlat=${r.latitude}&mlon=${r.longitude}#map=15/${r.latitude}/${r.longitude}`}
                        >
                          <Icon name="external" size={14} />
                          Directions
                        </a>
                      )}
                    </div>
                  </div>
                </article>
              );
            })}
          </div>
        ) : (
          <div className="empty-state">
            <span className="empty-icon"><Icon name="search" size={24} /></span>
            <div className="empty-title">No matching participating restaurants</div>
            <p className="empty-text">Try widening the area or distance filters to discover more opportunities.</p>
          </div>
        )}
      </div>
    </div>
  );
}
