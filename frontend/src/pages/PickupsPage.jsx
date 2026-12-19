import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api, { extractErrorMessage } from '../api/client';
import Icon from '../components/Icon';
import PageHeader from '../components/PageHeader';
import StatusBadge from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function PickupsPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [pickups, setPickups] = useState([]);
  const [backupOpps, setBackupOpps] = useState([]);
  const [notes, setNotes] = useState({});
  const [tab, setTab] = useState('ACTIVE');
  const [loading, setLoading] = useState(true);

  const loadPickups = async () => {
    try {
      const requests = [api.get('/pickups')];
      if (user.role === 'VOLUNTEER') {
        requests.push(api.get('/pickups/backup-opportunities'));
      }
      const [pickupsRes, backupRes] = await Promise.all(requests);
      setPickups(pickupsRes.data || []);
      if (backupRes) setBackupOpps(backupRes.data || []);
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadPickups();
  }, []);

  const handleAccept = async (pickupId) => {
    try {
      await api.post(`/pickups/${pickupId}/accept`);
      showToast(`Pickup #${pickupId} acknowledged.`);
      loadPickups();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleConfirmCollection = async (pickupId) => {
    try {
      await api.post(`/pickups/${pickupId}/confirm-collection`, {
        notes: notes[pickupId] || 'Collected at pickup location'
      });
      showToast(`Collection recorded for pickup #${pickupId}.`);
      loadPickups();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleCancelAssignment = async (pickupId) => {
    try {
      await api.post(`/pickups/${pickupId}/cancel-assignment`, {
        reason: notes[pickupId] || 'Volunteer unavailable, requesting backup'
      });
      showToast(`Pickup #${pickupId} released to backup rescue queue.`);
      loadPickups();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleClaimBackup = async (pickupId) => {
    try {
      await api.post(`/pickups/${pickupId}/claim-backup`);
      showToast(`Claimed backup rescue pickup #${pickupId}!`);
      loadPickups();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const activePickups = pickups.filter((p) => p.status === 'PROPOSED' || p.status === 'CONFIRMED');
  const completedPickups = pickups.filter((p) => p.status === 'COLLECTED' || p.status === 'CANCELLED' || p.status === 'NO_SHOW');
  const displayed = tab === 'ACTIVE' ? activePickups : completedPickups;

  return (
    <div className="fb-page">
      <div className="fb-container">
        <PageHeader
          eyebrow={user.role === 'VOLUNTEER' ? 'Volunteer Dispatch' : 'Logistics'}
          icon="truck"
          title={user.role === 'VOLUNTEER' ? 'My Pickup & Delivery Tasks' : 'Pickup Schedule'}
          lead={
            user.role === 'VOLUNTEER'
              ? 'Acknowledge assignments, confirm collections, and capture proof for every rescue.'
              : 'Track scheduled pickups and verify two-party handovers.'
          }
          actions={
            <div className="segmented">
              <button className={`segmented-btn${tab === 'ACTIVE' ? ' active' : ''}`} onClick={() => setTab('ACTIVE')}>
                Active <span className="segmented-count">{activePickups.length}</span>
              </button>
              <button className={`segmented-btn${tab === 'HISTORY' ? ' active' : ''}`} onClick={() => setTab('HISTORY')}>
                Completed <span className="segmented-count">{completedPickups.length}</span>
              </button>
            </div>
          }
        />

        {loading ? (
          <div className="fb-grid-2">
            {[1, 2].map((n) => <div key={n} className="fb-skeleton" style={{ height: 250 }} />)}
          </div>
        ) : displayed.length > 0 ? (
          <div className="fb-grid-2">
            {displayed.map((p) => (
              <article key={p.id} className="fb-card pickup-card">
                <div className="fb-card-body pickup-body">
                  <div className="pickup-head">
                    <span className="pickup-id"><Icon name="truck" size={15} /> Pickup #{p.id}</span>
                    <StatusBadge status={p.status} />
                  </div>
                  <h3 className="pickup-title">{p.listingTitle}</h3>
                  <div className="pickup-route">
                    <span>{p.donorOrgName}</span>
                    <Icon name="arrowRight" size={14} />
                    <span>{p.recipientOrgName}</span>
                  </div>

                  <div className="pickup-facts">
                    <div><span className="fact-icon"><Icon name="package" size={15} /></span><div><small>Quantity</small><strong>{p.requestedQty} {p.unit}</strong></div></div>
                    <div><span className="fact-icon"><Icon name="calendar" size={15} /></span><div><small>Scheduled</small><strong>{p.scheduledAt ? new Date(p.scheduledAt).toLocaleString() : 'Pending'}</strong></div></div>
                    <div><span className="fact-icon"><Icon name="mapPin" size={15} /></span><div><small>Pickup Address</small><strong>{p.pickupAddress} ({p.pickupArea})</strong></div></div>
                    <div><span className="fact-icon"><Icon name="users" size={15} /></span><div><small>Volunteer</small><strong>{p.volunteerName || 'Self-pickup / Optional'}</strong></div></div>
                    {p.verificationStatus && (
                      <div><span className="fact-icon"><Icon name="shield" size={15} /></span><div><small>Handover</small><StatusBadge status={p.verificationStatus} /></div></div>
                    )}
                  </div>

                  <div className="pickup-actions">
                    {user.role === 'VOLUNTEER' && p.status === 'CONFIRMED' && (
                      <>
                        <button className="fb-btn fb-btn-outline fb-btn-sm" onClick={() => handleAccept(p.id)}>
                          Acknowledge
                        </button>
                        <button className="fb-btn fb-btn-danger fb-btn-sm" onClick={() => handleCancelAssignment(p.id)}>
                          Release to Backup
                        </button>
                      </>
                    )}
                    {p.status === 'CONFIRMED' && (
                      <>
                        <input
                          className="fb-input pickup-note"
                          placeholder="Collection note..."
                          value={notes[p.id] || ''}
                          onChange={(e) => setNotes({ ...notes, [p.id]: e.target.value })}
                        />
                        <button className="fb-btn fb-btn-primary fb-btn-sm" onClick={() => handleConfirmCollection(p.id)}>
                          Confirm Collection
                        </button>
                      </>
                    )}
                    {p.status === 'COLLECTED' && (
                      <Link className="fb-btn fb-btn-accent fb-btn-sm" to={`/pickups/${p.id}/verify`}>
                        <Icon name={user.role === 'VOLUNTEER' ? 'upload' : 'shield'} size={14} />
                        {user.role === 'VOLUNTEER' ? 'Upload Proof' : 'Verify Handover'}
                      </Link>
                    )}
                  </div>
                </div>
              </article>
            ))}
          </div>
        ) : (
          <div className="empty-state">
            <span className="empty-icon"><Icon name="truck" size={24} /></span>
            <div className="empty-title">No {tab === 'ACTIVE' ? 'active' : 'completed'} pickup tasks</div>
            <p className="empty-text">
              {tab === 'ACTIVE'
                ? 'When a reservation confirms a pickup slot, assigned tasks will show up here.'
                : 'Collected and cancelled pickups will be archived here.'}
            </p>
          </div>
        )}

        {user.role === 'VOLUNTEER' && (
          <>
            <div className="section-bar">
              <div>
                <div className="fb-eyebrow">Backup Volunteer Rescue</div>
                <h2 className="section-h2">Open Backup Opportunities ({backupOpps.length})</h2>
              </div>
            </div>
            {backupOpps.length > 0 ? (
              <div className="fb-grid-2">
                {backupOpps.map((b) => (
                  <article key={b.id} className="fb-card pickup-card backup-card">
                    <div className="fb-card-body pickup-body">
                      <div className="pickup-head">
                        <span className="pickup-id backup"><Icon name="alert" size={15} /> Backup Pickup #{b.id}</span>
                        <StatusBadge status={b.status} />
                      </div>
                      <h3 className="pickup-title">{b.listingTitle}</h3>
                      <div className="pickup-route">
                        <span>{b.donorOrgName}</span>
                        <Icon name="arrowRight" size={14} />
                        <span>{b.recipientOrgName}</span>
                      </div>
                      <div className="pickup-facts compact">
                        <div><span className="fact-icon"><Icon name="package" size={15} /></span><div><small>Qty</small><strong>{b.requestedQty} {b.unit}</strong></div></div>
                        <div><span className="fact-icon"><Icon name="mapPin" size={15} /></span><div><small>Area</small><strong>{b.pickupArea}</strong></div></div>
                        <div><span className="fact-icon"><Icon name="calendar" size={15} /></span><div><small>Scheduled</small><strong>{b.scheduledAt ? new Date(b.scheduledAt).toLocaleString() : 'ASAP'}</strong></div></div>
                      </div>
                      <div className="pickup-actions">
                        <button className="fb-btn fb-btn-primary fb-btn-sm" onClick={() => handleClaimBackup(b.id)}>
                          Claim Backup Rescue
                        </button>
                      </div>
                    </div>
                  </article>
                ))}
              </div>
            ) : (
              <div className="empty-mini">No urgent backup rescue pickups awaiting assignment right now.</div>
            )}
          </>
        )}
      </div>
    </div>
  );
}
