import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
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

const CATEGORIES = ['MARRIAGE', 'BIRTHDAY', 'CORPORATE', 'COLLEGE', 'RELIGIOUS', 'COMMUNITY', 'CATERING', 'OTHER'];

export default function EventsPage() {
  const { user, organization } = useAuth();
  const { showToast } = useToast();
  const [events, setEvents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showForm, setShowForm] = useState(false);
  const [confirmQty, setConfirmQty] = useState({});
  const [publishModal, setPublishModal] = useState(null);
  const [safetyForm, setSafetyForm] = useState({
    preparedAt: toLocalInput(new Date(Date.now() - 3600000)),
    expiryAt: toLocalInput(new Date(Date.now() + 6 * 3600000)),
    storageNotes: 'Hot chafing containers above 60C',
    allergenStatus: 'NONE_DECLARED',
    allergensText: '',
    attestationAccepted: false
  });

  const [form, setForm] = useState({
    eventName: '',
    category: 'MARRIAGE',
    venueName: '',
    areaName: organization?.serviceArea || 'Downtown',
    address: '',
    startTime: toLocalInput(new Date(Date.now() + 2 * 3600000)),
    endTime: toLocalInput(new Date(Date.now() + 6 * 3600000)),
    expectedGuests: '250',
    preparedQty: '300',
    unit: 'PORTION',
    foodCategories: 'Prepared Meals',
    storageFacilities: 'Hot-holding & refrigerated trays',
    contactInfo: '',
    contactDisclosureAuthorized: true
  });

  const loadEvents = async () => {
    try {
      const res = await api.get('/events');
      setEvents(res.data || []);
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadEvents();
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await api.post('/events', {
        ...form,
        startTime: new Date(form.startTime).toISOString(),
        endTime: new Date(form.endTime).toISOString(),
        expectedSurplusTime: new Date(form.endTime).toISOString(),
        expectedGuests: Number(form.expectedGuests),
        preparedQty: Number(form.preparedQty)
      });
      showToast('Event registered with tentative surplus estimate.');
      setShowForm(false);
      setForm({ ...form, eventName: '', venueName: '', address: '' });
      loadEvents();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleConfirmSurplus = async (ev) => {
    const qty = Number(confirmQty[ev.id] || ev.estimatedSurplusQty);
    try {
      await api.post(`/events/${ev.id}/confirm-surplus`, { confirmedSurplusQty: qty });
      showToast(`Confirmed ${qty} ${ev.unit} actual surplus for "${ev.eventName}".`);
      loadEvents();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handlePublishListing = async (e) => {
    e.preventDefault();
    if (!publishModal) return;
    try {
      await api.post(`/events/${publishModal.id}/publish-listing`, {
        title: `${publishModal.eventName} Surplus`,
        foodCategory: publishModal.foodCategories.split(',')[0].trim() || 'Prepared Meals',
        preparedAt: new Date(safetyForm.preparedAt).toISOString(),
        expiryAt: new Date(safetyForm.expiryAt).toISOString(),
        storageNotes: safetyForm.storageNotes,
        allergenStatus: safetyForm.allergenStatus,
        allergens: safetyForm.allergenStatus === 'DECLARED'
          ? safetyForm.allergensText.split(',').map((s) => s.trim()).filter(Boolean)
          : [],
        attestationAccepted: safetyForm.attestationAccepted
      });
      showToast('Event surplus published as a live food listing.');
      setPublishModal(null);
      loadEvents();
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
          eyebrow="Advance Rescue Planning"
          icon="calendar"
          title="Event Food Rescue"
          lead="Register upcoming events with tentative surplus estimates, confirm actual surplus, then publish a safety-attested listing."
          actions={
            user.role === 'DONOR' && (
              <button className="fb-btn fb-btn-primary" disabled={!isApproved} onClick={() => setShowForm(!showForm)}>
                <Icon name={showForm ? 'x' : 'plus'} size={16} />
                {showForm ? 'Close Form' : 'Register Event'}
              </button>
            )
          }
        />

        {showForm && user.role === 'DONOR' && (
          <section className="panel form-panel">
            <div className="panel-head">
              <div>
                <div className="fb-eyebrow">New event</div>
                <h2 className="panel-title">Register Upcoming / Ongoing Event</h2>
              </div>
              <button type="button" className="icon-btn" onClick={() => setShowForm(false)} aria-label="Close form">
                <Icon name="x" size={17} />
              </button>
            </div>
            <form onSubmit={handleCreate} className="form-stack">
              <div className="fb-grid-3">
                <div className="fb-field" style={{ gridColumn: 'span 2' }}>
                  <label className="fb-label">Event Name *</label>
                  <input className="fb-input" required placeholder="e.g., Grand Wedding Reception" value={form.eventName} onChange={(e) => setForm({ ...form, eventName: e.target.value })} />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Category *</label>
                  <select className="fb-select" value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })}>
                    {CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
                  </select>
                </div>
              </div>

              <div className="fb-grid-3">
                <div className="fb-field">
                  <label className="fb-label">Venue Name *</label>
                  <input className="fb-input" required value={form.venueName} onChange={(e) => setForm({ ...form, venueName: e.target.value })} />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Area *</label>
                  <input className="fb-input" required value={form.areaName} onChange={(e) => setForm({ ...form, areaName: e.target.value })} />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Venue Address *</label>
                  <input className="fb-input" required value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} />
                </div>
              </div>

              <div className="fb-grid-4">
                <div className="fb-field">
                  <label className="fb-label">Start Time *</label>
                  <input type="datetime-local" className="fb-input" required value={form.startTime} onChange={(e) => setForm({ ...form, startTime: e.target.value })} />
                </div>
                <div className="fb-field">
                  <label className="fb-label">End / Surplus Time *</label>
                  <input type="datetime-local" className="fb-input" required value={form.endTime} onChange={(e) => setForm({ ...form, endTime: e.target.value })} />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Expected Guests *</label>
                  <input type="number" min="1" className="fb-input" required value={form.expectedGuests} onChange={(e) => setForm({ ...form, expectedGuests: e.target.value })} />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Prepared Food Qty ({form.unit}) *</label>
                  <input type="number" step="0.001" min="0.001" className="fb-input" required value={form.preparedQty} onChange={(e) => setForm({ ...form, preparedQty: e.target.value })} />
                </div>
              </div>

              <div className="fb-grid-3">
                <div className="fb-field">
                  <label className="fb-label">Food Categories</label>
                  <input className="fb-input" value={form.foodCategories} onChange={(e) => setForm({ ...form, foodCategories: e.target.value })} />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Storage Facilities</label>
                  <input className="fb-input" value={form.storageFacilities} onChange={(e) => setForm({ ...form, storageFacilities: e.target.value })} />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Organizer Contact</label>
                  <input className="fb-input" value={form.contactInfo} onChange={(e) => setForm({ ...form, contactInfo: e.target.value })} />
                </div>
              </div>
              <div className="form-actions">
                <button className="fb-btn fb-btn-outline" type="button" onClick={() => setShowForm(false)}>Cancel</button>
                <button className="fb-btn fb-btn-primary" type="submit">
                  <Icon name="calendar" size={15} />
                  Register Event
                </button>
              </div>
            </form>
          </section>
        )}

        {loading ? (
          <div className="stack">
            {[1, 2].map((n) => <div key={n} className="fb-skeleton" style={{ height: 190 }} />)}
          </div>
        ) : events.length > 0 ? (
          <div className="stack">
            {events.map((ev) => (
              <article key={ev.id} className="fb-card event-card">
                <div className="fb-card-body">
                  <div className="event-head">
                    <div className="event-main">
                      <div className="event-badges">
                        <StatusBadge status={ev.status} />
                        <span className="fb-pill fb-pill-neutral">{ev.category}</span>
                      </div>
                      <h3 className="event-title">{ev.eventName}</h3>
                      <div className="event-meta">
                        <span><Icon name="mapPin" size={14} /> {ev.venueName} ({ev.areaName})</span>
                        <span><Icon name="clock" size={14} /> Surplus expected: {new Date(ev.expectedSurplusTime).toLocaleString()}</span>
                      </div>
                    </div>

                    <div className="event-surplus">
                      <div className="surplus-line">
                        <span>Estimated Surplus (Tentative)</span>
                        <strong>{ev.estimatedSurplusQty} {ev.unit}</strong>
                      </div>
                      {ev.confirmedSurplusQty != null && (
                        <div className="surplus-confirmed">
                          <Icon name="check" size={15} />
                          Confirmed Surplus: {ev.confirmedSurplusQty} {ev.unit}
                        </div>
                      )}
                    </div>
                  </div>

                  <div className="event-reach">
                    <span><Icon name="users" size={14} /> Tentative open recipients/kitchens: <strong>{ev.tentativeRecipients?.length || 0}</strong></span>
                    <span><Icon name="truck" size={14} /> Tentative volunteers: <strong>{ev.tentativeVolunteers?.length || 0}</strong></span>
                  </div>

                  {user.role === 'DONOR' && (ev.status === 'UPCOMING' || ev.status === 'ONGOING') && (
                    <div className="event-actions">
                      <input
                        type="number"
                        step="0.001"
                        min="0.001"
                        className="fb-input event-qty-input"
                        placeholder={`Actual (${ev.estimatedSurplusQty})`}
                        value={confirmQty[ev.id] ?? ''}
                        onChange={(e) => setConfirmQty({ ...confirmQty, [ev.id]: e.target.value })}
                      />
                      <button className="fb-btn fb-btn-primary fb-btn-sm" onClick={() => handleConfirmSurplus(ev)}>
                        Confirm Actual Surplus
                      </button>
                    </div>
                  )}

                  {user.role === 'DONOR' && ev.status === 'SURPLUS_CONFIRMED' && !ev.linkedListingId && (
                    <div className="event-actions">
                      <button className="fb-btn fb-btn-accent fb-btn-sm" onClick={() => setPublishModal(ev)}>
                        <Icon name="shield" size={15} />
                        Provide Safety Details &amp; Publish Listing
                      </button>
                    </div>
                  )}

                  {ev.linkedListingId && (
                    <div className="event-actions">
                      <Link className="fb-btn fb-btn-outline fb-btn-sm" to={`/listings/${ev.linkedListingId}`}>
                        View Linked Food Listing #{ev.linkedListingId}
                        <Icon name="arrowRight" size={14} />
                      </Link>
                    </div>
                  )}
                </div>
              </article>
            ))}
          </div>
        ) : (
          <div className="empty-state">
            <span className="empty-icon"><Icon name="calendar" size={24} /></span>
            <div className="empty-title">No events registered yet</div>
            <p className="empty-text">Register an upcoming event to forecast surplus and prepare a rescue plan ahead of time.</p>
          </div>
        )}
      </div>

      {publishModal && (
        <div className="fb-modal-backdrop" role="dialog" aria-modal="true">
          <div className="fb-modal" style={{ maxWidth: 540 }}>
            <div className="panel-head" style={{ marginBottom: '0.9rem' }}>
              <div>
                <div className="fb-eyebrow">Safety attestation</div>
                <h3 className="panel-title">Publish Event Surplus</h3>
                <div className="panel-note" style={{ margin: '0.25rem 0 0' }}>{publishModal.eventName}</div>
              </div>
              <button type="button" className="icon-btn" onClick={() => setPublishModal(null)} aria-label="Close">
                <Icon name="x" size={17} />
              </button>
            </div>
            <form onSubmit={handlePublishListing} className="form-stack">
              <div className="fb-grid-2" style={{ gap: '0.65rem' }}>
                <div className="fb-field">
                  <label className="fb-label">Prepared Time *</label>
                  <input type="datetime-local" className="fb-input" required value={safetyForm.preparedAt} onChange={(e) => setSafetyForm({ ...safetyForm, preparedAt: e.target.value })} />
                </div>
                <div className="fb-field">
                  <label className="fb-label">Pickup Deadline *</label>
                  <input type="datetime-local" className="fb-input" required value={safetyForm.expiryAt} onChange={(e) => setSafetyForm({ ...safetyForm, expiryAt: e.target.value })} />
                </div>
              </div>
              <div className="fb-field">
                <label className="fb-label">Storage Notes *</label>
                <input className="fb-input" required value={safetyForm.storageNotes} onChange={(e) => setSafetyForm({ ...safetyForm, storageNotes: e.target.value })} />
              </div>
              <div className="fb-field">
                <label className="fb-label">Allergen Status *</label>
                <select className="fb-select" value={safetyForm.allergenStatus} onChange={(e) => setSafetyForm({ ...safetyForm, allergenStatus: e.target.value })}>
                  <option value="NONE_DECLARED">None Declared</option>
                  <option value="DECLARED">Declared</option>
                  <option value="UNKNOWN">Unknown</option>
                </select>
              </div>
              {safetyForm.allergenStatus === 'DECLARED' && (
                <input className="fb-input" required placeholder="Allergens (comma-separated)" value={safetyForm.allergensText} onChange={(e) => setSafetyForm({ ...safetyForm, allergensText: e.target.value })} />
              )}
              <label className="checkbox-row">
                <input type="checkbox" checked={safetyForm.attestationAccepted} onChange={(e) => setSafetyForm({ ...safetyForm, attestationAccepted: e.target.checked })} />
                I attest that food safety details are accurate and recipients inspect food at collection.
              </label>
              <div className="modal-actions">
                <button type="button" className="fb-btn fb-btn-outline fb-btn-sm" onClick={() => setPublishModal(null)}>Cancel</button>
                <button type="submit" className="fb-btn fb-btn-primary fb-btn-sm">Publish Listing</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
