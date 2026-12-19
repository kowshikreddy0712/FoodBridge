import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import api, { extractErrorMessage } from '../api/client';
import Icon from '../components/Icon';
import PageHeader from '../components/PageHeader';
import StatusBadge from '../components/StatusBadge';
import { useToast } from '../context/ToastContext';

export default function FoodPassportPage() {
  const { reference } = useParams();
  const { showToast } = useToast();
  const [passport, setPassport] = useState(null);
  const [qrUrl, setQrUrl] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const load = async () => {
      try {
        const [passportRes, qrRes] = await Promise.all([
          api.get(`/food-passports/${reference}`),
          api.get(`/food-passports/${reference}/qr`, { responseType: 'text' })
        ]);
        setPassport(passportRes.data);
        setQrUrl(`data:image/svg+xml;charset=utf-8,${encodeURIComponent(qrRes.data)}`);
      } catch (err) {
        showToast(extractErrorMessage(err), 'error');
      } finally {
        setLoading(false);
      }
    };
    load();
  }, [reference]);

  if (loading) {
    return (
      <div className="fb-page">
        <div className="fb-container">
          <div className="skeleton-stack">
            <div className="fb-skeleton" style={{ height: 26, width: 160 }} />
            <div className="fb-skeleton" style={{ height: 360 }} />
          </div>
        </div>
      </div>
    );
  }

  if (!passport) {
    return (
      <div className="fb-page">
        <div className="fb-container">
          <div className="empty-state">
            <span className="empty-icon"><Icon name="qr" size={24} /></span>
            <div className="empty-title">Food Passport not found or unavailable</div>
            <p className="empty-text">Check the reference link or return to your pickups to open a valid passport.</p>
            <Link className="fb-btn fb-btn-primary fb-btn-sm" to="/pickups">Back to Pickups</Link>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="fb-page">
      <div className="fb-container">
        <PageHeader
          eyebrow="Digital Food Passport"
          icon="qr"
          title={passport.foodName}
          lead={`Ref: ${passport.donationRef} · Source: ${passport.originalSourceName}${passport.approximateArea ? ` (${passport.approximateArea})` : ''}`}
          actions={
            <Link className="fb-btn fb-btn-outline fb-btn-sm" to="/pickups">
              <Icon name="arrowLeft" size={15} />
              Back to Pickups
            </Link>
          }
        />

        <div className="notice warning" style={{ marginBottom: '1.5rem' }}>
          <Icon name="info" size={16} />
          <span><strong>Traceability Notice:</strong> {passport.disclaimer}</span>
        </div>

        <div className="fb-grid-2" style={{ alignItems: 'start' }}>
          <section className="fb-card">
            <div className="fb-card-body">
              <div className="panel-head" style={{ marginBottom: '1rem' }}>
                <h2 className="panel-title">Passport Overview</h2>
                <div style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
                  <StatusBadge status={passport.collectionStatus} />
                  <StatusBadge status={passport.verificationStatus} />
                </div>
              </div>

              <div className="passport-top">
                {qrUrl && (
                  <div className="passport-qr">
                    <img src={qrUrl} alt={`QR for ${passport.donationRef}`} />
                  </div>
                )}
                <dl className="passport-facts">
                  <div><dt>Category</dt><dd>{passport.category}</dd></div>
                  <div><dt>Quantity</dt><dd>{passport.quantity} {passport.unit}</dd></div>
                  <div><dt>Prepared At</dt><dd>{passport.preparedAt ? new Date(passport.preparedAt).toLocaleString() : '—'}</dd></div>
                  <div><dt>Safe Deadline</dt><dd>{passport.applicableDeadline ? new Date(passport.applicableDeadline).toLocaleString() : '—'}</dd></div>
                  <div><dt>Storage</dt><dd>{passport.storageRequirements || 'Standard safe handling'}</dd></div>
                  <div>
                    <dt>Allergens</dt>
                    <dd>
                      {passport.allergens && passport.allergens.length > 0
                        ? passport.allergens.join(', ')
                        : (passport.allergenStatus || '').replaceAll('_', ' ')}
                    </dd>
                  </div>
                </dl>
              </div>

              <div className="passport-id">
                <span>Opaque Passport ID</span>
                <code>{passport.reference}</code>
              </div>
            </div>
          </section>

          <div className="stack">
            <section className="fb-card">
              <div className="fb-card-body">
                <h2 className="panel-title" style={{ marginBottom: '0.95rem' }}>Custody Timeline</h2>
                {passport.custodyHistory && passport.custodyHistory.length > 0 ? (
                  <div className="custody-list">
                    {passport.custodyHistory.map((step, idx) => (
                      <div key={idx} className="custody-item">
                        <span className="custody-dot" aria-hidden="true" />
                        <div className="custody-copy">
                          <div className="custody-head">
                            <span>{step.event.replaceAll('_', ' ')}</span>
                            <span className="custody-time">
                              {step.timestamp ? new Date(step.timestamp).toLocaleString() : ''}
                            </span>
                          </div>
                          <div className="custody-actor">{step.actor}</div>
                          <div className="custody-detail">{step.detail}</div>
                        </div>
                      </div>
                    ))}
                  </div>
                ) : (
                  <div className="empty-mini">No custody events recorded yet.</div>
                )}
              </div>
            </section>

            {passport.inspections && passport.inspections.length > 0 && (
              <section className="fb-card">
                <div className="fb-card-body">
                  <h2 className="panel-title" style={{ marginBottom: '0.95rem' }}>Inspection Records</h2>
                  <div className="stack-sm">
                    {passport.inspections.map((insp, idx) => (
                      <div key={idx} className="list-row" style={{ flexDirection: 'column', alignItems: 'stretch' }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '0.5rem', flexWrap: 'wrap' }}>
                          <StatusBadge status={insp.outcome} />
                          <span style={{ color: 'var(--fb-text-muted)', fontSize: '0.78rem' }}>
                            {insp.inspectedAt ? new Date(insp.inspectedAt).toLocaleString() : ''}
                          </span>
                        </div>
                        <div style={{ fontSize: '0.85rem' }}>
                          Accepted: <strong>{insp.acceptedQty}</strong> · Rejected: <strong>{insp.rejectedQty}</strong>
                          {insp.temperatureC != null ? ` · Temp: ${insp.temperatureC}°C` : ''}
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              </section>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
