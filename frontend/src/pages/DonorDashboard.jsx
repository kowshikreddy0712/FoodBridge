import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api, { extractErrorMessage } from '../api/client';
import ConfirmDialog from '../components/ConfirmDialog';
import Icon from '../components/Icon';
import OrganizationVerificationBanner from '../components/OrganizationVerificationBanner';
import PageHeader from '../components/PageHeader';
import StatusBadge from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { FALLBACK_FOOD_IMAGE, formatCountdown, getFoodImage } from '../utils/foodMedia';

const toLocalInput = (date) => {
  const pad = (n) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
};

const TIMELINE_STEPS = ['RESERVED', 'PICKUP_CONFIRMED', 'COLLECTED', 'VERIFIED'];

export default function DonorDashboard() {
  const navigate = useNavigate();
  const { organization } = useAuth();
  const { showToast } = useToast();
  const [listings, setListings] = useState([]);
  const [reservations, setReservations] = useState([]);
  const [volunteers, setVolunteers] = useState([]);
  const [impact, setImpact] = useState(null);
  const [selectedVol, setSelectedVol] = useState({});
  const [loading, setLoading] = useState(true);
  const [showForm, setShowForm] = useState(false);
  const [tab, setTab] = useState('ACTIVE');
  const [cancelTarget, setCancelTarget] = useState(null);
  const [allocationPlan, setAllocationPlan] = useState(null);
  const [nowMs, setNowMs] = useState(Date.now());

  const now = new Date();
  const [form, setForm] = useState({
    title: '',
    category: 'Prepared Meals',
    quantity: '15',
    unit: 'PORTION',
    preparedAt: toLocalInput(new Date(now.getTime() - 3600000)),
    expiryAt: toLocalInput(new Date(now.getTime() + 6 * 3600000)),
    storageNotes: 'Keep refrigerated at 4C or hot above 60C',
    allergenStatus: 'NONE_DECLARED',
    allergensText: '',
    pickupArea: organization?.serviceArea || 'Downtown',
    pickupAddress: '',
    photoUrl: '',
    attestationAccepted: false
  });

  const loadData = async () => {
    try {
      const [listRes, resRes, volRes, repRes] = await Promise.all([
        api.get('/listings', { params: { mine: true, size: 50 } }),
        api.get('/reservations'),
        api.get('/volunteers'),
        api.get('/reports/impact')
      ]);
      setListings(listRes.data.content || []);
      setReservations(resRes.data || []);
      setVolunteers(volRes.data || []);
      setImpact(repRes.data);
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
    const timer = setInterval(() => setNowMs(Date.now()), 30000);
    return () => clearInterval(timer);
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await api.post('/listings', {
        title: form.title,
        category: form.category,
        quantity: Number(form.quantity),
        unit: form.unit,
        preparedAt: new Date(form.preparedAt).toISOString(),
        expiryAt: new Date(form.expiryAt).toISOString(),
        storageNotes: form.storageNotes,
        allergenStatus: form.allergenStatus,
        allergens: form.allergenStatus === 'DECLARED'
          ? form.allergensText.split(',').map((s) => s.trim()).filter(Boolean)
          : [],
        pickupArea: form.pickupArea,
        pickupAddress: form.pickupAddress,
        photoUrl: form.photoUrl || null,
        attestationAccepted: form.attestationAccepted,
        publish: true
      });
      showToast('Surplus food listing published.');
      setShowForm(false);
      setForm({ ...form, title: '', photoUrl: '', attestationAccepted: false });
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleConfirmCancel = async () => {
    if (!cancelTarget) return;
    try {
      await api.post(`/listings/${cancelTarget.id}/cancel`);
      showToast(`Cancelled "${cancelTarget.title}".`);
      setCancelTarget(null);
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleConfirmSlot = async (resId) => {
    try {
      await api.patch(`/reservations/${resId}/pickup-slot`, {
        action: 'CONFIRM',
        volunteerId: selectedVol[resId] ? Number(selectedVol[resId]) : null
      });
      showToast('Pickup slot confirmed.');
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleLoadSplitPlan = async (listingId) => {
    try {
      const res = await api.get(`/listings/${listingId}/allocation-recommendations`);
      setAllocationPlan(res.data);
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const isApproved = organization?.verificationStatus === 'APPROVED';
  const filteredListings = listings.filter((l) =>
    tab === 'ACTIVE'
      ? l.status === 'AVAILABLE' || l.status === 'DRAFT'
      : l.status === 'EXPIRED' || l.status === 'CANCELLED'
  );
  const activeCount = listings.filter((l) => l.status === 'AVAILABLE' || l.status === 'DRAFT').length;
  const archiveCount = listings.filter((l) => l.status === 'EXPIRED' || l.status === 'CANCELLED').length;
  const activeResCount = reservations.filter((r) => ['RESERVED', 'PICKUP_CONFIRMED', 'COLLECTED'].includes(r.status)).length;

  return (
    <div className="fb-page">
      <div className="fb-container">
        <OrganizationVerificationBanner />

        <PageHeader
          eyebrow="Donor Studio"
          icon="leaf"
          title={organization?.name || 'Your Kitchen'}
          lead="Publish surplus food, confirm pickup slots, and track every handover to verified impact."
          actions={
            <button
              className="fb-btn fb-btn-primary"
              disabled={!isApproved}
              onClick={() => setShowForm(!showForm)}
            >
              <Icon name={showForm ? 'x' : 'plus'} size={16} />
              {showForm ? 'Close Form' : 'Donate Surplus Food'}
            </button>
          }
        />

        <div className="stat-grid">
          <div className="stat-card">
            <span className="stat-icon tone-brand"><Icon name="package" size={18} /></span>
            <div className="stat-copy">
              <div className="stat-label">Active Listings</div>
              <div className="stat-value">{listings.filter((l) => l.status === 'AVAILABLE').length}</div>
            </div>
          </div>
          <div className="stat-card">
            <span className="stat-icon tone-info"><Icon name="clock" size={18} /></span>
            <div className="stat-copy">
              <div className="stat-label">Active Reservations</div>
              <div className="stat-value">{activeResCount}</div>
            </div>
          </div>
          <div className="stat-card">
            <span className="stat-icon tone-success"><Icon name="shield" size={18} /></span>
            <div className="stat-copy">
              <div className="stat-label">Verified Handovers</div>
              <div className="stat-value">{impact?.summary?.verifiedDonationsCount ?? 0}</div>
            </div>
          </div>
          <div className="stat-card">
            <span className="stat-icon tone-accent"><Icon name="activity" size={18} /></span>
            <div className="stat-copy">
              <div className="stat-label">Avg Collection Time</div>
              <div className="stat-value">
                {impact?.summary?.averageTimeToCollectionMinutes != null
                  ? `${impact.summary.averageTimeToCollectionMinutes.toFixed(0)}m`
                  : '—'}
              </div>
            </div>
          </div>
        </div>

        {showForm && (
          <section className="panel form-panel">
            <div className="panel-head">
              <div>
                <div className="fb-eyebrow">New surplus listing</div>
                <h2 className="panel-title">Publish Surplus Food Listing</h2>
              </div>
              <button type="button" className="icon-btn" onClick={() => setShowForm(false)} aria-label="Close form">
                <Icon name="x" size={17} />
              </button>
            </div>
            <form onSubmit={handleCreate} className="form-stack">
              <div className="fb-grid-3">
                <div className="fb-field" style={{ gridColumn: 'span 2' }}>
                  <label className="fb-label">Food Title *</label>
                  <input
                    className="fb-input"
                    required
                    placeholder="e.g., Warm Vegetable Biryani Trays"
                    value={form.title}
                    onChange={(e) => setForm({ ...form, title: e.target.value })}
                  />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Category *</label>
                  <select className="fb-select" value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })}>
                    <option>Prepared Meals</option>
                    <option>Bakery</option>
                    <option>Fresh Produce</option>
                    <option>Dairy & Chilled</option>
                    <option>Packaged Dry Goods</option>
                  </select>
                </div>
              </div>

              <div className="fb-grid-4">
                <div className="fb-field">
                  <label className="fb-label">Quantity *</label>
                  <input
                    type="number"
                    step="0.001"
                    min="0.001"
                    className="fb-input"
                    required
                    value={form.quantity}
                    onChange={(e) => setForm({ ...form, quantity: e.target.value })}
                  />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Unit *</label>
                  <select className="fb-select" value={form.unit} onChange={(e) => setForm({ ...form, unit: e.target.value })}>
                    <option value="PORTION">PORTION</option>
                    <option value="KG">KG</option>
                    <option value="G">G</option>
                    <option value="L">L</option>
                    <option value="ML">ML</option>
                    <option value="PIECE">PIECE</option>
                  </select>
                </div>
                <div className="fb-field">
                  <label className="fb-label">Prepared Time *</label>
                  <input
                    type="datetime-local"
                    className="fb-input"
                    required
                    value={form.preparedAt}
                    onChange={(e) => setForm({ ...form, preparedAt: e.target.value })}
                  />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Pickup Deadline *</label>
                  <input
                    type="datetime-local"
                    className="fb-input"
                    required
                    value={form.expiryAt}
                    onChange={(e) => setForm({ ...form, expiryAt: e.target.value })}
                  />
                </div>
              </div>

              <div className="fb-grid-3">
                <div className="fb-field">
                  <label className="fb-label">Allergen Status *</label>
                  <select className="fb-select" value={form.allergenStatus} onChange={(e) => setForm({ ...form, allergenStatus: e.target.value })}>
                    <option value="NONE_DECLARED">None Declared</option>
                    <option value="DECLARED">Declared (Specify)</option>
                    <option value="UNKNOWN">Unknown</option>
                  </select>
                </div>
                <div className="fb-field">
                  <label className="fb-label">Pickup Area *</label>
                  <input className="fb-input" required value={form.pickupArea} onChange={(e) => setForm({ ...form, pickupArea: e.target.value })} />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Food Photo URL (optional)</label>
                  <input
                    className="fb-input"
                    placeholder="https://... (auto-matched if blank)"
                    value={form.photoUrl}
                    onChange={(e) => setForm({ ...form, photoUrl: e.target.value })}
                  />
                </div>
              </div>

              {form.allergenStatus === 'DECLARED' && (
                <div className="fb-field">
                  <label className="fb-label">Allergens (comma-separated) *</label>
                  <input
                    className="fb-input"
                    required
                    placeholder="e.g., Gluten, Dairy, Nuts"
                    value={form.allergensText}
                    onChange={(e) => setForm({ ...form, allergensText: e.target.value })}
                  />
                </div>
              )}

              <div className="fb-grid-2">
                <div className="fb-field">
                  <label className="fb-label">Pickup Address *</label>
                  <input
                    className="fb-input"
                    required
                    placeholder="Street address & loading instructions"
                    value={form.pickupAddress}
                    onChange={(e) => setForm({ ...form, pickupAddress: e.target.value })}
                  />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Storage & Handling Notes *</label>
                  <input
                    className="fb-input"
                    required
                    value={form.storageNotes}
                    onChange={(e) => setForm({ ...form, storageNotes: e.target.value })}
                  />
                </div>
              </div>

              <label className="checkbox-row attest-box">
                <input
                  type="checkbox"
                  checked={form.attestationAccepted}
                  onChange={(e) => setForm({ ...form, attestationAccepted: e.target.checked })}
                />
                <span>
                  I attest that preparation time, storage notes, and allergen disclosures are accurate. FoodBridge does not certify food safety; recipients inspect food at collection.
                </span>
              </label>

              <div className="form-actions">
                <button className="fb-btn fb-btn-outline" type="button" onClick={() => setShowForm(false)}>Cancel</button>
                <button className="fb-btn fb-btn-primary" type="submit">
                  <Icon name="send" size={15} />
                  Publish Listing
                </button>
              </div>
            </form>
          </section>
        )}

        <div className="section-bar">
          <div>
            <div className="fb-eyebrow">Inventory</div>
            <h2 className="section-h2">Your Surplus Donations</h2>
          </div>
          <div className="segmented">
            <button
              className={`segmented-btn${tab === 'ACTIVE' ? ' active' : ''}`}
              onClick={() => setTab('ACTIVE')}
            >
              Active <span className="segmented-count">{activeCount}</span>
            </button>
            <button
              className={`segmented-btn${tab === 'ARCHIVE' ? ' active' : ''}`}
              onClick={() => setTab('ARCHIVE')}
            >
              Expired &amp; Cancelled <span className="segmented-count">{archiveCount}</span>
            </button>
          </div>
        </div>

        {loading ? (
          <div className="fb-grid-3 section-gap">
            {[1, 2, 3].map((n) => <div key={n} className="fb-skeleton" style={{ height: 300 }} />)}
          </div>
        ) : filteredListings.length > 0 ? (
          <div className="fb-grid-3 section-gap">
            {filteredListings.map((l) => (
              <article key={l.id} className="fb-card fb-card-hover listing-card">
                <div className="listing-media">
                  <img
                    className="fb-food-img"
                    src={getFoodImage(l.photoUrl, l.category)}
                    alt={l.title}
                    onError={(e) => { e.currentTarget.src = FALLBACK_FOOD_IMAGE; }}
                  />
                  <div className="listing-media-badges">
                    <StatusBadge status={l.status} />
                    <StatusBadge status={l.urgencyLevel} />
                  </div>
                </div>
                <div className="fb-card-body">
                  <h3 className="listing-title">{l.title}</h3>
                  <div className="listing-meta">
                    <Icon name="package" size={14} />
                    {l.availableQty} / {l.quantity} {l.unit} remaining
                    <span className="dot-sep">·</span>
                    <Icon name="mapPin" size={14} /> {l.pickupArea}
                  </div>
                  <div className="listing-foot">
                    <span className="listing-countdown"><Icon name="clock" size={14} /> {formatCountdown(l.expiryAt, nowMs)}</span>
                    <div className="listing-actions">
                      <button
                        className="fb-btn fb-btn-outline fb-btn-sm"
                        onClick={async () => {
                          try {
                            const res = await api.get(`/listings/${l.id}/passport`);
                            navigate(`/passport/${res.data.reference}`);
                          } catch (err) {
                            showToast(extractErrorMessage(err), 'error');
                          }
                        }}
                      >
                        <Icon name="qr" size={14} />
                        Passport
                      </button>
                      {(l.status === 'AVAILABLE' || l.status === 'DRAFT') && (
                        <>
                          {l.status === 'AVAILABLE' && l.availableQty > 0 && (
                            <button
                              className="fb-btn fb-btn-outline fb-btn-sm"
                              onClick={() => handleLoadSplitPlan(l.id)}
                            >
                              <Icon name="layers" size={14} />
                              Split Plan
                            </button>
                          )}
                          <button
                            className="fb-btn fb-btn-danger fb-btn-sm"
                            onClick={() => setCancelTarget(l)}
                          >
                            Cancel
                          </button>
                        </>
                      )}
                    </div>
                  </div>
                </div>
              </article>
            ))}
          </div>
        ) : (
          <div className="empty-state section-gap">
            <span className="empty-icon"><Icon name="inbox" size={24} /></span>
            <div className="empty-title">No {tab === 'ACTIVE' ? 'active' : 'archived'} listings yet</div>
            <p className="empty-text">
              {tab === 'ACTIVE'
                ? 'Publish your first surplus listing to start matching with verified community kitchens.'
                : 'Expired and cancelled listings will appear here for your records.'}
            </p>
            {tab === 'ACTIVE' && isApproved && (
              <button className="fb-btn fb-btn-primary fb-btn-sm" onClick={() => setShowForm(true)}>
                <Icon name="plus" size={15} /> Donate Surplus Food
              </button>
            )}
          </div>
        )}

        {allocationPlan && (
          <section className="panel highlight-panel section-gap">
            <div className="panel-head">
              <div>
                <div className="fb-eyebrow">Intelligent Donation Splitting</div>
                <h3 className="panel-title">
                  Allocation Plan for &ldquo;{allocationPlan.listingTitle}&rdquo; ({allocationPlan.availableQty} {allocationPlan.unit})
                </h3>
              </div>
              <button className="icon-btn" onClick={() => setAllocationPlan(null)} aria-label="Close allocation plan">
                <Icon name="x" size={17} />
              </button>
            </div>
            <p className="panel-note">{allocationPlan.note}</p>
            {allocationPlan.recommendations.length > 0 ? (
              <div className="stack-sm">
                {allocationPlan.recommendations.map((rec) => (
                  <div key={rec.requestId} className="list-row">
                    <div className="list-row-main">
                      <strong>{rec.recipientOrgName}</strong> — {rec.requestTitle}
                      <div className="list-row-sub">Unmet demand: {rec.unmetDemandQty} {rec.unit}</div>
                    </div>
                    <div className="list-row-side">
                      <StatusBadge status={rec.feasibilityStatus} />
                      <strong className="allocate-qty">Allocate {rec.proposedQty} {rec.unit}</strong>
                    </div>
                  </div>
                ))}
              </div>
            ) : (
              <div className="panel-note">No feasible matching NGO requests found for this listing right now.</div>
            )}
            {allocationPlan.excluded.length > 0 && (
              <div className="panel-footnote">
                <strong>Excluded:</strong>{' '}
                {allocationPlan.excluded.map((e) => `${e.recipientOrgName} (${e.reason})`).join(' · ')}
              </div>
            )}
          </section>
        )}

        <div className="section-bar">
          <div>
            <div className="fb-eyebrow">Logistics</div>
            <h2 className="section-h2">Incoming Reservations &amp; Handover Tracking</h2>
          </div>
        </div>

        <div className="stack">
          {reservations.map((r) => {
            const currentIdx = TIMELINE_STEPS.indexOf(r.status);
            return (
              <article key={r.id} className="fb-card reservation-card">
                <div className="fb-card-body reservation-body">
                  <div className="reservation-main">
                    <div className="reservation-head">
                      <strong>{r.listingTitle}</strong>
                      <StatusBadge status={r.status} />
                    </div>
                    <div className="reservation-meta">
                      Recipient: <strong>{r.recipientOrgName}</strong> · Reserved: <strong>{r.requestedQty} {r.unit}</strong>
                      {r.pickupScheduledAt && ` · Slot: ${new Date(r.pickupScheduledAt).toLocaleString()}`}
                    </div>
                    <div className="fb-timeline">
                      {TIMELINE_STEPS.map((step, idx) => (
                        <span
                          key={step}
                          className={`fb-step ${idx < currentIdx ? 'done' : idx === currentIdx ? 'current' : ''}`}
                        >
                          {step.replaceAll('_', ' ')}
                        </span>
                      ))}
                    </div>
                  </div>

                  <div className="reservation-actions">
                    {r.pickupStatus === 'PROPOSED' && (
                      <>
                        <select
                          className="fb-select compact-select"
                          value={selectedVol[r.id] || ''}
                          onChange={(e) => setSelectedVol({ ...selectedVol, [r.id]: e.target.value })}
                        >
                          <option value="">Self-pickup (no volunteer)</option>
                          {volunteers.map((v) => (
                            <option key={v.id} value={v.id}>{v.name}</option>
                          ))}
                        </select>
                        <button className="fb-btn fb-btn-primary fb-btn-sm" onClick={() => handleConfirmSlot(r.id)}>
                          Confirm Slot
                        </button>
                      </>
                    )}
                    {r.pickupId && ['COLLECTED', 'DISPUTED', 'VERIFIED'].includes(r.status) && (
                      <Link className="fb-btn fb-btn-accent fb-btn-sm" to={`/pickups/${r.pickupId}/verify`}>
                        <Icon name="shield" size={14} />
                        {r.status === 'VERIFIED' ? 'View Verification' : 'Verify Handover'}
                      </Link>
                    )}
                  </div>
                </div>
              </article>
            );
          })}
          {reservations.length === 0 && (
            <div className="empty-state">
              <span className="empty-icon"><Icon name="truck" size={24} /></span>
              <div className="empty-title">No reservations received yet</div>
              <p className="empty-text">When a community kitchen reserves your surplus, pickup coordination and handover tracking will appear here.</p>
            </div>
          )}
        </div>
      </div>

      <ConfirmDialog
        open={Boolean(cancelTarget)}
        title="Cancel surplus listing?"
        message={`Cancelling "${cancelTarget?.title}" will release any uncollected reservations. This action cannot be undone.`}
        confirmLabel="Yes, Cancel Listing"
        danger
        onConfirm={handleConfirmCancel}
        onCancel={() => setCancelTarget(null)}
      />
    </div>
  );
}
