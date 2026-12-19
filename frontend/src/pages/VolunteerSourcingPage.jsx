import React, { useEffect, useState } from 'react';
import api, { extractErrorMessage } from '../api/client';
import Icon from '../components/Icon';
import PageHeader from '../components/PageHeader';
import StatusBadge from '../components/StatusBadge';
import { useToast } from '../context/ToastContext';

const toLocalInput = (date) => {
  const pad = (n) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
};

export default function VolunteerSourcingPage() {
  const { showToast } = useToast();
  const [profile, setProfile] = useState(null);
  const [prospects, setProspects] = useState([]);
  const [visits, setVisits] = useState([]);
  const [stock, setStock] = useState([]);
  const [loading, setLoading] = useState(true);

  const [prospectForm, setProspectForm] = useState({
    name: '',
    businessType: 'RESTAURANT',
    areaName: 'Downtown',
    address: ''
  });

  const [visitForm, setVisitForm] = useState({
    prospectId: '',
    outcome: 'SURPLUS_COLLECTED',
    feedback: '',
    collectedQty: '10',
    collectedUnit: 'PORTION',
    publishStockListing: true,
    stockTitle: '',
    foodCategory: 'Prepared Meals',
    expiryAt: toLocalInput(new Date(Date.now() + 5 * 3600000)),
    storageNotes: 'Packed in insulated food-grade containers',
    pickupArea: 'Downtown',
    pickupAddress: ''
  });

  const loadData = async () => {
    try {
      const [pRes, prRes, vRes, sRes] = await Promise.all([
        api.get('/volunteers/me/profile'),
        api.get('/sourcing/prospects'),
        api.get('/sourcing/visits'),
        api.get('/sourcing/stock')
      ]);
      setProfile(pRes.data);
      setProspects(prRes.data || []);
      setVisits(vRes.data || []);
      setStock(sRes.data || []);
      if (prRes.data?.length > 0 && !visitForm.prospectId) {
        setVisitForm((prev) => ({ ...prev, prospectId: String(prRes.data[0].id) }));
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

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    try {
      const res = await api.put('/volunteers/me/profile', {
        serviceArea: profile.serviceArea,
        vehicleType: profile.vehicleType,
        maxCapacityKg: Number(profile.maxCapacityKg),
        availableForSourcing: profile.availableForSourcing,
        nightRescueAvailable: profile.nightRescueAvailable
      });
      setProfile(res.data);
      showToast('Volunteer profile updated.');
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleCreateProspect = async (e) => {
    e.preventDefault();
    try {
      await api.post('/sourcing/prospects', prospectForm);
      showToast('Business prospect added.');
      setProspectForm({ ...prospectForm, name: '', address: '' });
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleRecordVisit = async (e) => {
    e.preventDefault();
    try {
      await api.post('/sourcing/visits', {
        prospectId: visitForm.prospectId ? Number(visitForm.prospectId) : null,
        outcome: visitForm.outcome,
        feedback: visitForm.feedback,
        collectedQty: visitForm.outcome === 'SURPLUS_COLLECTED' ? Number(visitForm.collectedQty) : null,
        collectedUnit: visitForm.outcome === 'SURPLUS_COLLECTED' ? visitForm.collectedUnit : null,
        publishStockListing: visitForm.outcome === 'SURPLUS_COLLECTED' && visitForm.publishStockListing,
        stockTitle: visitForm.stockTitle,
        foodCategory: visitForm.foodCategory,
        expiryAt: new Date(visitForm.expiryAt).toISOString(),
        storageNotes: visitForm.storageNotes,
        pickupArea: visitForm.pickupArea,
        pickupAddress: visitForm.pickupAddress
      });
      showToast('Sourcing visit recorded.');
      setVisitForm({ ...visitForm, feedback: '', stockTitle: '' });
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  if (loading) {
    return (
      <div className="fb-page">
        <div className="fb-container">
          <div className="skeleton-stack">
            <div className="fb-skeleton" style={{ height: 30, width: 240 }} />
            <div className="fb-skeleton" style={{ height: 260 }} />
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="fb-page">
      <div className="fb-container">
        <PageHeader
          eyebrow="Volunteer Operations"
          icon="target"
          title="Identity Card, Sourcing &amp; Stock"
          lead="Build your verified identity, log business visits, and publish collected surplus as rescue stock."
        />

        <div className="fb-grid-2 section-gap" style={{ alignItems: 'start' }}>
          {profile && (
            <section className="volunteer-id-card">
              <div className="volunteer-id-top">
                <span className="volunteer-id-kicker"><Icon name="shield" size={14} /> Verified Volunteer Identity</span>
                <span className="fb-pill fb-pill-success"><span className="fb-pill-dot" />Active</span>
              </div>
              <h2 className="volunteer-id-name">{profile.name}</h2>
              <div className="volunteer-id-code">{profile.identityCode}</div>
              <form onSubmit={handleSaveProfile} className="volunteer-id-form">
                <div className="fb-grid-2" style={{ gap: '0.6rem' }}>
                  <input
                    className="fb-input id-input"
                    value={profile.serviceArea || ''}
                    onChange={(e) => setProfile({ ...profile, serviceArea: e.target.value })}
                    placeholder="Service Area"
                  />
                  <input
                    className="fb-input id-input"
                    value={profile.vehicleType || ''}
                    onChange={(e) => setProfile({ ...profile, vehicleType: e.target.value })}
                    placeholder="Vehicle Type"
                  />
                </div>
                <div className="volunteer-id-flags">
                  <label className="checkbox-row id-check">
                    <input
                      type="checkbox"
                      checked={profile.availableForSourcing}
                      onChange={(e) => setProfile({ ...profile, availableForSourcing: e.target.checked })}
                    />
                    Sourcing Available
                  </label>
                  <label className="checkbox-row id-check">
                    <input
                      type="checkbox"
                      checked={profile.nightRescueAvailable}
                      onChange={(e) => setProfile({ ...profile, nightRescueAvailable: e.target.checked })}
                    />
                    Night Rescue (9:30 PM+)
                  </label>
                </div>
                <button className="fb-btn fb-btn-accent fb-btn-sm" type="submit">
                  <Icon name="check" size={15} /> Save Profile
                </button>
              </form>
            </section>
          )}

          <section className="fb-card">
            <div className="fb-card-body form-pad">
              <div className="panel-head" style={{ marginBottom: '0.9rem' }}>
                <div>
                  <div className="fb-eyebrow">New lead</div>
                  <h2 className="panel-title">Add Business Prospect</h2>
                </div>
                <span className="stat-icon tone-info"><Icon name="building" size={18} /></span>
              </div>
              <form onSubmit={handleCreateProspect} className="form-stack">
                <div className="fb-field">
                  <label className="fb-label">Business Name *</label>
                  <input
                    className="fb-input"
                    required
                    placeholder="Business Name (e.g., Sunrise Bakery)"
                    value={prospectForm.name}
                    onChange={(e) => setProspectForm({ ...prospectForm, name: e.target.value })}
                  />
                </div>
                <div className="fb-grid-2" style={{ gap: '0.65rem' }}>
                  <div className="fb-field">
                    <label className="fb-label">Business Type</label>
                    <select
                      className="fb-select"
                      value={prospectForm.businessType}
                      onChange={(e) => setProspectForm({ ...prospectForm, businessType: e.target.value })}
                    >
                      <option value="RESTAURANT">Restaurant</option>
                      <option value="BAKERY">Bakery</option>
                      <option value="CATERER">Caterer</option>
                      <option value="SUPERMARKET">Supermarket</option>
                    </select>
                  </div>
                  <div className="fb-field">
                    <label className="fb-label">Area</label>
                    <input
                      className="fb-input"
                      placeholder="Area"
                      value={prospectForm.areaName}
                      onChange={(e) => setProspectForm({ ...prospectForm, areaName: e.target.value })}
                    />
                  </div>
                </div>
                <div className="fb-field">
                  <label className="fb-label">Address</label>
                  <input
                    className="fb-input"
                    placeholder="Address"
                    value={prospectForm.address}
                    onChange={(e) => setProspectForm({ ...prospectForm, address: e.target.value })}
                  />
                </div>
                <button className="fb-btn fb-btn-primary fb-btn-sm" type="submit">
                  <Icon name="plus" size={15} /> Add Prospect
                </button>
              </form>
            </div>
          </section>
        </div>

        <section className="panel form-panel">
          <div className="panel-head">
            <div>
              <div className="fb-eyebrow">Field report</div>
              <h2 className="panel-title">Record Business Visit &amp; Feedback</h2>
            </div>
            <span className="stat-icon tone-brand"><Icon name="activity" size={18} /></span>
          </div>
          <form onSubmit={handleRecordVisit} className="form-stack">
            <div className="fb-grid-2">
              <div className="fb-field">
                <label className="fb-label">Business Prospect *</label>
                <select
                  className="fb-select"
                  required
                  value={visitForm.prospectId}
                  onChange={(e) => setVisitForm({ ...visitForm, prospectId: e.target.value })}
                >
                  <option value="">Select prospect...</option>
                  {prospects.map((p) => <option key={p.id} value={p.id}>{p.name} ({p.areaName})</option>)}
                </select>
              </div>
              <div className="fb-field">
                <label className="fb-label">Visit Outcome *</label>
                <select
                  className="fb-select"
                  value={visitForm.outcome}
                  onChange={(e) => setVisitForm({ ...visitForm, outcome: e.target.value })}
                >
                  <option value="SURPLUS_COLLECTED">Surplus Collected</option>
                  <option value="NO_SURPLUS">No Surplus Today</option>
                  <option value="FOLLOW_UP">Follow-up Needed</option>
                  <option value="DECLINED">Declined</option>
                </select>
              </div>
            </div>
            <div className="fb-field">
              <label className="fb-label">Visit Feedback (required) *</label>
              <textarea
                className="fb-textarea"
                rows="2"
                required
                placeholder="Notes on conversation, hygiene, and surplus..."
                value={visitForm.feedback}
                onChange={(e) => setVisitForm({ ...visitForm, feedback: e.target.value })}
              />
            </div>

            {visitForm.outcome === 'SURPLUS_COLLECTED' && (
              <div className="collect-box">
                <label className="checkbox-row collect-toggle">
                  <input
                    type="checkbox"
                    checked={visitForm.publishStockListing}
                    onChange={(e) => setVisitForm({ ...visitForm, publishStockListing: e.target.checked })}
                  />
                  <span>Publish collected food as Volunteer Stock Listing</span>
                </label>
                <div className="fb-grid-4 collect-grid">
                  <div className="fb-field">
                    <label className="fb-label">Stock Title</label>
                    <input
                      className="fb-input"
                      placeholder="Stock Title"
                      value={visitForm.stockTitle}
                      onChange={(e) => setVisitForm({ ...visitForm, stockTitle: e.target.value })}
                    />
                  </div>
                  <div className="fb-field">
                    <label className="fb-label">Collected Qty</label>
                    <input
                      type="number"
                      step="0.001"
                      min="0.001"
                      className="fb-input"
                      value={visitForm.collectedQty}
                      onChange={(e) => setVisitForm({ ...visitForm, collectedQty: e.target.value })}
                    />
                  </div>
                  <div className="fb-field">
                    <label className="fb-label">Unit</label>
                    <select
                      className="fb-select"
                      value={visitForm.collectedUnit}
                      onChange={(e) => setVisitForm({ ...visitForm, collectedUnit: e.target.value })}
                    >
                      <option value="PORTION">PORTION</option>
                      <option value="KG">KG</option>
                      <option value="PIECE">PIECE</option>
                    </select>
                  </div>
                  <div className="fb-field">
                    <label className="fb-label">Safe Until</label>
                    <input
                      type="datetime-local"
                      className="fb-input"
                      value={visitForm.expiryAt}
                      onChange={(e) => setVisitForm({ ...visitForm, expiryAt: e.target.value })}
                    />
                  </div>
                </div>
              </div>
            )}
            <div className="form-actions">
              <button className="fb-btn fb-btn-primary" type="submit">
                <Icon name="check" size={15} /> Save Visit
              </button>
            </div>
          </form>
        </section>

        <div className="fb-grid-2" style={{ alignItems: 'start' }}>
          <section className="fb-card">
            <div className="fb-card-body">
              <div className="panel-head" style={{ marginBottom: '0.9rem' }}>
                <h2 className="panel-title">My Volunteer Stock ({stock.length})</h2>
                <span className="fb-pill fb-pill-brand">Stock</span>
              </div>
              {stock.length > 0 ? (
                <div className="shift-list">
                  {stock.map((s) => (
                    <div key={s.id} className="shift-row">
                      <span className="fact-icon"><Icon name="package" size={15} /></span>
                      <div className="shift-copy">
                        <div className="shift-time">{s.title}</div>
                        <div className="shift-meta">{s.quantity - s.reservedQty} / {s.quantity} {s.unit} available</div>
                      </div>
                      <StatusBadge status={s.status} />
                    </div>
                  ))}
                </div>
              ) : (
                <div className="empty-mini">No volunteer stock published yet.</div>
              )}
            </div>
          </section>

          <section className="fb-card">
            <div className="fb-card-body">
              <div className="panel-head" style={{ marginBottom: '0.9rem' }}>
                <h2 className="panel-title">Recent Sourcing Visits ({visits.length})</h2>
                <span className="fb-pill fb-pill-neutral">Field log</span>
              </div>
              {visits.length > 0 ? (
                <div className="shift-list">
                  {visits.map((v) => (
                    <div key={v.id} className="visit-row">
                      <div className="visit-head">
                        <StatusBadge status={v.outcome} />
                        <span className="visit-date">{new Date(v.visitedAt).toLocaleDateString()}</span>
                      </div>
                      <div className="visit-feedback">{v.feedback}</div>
                    </div>
                  ))}
                </div>
              ) : (
                <div className="empty-mini">No visits recorded yet.</div>
              )}
            </div>
          </section>
        </div>
      </div>
    </div>
  );
}
