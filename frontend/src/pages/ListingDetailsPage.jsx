import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import api, { extractErrorMessage } from '../api/client';
import Icon from '../components/Icon';
import OrganizationVerificationBanner from '../components/OrganizationVerificationBanner';
import StatusBadge from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { FALLBACK_FOOD_IMAGE, formatCountdown, getFoodImage } from '../utils/foodMedia';

export default function ListingDetailsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user, organization } = useAuth();
  const { showToast } = useToast();
  const [listing, setListing] = useState(null);
  const [qty, setQty] = useState('');
  const [reservation, setReservation] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    api.get(`/listings/${id}`)
      .then((res) => {
        setListing(res.data);
        setQty(String(res.data.availableQty));
      })
      .catch((err) => showToast(extractErrorMessage(err), 'error'))
      .finally(() => setLoading(false));
  }, [id]);

  const handleReserve = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const res = await api.post(
        `/listings/${id}/reservations`,
        { requestedQty: Number(qty) },
        { headers: { 'Idempotency-Key': `detail-${id}-${Date.now()}` } }
      );
      setReservation(res.data);
      showToast('Reservation confirmed.');
      const updated = await api.get(`/listings/${id}`);
      setListing(updated.data);
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    } finally {
      setBusy(false);
    }
  };

  if (loading) {
    return (
      <div className="fb-page">
        <div className="fb-container">
          <div className="skeleton-stack">
            <div className="fb-skeleton" style={{ height: 22, width: 140 }} />
            <div className="fb-skeleton" style={{ height: 420 }} />
          </div>
        </div>
      </div>
    );
  }

  if (!listing) {
    return (
      <div className="fb-page">
        <div className="fb-container">
          <div className="empty-state">
            <span className="empty-icon"><Icon name="inbox" size={24} /></span>
            <div className="empty-title">Listing not found</div>
            <p className="empty-text">This listing may have been cancelled or is no longer available.</p>
            <Link className="fb-btn fb-btn-primary fb-btn-sm" to={user?.role === 'DONOR' ? '/donor' : '/discover'}>
              Back to listings
            </Link>
          </div>
        </div>
      </div>
    );
  }

  const canReserve = user?.role === 'RECIPIENT'
    && organization?.verificationStatus === 'APPROVED'
    && listing.status === 'AVAILABLE'
    && listing.availableQty > 0;

  return (
    <div className="fb-page">
      <div className="fb-container">
        <OrganizationVerificationBanner />

        <div className="back-row">
          <Link className="back-link" to={user?.role === 'DONOR' ? '/donor' : '/discover'}>
            <Icon name="arrowLeft" size={15} />
            Back to listings
          </Link>
        </div>

        <div className="detail-grid">
          <div className="detail-media-card fb-card">
            <img
              src={getFoodImage(listing.photoUrl, listing.category)}
              alt={listing.title}
              onError={(e) => { e.currentTarget.src = FALLBACK_FOOD_IMAGE; }}
            />
            <div className="detail-media-overlay">
              <span className="fb-pill fb-pill-neutral">{listing.category}</span>
              <StatusBadge status={listing.urgencyLevel} />
            </div>
          </div>

          <div className="fb-card">
            <div className="detail-body">
              <div className="detail-badges">
                <StatusBadge status={listing.status} />
                <StatusBadge status={listing.urgencyLevel} />
              </div>

              <h1 className="detail-title">{listing.title}</h1>
              <div className="detail-byline">
                <Icon name="building" size={15} /> Donated by <strong>{listing.donorOrgName}</strong>
                <span className="dot-sep">·</span>
                <Icon name="mapPin" size={15} /> {listing.pickupArea}
              </div>

              <div className="detail-stats">
                <div className="detail-stat tone-brand-soft">
                  <span className="detail-stat-label">Available Quantity</span>
                  <span className="detail-stat-value">{listing.availableQty} {listing.unit}</span>
                </div>
                <div className="detail-stat tone-accent-soft">
                  <span className="detail-stat-label">Pickup Window</span>
                  <span className="detail-stat-value accent"><Icon name="clock" size={17} /> {formatCountdown(listing.expiryAt)}</span>
                </div>
              </div>

              <dl className="detail-list">
                <div>
                  <dt><Icon name="mapPin" size={15} /> Pickup Address</dt>
                  <dd>{listing.pickupAddress}</dd>
                </div>
                <div>
                  <dt><Icon name="clock" size={15} /> Prepared At</dt>
                  <dd>{listing.preparedAt ? new Date(listing.preparedAt).toLocaleString() : '—'}</dd>
                </div>
                <div>
                  <dt><Icon name="calendar" size={15} /> Deadline</dt>
                  <dd>{new Date(listing.expiryAt).toLocaleString()}</dd>
                </div>
                <div>
                  <dt><Icon name="package" size={15} /> Storage Notes</dt>
                  <dd>{listing.storageNotes}</dd>
                </div>
                <div>
                  <dt><Icon name="alert" size={15} /> Allergens</dt>
                  <dd>
                    {listing.allergenStatus === 'DECLARED'
                      ? listing.allergens.join(', ')
                      : listing.allergenStatus.replaceAll('_', ' ')}
                  </dd>
                </div>
              </dl>

              <div className="detail-passport-row">
                <button
                  type="button"
                  className="fb-btn fb-btn-outline fb-btn-sm"
                  onClick={async () => {
                    try {
                      const res = await api.get(`/listings/${id}/passport`);
                      navigate(`/passport/${res.data.reference}`);
                    } catch (err) {
                      showToast(extractErrorMessage(err), 'error');
                    }
                  }}
                >
                  <Icon name="qr" size={15} />
                  View Digital Food Passport &amp; QR
                </button>
              </div>

              {reservation && (
                <div className="code-banner inline-banner">
                  <div className="code-banner-copy">
                    <div className="code-banner-label"><Icon name="check" size={15} /> Reservation #{reservation.id} Confirmed</div>
                    <div className="code-banner-note">Confirmation Code (share at physical handover):</div>
                  </div>
                  <div className="code-banner-value">{reservation.confirmationCode}</div>
                </div>
              )}

              {user?.role === 'RECIPIENT' && (
                <form onSubmit={handleReserve} className="reserve-form">
                  <div className="fb-field" style={{ flex: 1 }}>
                    <label className="fb-label">Quantity to Reserve ({listing.unit})</label>
                    <input
                      type="number"
                      step="0.001"
                      min="0.001"
                      max={listing.availableQty}
                      className="fb-input"
                      required
                      disabled={!canReserve}
                      value={qty}
                      onChange={(e) => setQty(e.target.value)}
                    />
                  </div>
                  <button className="fb-btn fb-btn-primary" type="submit" disabled={!canReserve || busy}>
                    {busy ? 'Reserving...' : 'Reserve Now'}
                    {!busy && <Icon name="arrowRight" size={16} />}
                  </button>
                </form>
              )}

              <p className="detail-disclaimer">
                <Icon name="info" size={14} />
                FoodBridge is not a food-safety certifier. Donors attest to accuracy and recipients inspect food at collection.
              </p>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
