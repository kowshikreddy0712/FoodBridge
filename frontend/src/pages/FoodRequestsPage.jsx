import React, { useEffect, useState } from 'react';
import api, { extractErrorMessage } from '../api/client';
import Icon from '../components/Icon';
import OrganizationVerificationBanner from '../components/OrganizationVerificationBanner';
import PageHeader from '../components/PageHeader';
import StatusBadge from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

const toLocalInput = (date) => {
  const pad = (n) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
};

export default function FoodRequestsPage() {
  const { user, organization } = useAuth();
  const { showToast } = useToast();
  const [requests, setRequests] = useState([]);
  const [donors, setDonors] = useState([]);
  const [crossRegionOnly, setCrossRegionOnly] = useState(false);
  const [showForm, setShowForm] = useState(false);
  const [offerQty, setOfferQty] = useState({});
  const [offerNotes, setOfferNotes] = useState({});
  const [loading, setLoading] = useState(true);

  const [form, setForm] = useState({
    title: '',
    foodCategory: 'Prepared Meals',
    requiredQty: '50',
    unit: 'PORTION',
    peopleCount: '50',
    neededBy: toLocalInput(new Date(Date.now() + 8 * 3600000)),
    dietaryNotes: '',
    urgency: 'HIGH',
    targetDonorOrgId: '',
    areaName: organization?.serviceArea || 'Downtown',
    crossRegionEnabled: false
  });

  const loadData = async () => {
    try {
      const [reqRes, donorRes] = await Promise.all([
        api.get('/requests', { params: crossRegionOnly ? { crossRegion: true } : {} }),
        user.role === 'RECIPIENT' ? api.get('/organizations/donors') : Promise.resolve({ data: [] })
      ]);
      setRequests(reqRes.data || []);
      setDonors(donorRes.data || []);
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [crossRegionOnly]);

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await api.post('/requests', {
        title: form.title,
        foodCategory: form.foodCategory,
        requiredQty: Number(form.requiredQty),
        unit: form.unit,
        peopleCount: form.peopleCount ? Number(form.peopleCount) : null,
        neededBy: new Date(form.neededBy).toISOString(),
        dietaryNotes: form.dietaryNotes || null,
        urgency: form.urgency,
        targetDonorOrgId: form.targetDonorOrgId ? Number(form.targetDonorOrgId) : null,
        areaName: form.areaName,
        crossRegionEnabled: form.crossRegionEnabled
      });
      showToast('Food request published.');
      setShowForm(false);
      setForm({ ...form, title: '' });
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleSubmitOffer = async (requestId, maxQty) => {
    const qty = Number(offerQty[requestId] || maxQty);
    try {
      await api.post(`/requests/${requestId}/offers`, {
        offeredQty: qty,
        notes: offerNotes[requestId] || null
      });
      showToast('Offer submitted to recipient.');
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleAcceptOffer = async (requestId, offerId) => {
    try {
      await api.post(`/requests/${requestId}/offers/${offerId}/accept`);
      showToast('Offer accepted! Reservation created for pickup.');
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleEscalate = async (requestId) => {
    try {
      await api.post(`/requests/${requestId}/escalate-cross-region`);
      showToast('Request escalated for cross-region assistance.');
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
          eyebrow="Demand-Driven Rescue"
          icon="inbox"
          title={user.role === 'RECIPIENT' ? 'NGO Food Requests' : 'Incoming Food Requests'}
          lead={
            user.role === 'RECIPIENT'
              ? 'Publish what your kitchen needs and accept donor offers to create reservations.'
              : 'Browse unmet demand and offer surplus food directly to community kitchens.'
          }
          actions={
            <>
              {user.role !== 'RECIPIENT' && (
                <button
                  className={`fb-btn fb-btn-sm ${crossRegionOnly ? 'fb-btn-primary' : 'fb-btn-outline'}`}
                  onClick={() => setCrossRegionOnly(!crossRegionOnly)}
                >
                  <Icon name="compass" size={15} />
                  {crossRegionOnly ? 'Showing Cross-Region' : 'Cross-Region Escalations'}
                </button>
              )}
              {user.role === 'RECIPIENT' && (
                <button className="fb-btn fb-btn-primary" disabled={!isApproved} onClick={() => setShowForm(!showForm)}>
                  <Icon name={showForm ? 'x' : 'plus'} size={16} />
                  {showForm ? 'Close Form' : 'Request Food'}
                </button>
              )}
            </>
          }
        />

        {showForm && user.role === 'RECIPIENT' && (
          <section className="panel form-panel">
            <div className="panel-head">
              <div>
                <div className="fb-eyebrow">New request</div>
                <h2 className="panel-title">Create Food Request</h2>
              </div>
              <button type="button" className="icon-btn" onClick={() => setShowForm(false)} aria-label="Close form">
                <Icon name="x" size={17} />
              </button>
            </div>
            <form onSubmit={handleCreate} className="form-stack">
              <div className="fb-grid-3">
                <div className="fb-field" style={{ gridColumn: 'span 2' }}>
                  <label className="fb-label">Request Title *</label>
                  <input className="fb-input" required placeholder="e.g., Evening Community Kitchen Meals" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Food Category *</label>
                  <select className="fb-select" value={form.foodCategory} onChange={(e) => setForm({ ...form, foodCategory: e.target.value })}>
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
                  <label className="fb-label">Required Qty *</label>
                  <input type="number" step="0.001" min="0.001" className="fb-input" required value={form.requiredQty} onChange={(e) => setForm({ ...form, requiredQty: e.target.value })} />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Unit *</label>
                  <select className="fb-select" value={form.unit} onChange={(e) => setForm({ ...form, unit: e.target.value })}>
                    <option value="PORTION">PORTION</option>
                    <option value="KG">KG</option>
                    <option value="L">L</option>
                    <option value="PIECE">PIECE</option>
                  </select>
                </div>
                <div className="fb-field">
                  <label className="fb-label">People to Feed</label>
                  <input type="number" min="1" className="fb-input" value={form.peopleCount} onChange={(e) => setForm({ ...form, peopleCount: e.target.value })} />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Needed By *</label>
                  <input type="datetime-local" className="fb-input" required value={form.neededBy} onChange={(e) => setForm({ ...form, neededBy: e.target.value })} />
                </div>
              </div>
              <div className="fb-grid-3">
                <div className="fb-field">
                  <label className="fb-label">Urgency</label>
                  <select className="fb-select" value={form.urgency} onChange={(e) => setForm({ ...form, urgency: e.target.value })}>
                    <option value="LOW">LOW</option>
                    <option value="MEDIUM">MEDIUM</option>
                    <option value="HIGH">HIGH</option>
                    <option value="CRITICAL">CRITICAL</option>
                  </select>
                </div>
                <div className="fb-field">
                  <label className="fb-label">Direct Request to Specific Donor (optional)</label>
                  <select className="fb-select" value={form.targetDonorOrgId} onChange={(e) => setForm({ ...form, targetDonorOrgId: e.target.value })}>
                    <option value="">Open to all donors</option>
                    {donors.map((d) => <option key={d.id} value={d.id}>{d.name} ({d.serviceArea})</option>)}
                  </select>
                </div>
                <div className="fb-field">
                  <label className="fb-label">Area</label>
                  <input className="fb-input" value={form.areaName} onChange={(e) => setForm({ ...form, areaName: e.target.value })} />
                </div>
              </div>
              <label className="checkbox-row attest-box">
                <input type="checkbox" checked={form.crossRegionEnabled} onChange={(e) => setForm({ ...form, crossRegionEnabled: e.target.checked })} />
                Enable cross-region assistance if local donors cannot fulfill
              </label>
              <div className="form-actions">
                <button className="fb-btn fb-btn-outline" type="button" onClick={() => setShowForm(false)}>Cancel</button>
                <button className="fb-btn fb-btn-primary" type="submit">
                  <Icon name="send" size={15} />
                  Publish Request
                </button>
              </div>
            </form>
          </section>
        )}

        {loading ? (
          <div className="stack">
            {[1, 2].map((n) => <div key={n} className="fb-skeleton" style={{ height: 190 }} />)}
          </div>
        ) : requests.length > 0 ? (
          <div className="stack">
            {requests.map((r) => (
              <article key={r.id} className="fb-card request-card">
                <div className="fb-card-body">
                  <div className="event-head">
                    <div className="event-main">
                      <div className="event-badges">
                        <StatusBadge status={r.status} />
                        <StatusBadge status={r.urgency} />
                        {r.crossRegionEnabled && <span className="fb-pill fb-pill-info">Cross-Region</span>}
                        {r.targetDonorOrgName && <span className="fb-pill fb-pill-warning">Direct → {r.targetDonorOrgName}</span>}
                      </div>
                      <h3 className="event-title">{r.title}</h3>
                      <div className="event-meta">
                        <span><Icon name="building" size={14} /> {r.recipientOrgName}</span>
                        <span><Icon name="mapPin" size={14} /> {r.areaName}</span>
                        <span><Icon name="clock" size={14} /> Needed by {new Date(r.neededBy).toLocaleString()}</span>
                      </div>
                    </div>
                    <div className="request-progress">
                      <div className="request-progress-value">{r.remainingQty} {r.unit}</div>
                      <div className="request-progress-label">remaining</div>
                      <div className="progress-track" aria-hidden="true">
                        <div
                          className="progress-fill"
                          style={{ width: `${r.requiredQty > 0 ? Math.min(100, Math.round((r.fulfilledQty / r.requiredQty) * 100)) : 0}%` }}
                        />
                      </div>
                      <div className="request-progress-label">Fulfilled {r.fulfilledQty} of {r.requiredQty} {r.unit}</div>
                    </div>
                  </div>

                  {user.role === 'RECIPIENT' && !r.crossRegionEnabled && r.remainingQty > 0 && (
                    <div className="event-actions">
                      <button className="fb-btn fb-btn-outline fb-btn-sm" onClick={() => handleEscalate(r.id)}>
                        <Icon name="compass" size={15} />
                        Escalate Cross-Region
                      </button>
                    </div>
                  )}

                  {user.role === 'DONOR' && isApproved && r.remainingQty > 0 && (
                    <div className="event-actions offer-row">
                      <input
                        type="number"
                        step="0.001"
                        min="0.001"
                        max={r.remainingQty}
                        className="fb-input offer-qty"
                        placeholder={`Qty (${r.remainingQty})`}
                        value={offerQty[r.id] ?? ''}
                        onChange={(e) => setOfferQty({ ...offerQty, [r.id]: e.target.value })}
                      />
                      <input
                        className="fb-input offer-notes"
                        placeholder="Offer notes (pickup window, packaging)..."
                        value={offerNotes[r.id] ?? ''}
                        onChange={(e) => setOfferNotes({ ...offerNotes, [r.id]: e.target.value })}
                      />
                      <button className="fb-btn fb-btn-primary fb-btn-sm" onClick={() => handleSubmitOffer(r.id, r.remainingQty)}>
                        Offer Food
                      </button>
                    </div>
                  )}

                  {r.offers?.length > 0 && (
                    <div className="offers-block">
                      <div className="offers-heading">Offers ({r.offers.length})</div>
                      <div className="stack-sm">
                        {r.offers.map((o) => (
                          <div key={o.id} className="list-row">
                            <div className="list-row-main">
                              <strong>{o.donorOrgName}</strong> offered <strong>{o.offeredQty} {o.unit}</strong>
                              {o.notes && <span className="list-row-sub"> — {o.notes}</span>}
                            </div>
                            <div className="list-row-side">
                              <StatusBadge status={o.status} />
                              {user.role === 'RECIPIENT' && o.status === 'PENDING' && (
                                <button className="fb-btn fb-btn-primary fb-btn-sm" onClick={() => handleAcceptOffer(r.id, o.id)}>
                                  Accept Offer
                                </button>
                              )}
                            </div>
                          </div>
                        ))}
                      </div>
                    </div>
                  )}
                </div>
              </article>
            ))}
          </div>
        ) : (
          <div className="empty-state">
            <span className="empty-icon"><Icon name="inbox" size={24} /></span>
            <div className="empty-title">No food requests found</div>
            <p className="empty-text">
              {user.role === 'RECIPIENT'
                ? 'Publish a request to let verified donors know what your kitchen needs.'
                : 'There are no matching requests in this view right now.'}
            </p>
          </div>
        )}
      </div>
    </div>
  );
}
