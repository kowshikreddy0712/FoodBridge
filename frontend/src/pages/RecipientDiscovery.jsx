import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api, { extractErrorMessage } from '../api/client';
import ConfirmDialog from '../components/ConfirmDialog';
import Icon from '../components/Icon';
import NgoFeedbackForm from '../components/NgoFeedbackForm';
import OrganizationVerificationBanner from '../components/OrganizationVerificationBanner';
import PageHeader from '../components/PageHeader';
import StatusBadge from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { FALLBACK_FOOD_IMAGE, formatCountdown, getFoodImage } from '../utils/foodMedia';

const CATEGORIES = ['All', 'Prepared Meals', 'Bakery', 'Fresh Produce', 'Dairy & Chilled', 'Packaged Dry Goods'];

export default function RecipientDiscovery() {
  const { organization } = useAuth();
  const { showToast } = useToast();
  const [listings, setListings] = useState([]);
  const [reservations, setReservations] = useState([]);
  const [loading, setLoading] = useState(true);
  const [filters, setFilters] = useState({ q: '', area: '', category: 'All', excludeAllergens: '', minQty: '' });
  const [slotInput, setSlotInput] = useState({});
  const [latestCode, setLatestCode] = useState(null);
  const [cancelTarget, setCancelTarget] = useState(null);
  const [nowMs, setNowMs] = useState(Date.now());

  const loadData = async (overrideCategory) => {
    try {
      const cat = overrideCategory !== undefined ? overrideCategory : filters.category;
      const params = { status: 'AVAILABLE', size: 30 };
      if (filters.q) params.q = filters.q;
      if (filters.area) params.area = filters.area;
      if (cat && cat !== 'All') params.category = cat;
      if (filters.minQty) params.minQty = filters.minQty;
      if (filters.excludeAllergens) {
        params.excludeAllergens = filters.excludeAllergens.split(',').map((s) => s.trim()).filter(Boolean);
      }

      const [listRes, resRes] = await Promise.all([
        api.get('/listings', { params }),
        api.get('/reservations')
      ]);
      setListings(listRes.data.content || []);
      setReservations(resRes.data || []);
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

  const handleQuickReserve = async (listing) => {
    try {
      const qty = Number(listing.availableQty);
      const res = await api.post(
        `/listings/${listing.id}/reservations`,
        { requestedQty: qty },
        { headers: { 'Idempotency-Key': `ui-${listing.id}-${Date.now()}` } }
      );
      setLatestCode({ reservationId: res.data.id, code: res.data.confirmationCode, title: listing.title });
      showToast(`Reserved ${qty} ${listing.unit} of "${listing.title}".`);
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleProposeSlot = async (resId) => {
    const raw = slotInput[resId];
    if (!raw) {
      showToast('Select a pickup date and time first.', 'warning');
      return;
    }
    try {
      await api.patch(`/reservations/${resId}/pickup-slot`, {
        scheduledAt: new Date(raw).toISOString(),
        action: 'PROPOSE'
      });
      showToast('Pickup slot proposed to donor.');
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleConfirmCancel = async () => {
    if (!cancelTarget) return;
    try {
      await api.post(`/reservations/${cancelTarget.id}/cancel`);
      showToast('Reservation cancelled.');
      setCancelTarget(null);
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const isApproved = organization?.verificationStatus === 'APPROVED';

  return (
    <div className="fb-page">
      <div className="fb-container">
        <OrganizationVerificationBanner />

        <PageHeader
          eyebrow="Surplus Marketplace"
          icon="grid"
          title="Find Surplus Food"
          lead="Sorted by earliest pickup deadline. Inspect food quality at collection."
        />

        {latestCode && (
          <div className="code-banner">
            <div className="code-banner-copy">
              <div className="code-banner-label">
                <Icon name="shield" size={15} /> Handover Confirmation Code
              </div>
              <div className="code-banner-title">
                {latestCode.title} <span className="code-banner-id">Reservation #{latestCode.reservationId}</span>
              </div>
              <div className="code-banner-note">Share this code with the donor only at physical handover.</div>
            </div>
            <div className="code-banner-value">{latestCode.code}</div>
          </div>
        )}

        {/* Filters */}
        <section className="panel filter-panel">
          <div className="chip-row">
            {CATEGORIES.map((cat) => (
              <button
                key={cat}
                type="button"
                className={`chip${filters.category === cat ? ' active' : ''}`}
                onClick={() => {
                  setFilters({ ...filters, category: cat });
                  loadData(cat);
                }}
              >
                {cat}
              </button>
            ))}
          </div>
          <div className="filter-grid">
            <div className="input-with-icon">
              <Icon name="search" size={16} />
              <input
                className="fb-input"
                placeholder="Search food title..."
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
            <div className="input-with-icon">
              <Icon name="shield" size={16} />
              <input
                className="fb-input"
                placeholder="Exclude allergens (e.g. Gluten)"
                value={filters.excludeAllergens}
                onChange={(e) => setFilters({ ...filters, excludeAllergens: e.target.value })}
              />
            </div>
            <div className="filter-actions">
              <input
                type="number"
                className="fb-input"
                placeholder="Min qty"
                value={filters.minQty}
                onChange={(e) => setFilters({ ...filters, minQty: e.target.value })}
              />
              <button className="fb-btn fb-btn-primary fb-btn-sm" onClick={() => loadData()}>
                <Icon name="filter" size={14} />
                Filter
              </button>
            </div>
          </div>
        </section>

        <div className="results-bar">
          <span className="results-count">
            <strong>{listings.length}</strong> {listings.length === 1 ? 'listing' : 'listings'} available
          </span>
          <span className="results-hint"><Icon name="clock" size={14} /> Live countdowns refresh automatically</span>
        </div>

        {/* Marketplace Cards */}
        {loading ? (
          <div className="fb-grid-3 section-gap">
            {[1, 2, 3].map((n) => <div key={n} className="fb-skeleton" style={{ height: 340 }} />)}
          </div>
        ) : listings.length > 0 ? (
          <div className="fb-grid-3 section-gap">
            {listings.map((l) => (
              <article key={l.id} className="fb-card fb-card-hover food-card">
                <Link className="food-media" to={`/listings/${l.id}`}>
                  <img
                    src={getFoodImage(l.photoUrl, l.category)}
                    alt={l.title}
                    onError={(e) => { e.currentTarget.src = FALLBACK_FOOD_IMAGE; }}
                  />
                </Link>
                <div className="food-card-body">
                  <div className="food-badges">
                    <span className="fb-pill fb-pill-neutral">{l.category}</span>
                    <StatusBadge status={l.urgencyLevel} />
                  </div>
                  <Link to={`/listings/${l.id}`}>
                    <h3 className="food-title">{l.title}</h3>
                  </Link>
                  <div className="food-sub">
                    <Icon name="building" size={14} /> {l.donorOrgName}
                    <span className="dot-sep">·</span>
                    <Icon name="mapPin" size={14} /> {l.pickupArea}
                  </div>
                  <div className="food-qty-row">
                    <strong>{l.availableQty} {l.unit}</strong> available
                    <span className="muted"> (of {l.quantity})</span>
                  </div>
                  <div className="food-allergen">
                    <Icon name="info" size={13} />
                    Allergens: {l.allergenStatus === 'DECLARED' ? l.allergens.join(', ') : l.allergenStatus.replaceAll('_', ' ')}
                  </div>
                  <div className="food-foot">
                    <span className="food-countdown"><Icon name="clock" size={14} /> {formatCountdown(l.expiryAt, nowMs)}</span>
                    <div className="food-actions">
                      <Link className="fb-btn fb-btn-outline fb-btn-sm" to={`/listings/${l.id}`}>Details</Link>
                      <button
                        className="fb-btn fb-btn-primary fb-btn-sm"
                        disabled={!isApproved || l.availableQty <= 0}
                        onClick={() => handleQuickReserve(l)}
                      >
                        Reserve
                      </button>
                    </div>
                  </div>
                </div>
              </article>
            ))}
          </div>
        ) : (
          <div className="empty-state section-gap">
            <span className="empty-icon"><Icon name="search" size={24} /></span>
            <div className="empty-title">No matching surplus food listings</div>
            <p className="empty-text">Try clearing or broadening your filters — new surplus is listed throughout the day.</p>
          </div>
        )}

        {/* Reservation History & Pickup Scheduling */}
        <div className="section-bar">
          <div>
            <div className="fb-eyebrow">Coordination</div>
            <h2 className="section-h2">Your Reservations &amp; Pickup Scheduling</h2>
          </div>
        </div>
        <div className="stack">
          {reservations.map((r) => (
            <article key={r.id} className="fb-card reservation-card">
              <div className="fb-card-body reservation-body">
                <div className="reservation-main">
                  <div className="reservation-head">
                    <strong>{r.listingTitle}</strong>
                    <StatusBadge status={r.status} />
                  </div>
                  <div className="reservation-meta">
                    Donor: {r.donorOrgName} · Qty: <strong>{r.requestedQty} {r.unit}</strong>
                    {r.pickupScheduledAt && ` · Pickup: ${new Date(r.pickupScheduledAt).toLocaleString()}`}
                  </div>
                </div>

                <div className="reservation-actions">
                  {r.status === 'RESERVED' && (
                    <>
                      <input
                        type="datetime-local"
                        className="fb-input compact-input"
                        value={slotInput[r.id] || ''}
                        onChange={(e) => setSlotInput({ ...slotInput, [r.id]: e.target.value })}
                      />
                      <button className="fb-btn fb-btn-primary fb-btn-sm" onClick={() => handleProposeSlot(r.id)}>
                        Propose Slot
                      </button>
                    </>
                  )}
                  {(r.status === 'RESERVED' || r.status === 'PICKUP_CONFIRMED') && (
                    <button className="fb-btn fb-btn-danger fb-btn-sm" onClick={() => setCancelTarget(r)}>
                      Cancel
                    </button>
                  )}
                  {r.pickupId && ['COLLECTED', 'DISPUTED', 'VERIFIED'].includes(r.status) && (
                    <Link className="fb-btn fb-btn-accent fb-btn-sm" to={`/pickups/${r.pickupId}/verify`}>
                      <Icon name="shield" size={14} />
                      {r.status === 'VERIFIED' ? 'View Receipt' : 'Verify Receipt'}
                    </Link>
                  )}
                </div>
              </div>
            </article>
          ))}
          {reservations.length === 0 && (
            <div className="empty-state">
              <span className="empty-icon"><Icon name="calendar" size={24} /></span>
              <div className="empty-title">You haven&rsquo;t reserved any surplus food yet</div>
              <p className="empty-text">Reserve a listing above and your pickup coordination will appear here.</p>
            </div>
          )}
        </div>

        <NgoFeedbackForm />
      </div>

      <ConfirmDialog
        open={Boolean(cancelTarget)}
        title="Cancel reservation?"
        message={`Release ${cancelTarget?.requestedQty} ${cancelTarget?.unit} of "${cancelTarget?.listingTitle}" back to available surplus?`}
        confirmLabel="Cancel Reservation"
        danger
        onConfirm={handleConfirmCancel}
        onCancel={() => setCancelTarget(null)}
      />
    </div>
  );
}
