import React, { useEffect, useState } from 'react';
import api, { extractErrorMessage } from '../api/client';
import Icon from '../components/Icon';
import PageHeader from '../components/PageHeader';
import { useToast } from '../context/ToastContext';

const FACILITY_TYPES = ['COMPOSTING', 'BIOGAS', 'ORGANIC_COLLECTION'];
const WASTE_CATEGORIES = [
  'PRODUCE',
  'BAKERY_WASTE',
  'COOKED_ORGANIC',
  'DAIRY_ORGANIC',
  'PACKAGED_EXPIRED'
];

const FACILITY_ICONS = {
  COMPOSTING: 'recycle',
  BIOGAS: 'flame',
  ORGANIC_COLLECTION: 'leaf'
};

export default function WasteDiversionPage() {
  const { showToast } = useToast();
  const [facilities, setFacilities] = useState([]);
  const [diversions, setDiversions] = useState([]);
  const [filters, setFilters] = useState({ area: '', facilityType: '', wasteCategory: '' });
  const [form, setForm] = useState({
    facilityId: '',
    wasteCategory: 'COOKED_ORGANIC',
    quantity: '',
    unit: 'KG',
    diversionReason: ''
  });
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);

  const loadData = async (activeFilters = filters) => {
    try {
      const params = new URLSearchParams();
      if (activeFilters.area) params.set('area', activeFilters.area);
      if (activeFilters.facilityType) params.set('facilityType', activeFilters.facilityType);
      if (activeFilters.wasteCategory) params.set('wasteCategory', activeFilters.wasteCategory);

      const [facRes, divRes] = await Promise.all([
        api.get(`/waste-facilities?${params.toString()}`),
        api.get('/waste-diversions/me')
      ]);
      const facList = facRes.data || [];
      setFacilities(facList);
      setDiversions(divRes.data || []);
      if (facList.length > 0 && !form.facilityId) {
        setForm((prev) => ({ ...prev, facilityId: String(facList[0].id) }));
      }
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleFilterSubmit = (e) => {
    e.preventDefault();
    loadData(filters);
  };

  const handleRecordDiversion = async (e) => {
    e.preventDefault();
    if (!form.facilityId) {
      showToast('Please select a recovery facility.', 'error');
      return;
    }
    setSubmitting(true);
    try {
      await api.post('/waste-diversions', {
        facilityId: Number(form.facilityId),
        wasteCategory: form.wasteCategory,
        quantity: Number(form.quantity),
        unit: form.unit,
        diversionReason: form.diversionReason
      });
      showToast('Waste diversion recorded separately from human food redistribution.');
      setForm((prev) => ({ ...prev, quantity: '', diversionReason: '' }));
      loadData(filters);
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fb-page">
      <div className="fb-container">
        <PageHeader
          eyebrow="Circular Recovery"
          icon="recycle"
          title="Waste Diversion Network"
          lead="Route food that cannot safely be redistributed for human consumption to composting, biogas, or organic collection facilities."
        />

        <div className="notice warning section-gap-sm">
          <Icon name="info" size={17} />
          <span>
            <strong>Important:</strong> Diverted food is tracked separately and is never included in verified human food redistribution totals.
          </span>
        </div>

        <div className="fb-grid-2 section-gap" style={{ alignItems: 'start' }}>
          <section className="panel" style={{ marginBottom: 0 }}>
            <div className="panel-head">
              <div>
                <div className="fb-eyebrow">Circular log</div>
                <h2 className="panel-title">Record Waste Diversion</h2>
              </div>
              <span className="stat-icon tone-brand"><Icon name="recycle" size={18} /></span>
            </div>
            <form onSubmit={handleRecordDiversion} className="form-stack">
              <div className="fb-field">
                <label className="fb-label">Recovery Facility</label>
                <select
                  className="fb-select"
                  value={form.facilityId}
                  onChange={(e) => setForm({ ...form, facilityId: e.target.value })}
                  required
                >
                  <option value="">Select a facility...</option>
                  {facilities.map((f) => (
                    <option key={f.id} value={f.id}>
                      {f.name} ({f.facilityType} · {f.area})
                    </option>
                  ))}
                </select>
              </div>

              <div className="fb-grid-2" style={{ gap: '0.75rem' }}>
                <div className="fb-field">
                  <label className="fb-label">Waste Category</label>
                  <select
                    className="fb-select"
                    value={form.wasteCategory}
                    onChange={(e) => setForm({ ...form, wasteCategory: e.target.value })}
                  >
                    {WASTE_CATEGORIES.map((c) => (
                      <option key={c} value={c}>{c.replaceAll('_', ' ')}</option>
                    ))}
                  </select>
                </div>
                <div className="fb-field">
                  <label className="fb-label">Unit</label>
                  <select
                    className="fb-select"
                    value={form.unit}
                    onChange={(e) => setForm({ ...form, unit: e.target.value })}
                  >
                    <option value="KG">KG</option>
                    <option value="LITRE">LITRE</option>
                    <option value="PORTION">PORTION</option>
                  </select>
                </div>
              </div>

              <div className="fb-field">
                <label className="fb-label">Quantity</label>
                <input
                  type="number"
                  step="0.001"
                  min="0.001"
                  className="fb-input"
                  required
                  value={form.quantity}
                  onChange={(e) => setForm({ ...form, quantity: e.target.value })}
                  placeholder="e.g. 12.5"
                />
              </div>

              <div className="fb-field">
                <label className="fb-label">Diversion Reason</label>
                <input
                  type="text"
                  className="fb-input"
                  required
                  value={form.diversionReason}
                  onChange={(e) => setForm({ ...form, diversionReason: e.target.value })}
                  placeholder="e.g. Passed safe temperature window for human consumption"
                />
              </div>

              <button type="submit" className="fb-btn fb-btn-primary" disabled={submitting}>
                <Icon name="recycle" size={16} />
                {submitting ? 'Recording...' : 'Record Waste Diversion'}
              </button>
            </form>
          </section>

          <section className="panel" style={{ marginBottom: 0 }}>
            <div className="panel-head">
              <div>
                <div className="fb-eyebrow">Directory</div>
                <h2 className="panel-title">Suitable Recovery Facilities ({facilities.length})</h2>
              </div>
              <span className="stat-icon tone-success"><Icon name="leaf" size={18} /></span>
            </div>
            <form onSubmit={handleFilterSubmit} className="waste-filter-row">
              <input
                className="fb-input"
                placeholder="Area..."
                value={filters.area}
                onChange={(e) => setFilters({ ...filters, area: e.target.value })}
              />
              <select
                className="fb-select"
                value={filters.facilityType}
                onChange={(e) => setFilters({ ...filters, facilityType: e.target.value })}
              >
                <option value="">All Types</option>
                {FACILITY_TYPES.map((t) => (
                  <option key={t} value={t}>{t.replaceAll('_', ' ')}</option>
                ))}
              </select>
              <select
                className="fb-select"
                value={filters.wasteCategory}
                onChange={(e) => setFilters({ ...filters, wasteCategory: e.target.value })}
              >
                <option value="">All Categories</option>
                {WASTE_CATEGORIES.map((c) => (
                  <option key={c} value={c}>{c.replaceAll('_', ' ')}</option>
                ))}
              </select>
              <button type="submit" className="fb-btn fb-btn-outline fb-btn-sm">
                <Icon name="filter" size={14} /> Filter
              </button>
            </form>

            {loading ? (
              <div className="fb-skeleton" style={{ height: 180 }} />
            ) : facilities.length > 0 ? (
              <div className="facility-list">
                {facilities.map((f) => (
                  <div key={f.id} className="facility-card">
                    <div className="facility-head">
                      <span className="facility-icon"><Icon name={FACILITY_ICONS[f.facilityType] || 'recycle'} size={17} /></span>
                      <strong className="facility-name">{f.name}</strong>
                      <span className="fb-pill fb-pill-brand">{f.facilityType.replaceAll('_', ' ')}</span>
                    </div>
                    <div className="facility-meta">
                      <Icon name="mapPin" size={13} /> {f.address} ({f.area}) · Max {f.maxDailyCapacityKg} kg/day
                    </div>
                    <div className="facility-accepts">
                      <strong>Accepts:</strong> {f.acceptedWasteCategories.join(', ').replaceAll('_', ' ')}
                    </div>
                    {f.simulated && (
                      <div className="facility-sim">
                        <Icon name="info" size={12} /> Simulated Demo Facility Record
                      </div>
                    )}
                  </div>
                ))}
              </div>
            ) : (
              <div className="empty-mini">No facilities match your filters.</div>
            )}
          </section>
        </div>

        <section className="fb-card">
          <div className="fb-card-body">
            <div className="panel-head" style={{ marginBottom: '0.95rem' }}>
              <h2 className="panel-title">My Waste Diversion History ({diversions.length})</h2>
              <span className="fb-pill fb-pill-neutral">Tracked separately</span>
            </div>
            {diversions.length > 0 ? (
              <div className="stack-sm">
                {diversions.map((d) => (
                  <div key={d.id} className="list-row">
                    <div className="list-row-main">
                      <strong>{d.facilityName}</strong> <span className="muted">({d.facilityType})</span> · {d.quantity} {d.unit} ({d.wasteCategory.replaceAll('_', ' ')})
                      <div className="list-row-sub">Reason: {d.diversionReason}</div>
                    </div>
                    <div className="list-row-side muted" style={{ fontSize: '0.8rem' }}>
                      <Icon name="clock" size={13} />
                      {d.divertedAt ? new Date(d.divertedAt).toLocaleString() : ''}
                    </div>
                  </div>
                ))}
              </div>
            ) : (
              <div className="empty-mini">No waste diversions recorded yet.</div>
            )}
          </div>
        </section>
      </div>
    </div>
  );
}
