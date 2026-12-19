import React, { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import api, { extractErrorMessage } from '../api/client';
import Icon from '../components/Icon';
import PageHeader from '../components/PageHeader';
import StatusBadge from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function HandoverVerificationPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const { showToast } = useToast();
  const [verification, setVerification] = useState(null);
  const [pickup, setPickup] = useState(null);
  const [confirmedQty, setConfirmedQty] = useState('');
  const [confirmationCode, setConfirmationCode] = useState('');
  const [discrepancyNote, setDiscrepancyNote] = useState('');
  const [file, setFile] = useState(null);
  const [loading, setLoading] = useState(true);

  const loadData = async () => {
    try {
      const pRes = await api.get(`/pickups/${id}`);
      setPickup(pRes.data);
      if (pRes.data.status === 'COLLECTED') {
        const vRes = await api.get(`/pickups/${id}/verification`);
        setVerification(vRes.data);
        setConfirmedQty((prev) => prev || String(vRes.data.requestedQty));
      }
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [id]);

  const handleVerify = async (e) => {
    e.preventDefault();
    try {
      const res = await api.post(`/pickups/${id}/verify`, {
        confirmedQty: Number(confirmedQty),
        confirmationCode: user.role === 'DONOR' ? confirmationCode : null,
        discrepancyNote: discrepancyNote || null
      });
      setVerification(res.data);
      showToast(`Verification updated: ${res.data.verificationStatus}`);
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleUpload = async (e) => {
    e.preventDefault();
    if (!file) return;
    const formData = new FormData();
    formData.append('file', file);
    try {
      await api.post(`/pickups/${id}/evidence`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
      });
      showToast('Handover proof uploaded.');
      setFile(null);
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  return (
    <div className="fb-page">
      <div className="fb-container">
        <PageHeader
          eyebrow="Two-Party Audit"
          icon="shield"
          title={`Handover Verification — Pickup #${id}`}
          lead="Both donor and recipient confirm quantities. Only matched handovers count toward verified impact."
          actions={verification && <StatusBadge status={verification.verificationStatus} />}
        />

        {loading ? (
          <div className="fb-grid-2">
            <div className="fb-skeleton" style={{ height: 340 }} />
            <div className="fb-skeleton" style={{ height: 340 }} />
          </div>
        ) : pickup ? (
          <div className="fb-grid-2" style={{ alignItems: 'start' }}>
            <section className="fb-card">
              <div className="fb-card-body">
                <div className="panel-head" style={{ marginBottom: '0.75rem' }}>
                  <h2 className="panel-title">Quantity Confirmation</h2>
                  <span className="fb-pill fb-pill-neutral">Pickup #{pickup.id}</span>
                </div>
                <div className="reservation-meta" style={{ marginBottom: '1.1rem' }}>
                  <strong>{pickup.listingTitle}</strong> · Reserved: <strong>{pickup.requestedQty} {pickup.unit}</strong>
                </div>

                {verification && (
                  <div className="confirm-pair">
                    <div className="confirm-tile">
                      <span className="confirm-label"><Icon name="leaf" size={14} /> Donor Confirmed</span>
                      <span className="confirm-value">{verification.donorConfirmedQty ?? 'Pending'}</span>
                    </div>
                    <div className="confirm-tile">
                      <span className="confirm-label"><Icon name="utensils" size={14} /> Recipient Confirmed</span>
                      <span className="confirm-value">{verification.recipientConfirmedQty ?? 'Pending'}</span>
                    </div>
                  </div>
                )}

                {verification?.discrepancyNote && (
                  <div className="notice warning" style={{ marginBottom: '1rem' }}>
                    <Icon name="alert" size={16} />
                    <span><strong>Discrepancy Note:</strong> {verification.discrepancyNote}</span>
                  </div>
                )}

                {(user.role === 'DONOR' || user.role === 'RECIPIENT') &&
                  verification?.verificationStatus !== 'MATCHED' && (
                  <form onSubmit={handleVerify} className="form-stack">
                    <div className="fb-field">
                      <label className="fb-label">Confirmed Quantity ({pickup.unit}) *</label>
                      <input
                        type="number"
                        step="0.001"
                        min="0"
                        className="fb-input"
                        required
                        value={confirmedQty}
                        onChange={(e) => setConfirmedQty(e.target.value)}
                      />
                    </div>
                    {user.role === 'DONOR' && (
                      <div className="fb-field">
                        <label className="fb-label">Recipient Confirmation Code *</label>
                        <input
                          className="fb-input"
                          required
                          placeholder="6-character code from recipient"
                          value={confirmationCode}
                          onChange={(e) => setConfirmationCode(e.target.value)}
                        />
                      </div>
                    )}
                    <div className="fb-field">
                      <label className="fb-label">Discrepancy Note (required if quantities differ)</label>
                      <textarea
                        className="fb-textarea"
                        rows="2"
                        value={discrepancyNote}
                        onChange={(e) => setDiscrepancyNote(e.target.value)}
                      />
                    </div>
                    <button className="fb-btn fb-btn-primary" type="submit">
                      <Icon name="check" size={16} />
                      Submit {user.role === 'DONOR' ? 'Donor' : 'Recipient'} Confirmation
                    </button>
                  </form>
                )}
              </div>
            </section>

            <section className="fb-card">
              <div className="fb-card-body">
                <div className="panel-head" style={{ marginBottom: '0.75rem' }}>
                  <h2 className="panel-title">Handover Proof Evidence</h2>
                  <span className="fb-pill fb-pill-info">{(verification?.evidence || []).length} files</span>
                </div>
                <form onSubmit={handleUpload} className="upload-row">
                  <input
                    type="file"
                    className="fb-input"
                    accept="image/jpeg,image/png,image/webp,application/pdf"
                    onChange={(e) => setFile(e.target.files?.[0] || null)}
                  />
                  <button className="fb-btn fb-btn-primary fb-btn-sm" type="submit" disabled={!file}>
                    <Icon name="upload" size={15} />
                    Upload Proof
                  </button>
                </form>
                <div className="panel-footnote" style={{ marginTop: 0, marginBottom: '1rem' }}>
                  JPEG, PNG, WEBP, or PDF up to 5 MB.
                </div>

                <div className="stack-sm">
                  {(verification?.evidence || []).map((ev) => (
                    <div key={ev.id} className="evidence-row">
                      <span className="evidence-icon"><Icon name="package" size={17} /></span>
                      <div className="evidence-copy">
                        <div className="evidence-title">{ev.mediaType}</div>
                        <div className="evidence-sub">
                          {(ev.originalSize / 1024).toFixed(1)} KB · {new Date(ev.createdAt).toLocaleString()}
                        </div>
                      </div>
                      <span className="fb-pill fb-pill-neutral">SHA256: {ev.sha256.slice(0, 8)}</span>
                    </div>
                  ))}
                  {(!verification?.evidence || verification.evidence.length === 0) && (
                    <div className="empty-mini">No evidence uploaded yet.</div>
                  )}
                </div>
              </div>
            </section>
          </div>
        ) : null}
      </div>
    </div>
  );
}
