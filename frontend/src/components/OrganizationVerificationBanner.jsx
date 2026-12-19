import React, { useState } from 'react';
import api, { extractErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import Icon from './Icon';

export default function OrganizationVerificationBanner() {
  const { organization, refreshMe } = useAuth();
  const { showToast } = useToast();
  const [open, setOpen] = useState(false);
  const [busy, setBusy] = useState(false);
  const [serviceArea, setServiceArea] = useState(organization?.serviceArea || '');
  const [contact, setContact] = useState(organization?.contact || '');
  const [attested, setAttested] = useState(false);
  const [error, setError] = useState('');

  if (!organization || organization.verificationStatus === 'APPROVED') {
    return null;
  }

  const isPending = organization.verificationStatus === 'PENDING';

  const handleVerify = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      await api.post('/organizations/me/verify', {
        serviceArea,
        contact,
        complianceAttested: attested
      });
      await refreshMe();
      setOpen(false);
      showToast('Organization verification completed. Your account is now active.');
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className={`notice-card${isPending ? ' warning' : ' danger'}`}>
      <div className="notice-card-head">
        <span className="notice-card-icon" aria-hidden="true">
          <Icon name={isPending ? 'shield' : 'alert'} size={20} />
        </span>
        <div className="notice-card-copy">
          <div className="notice-card-title">
            {isPending
              ? `Complete verification for ${organization.name}`
              : `Organization status: ${organization.verificationStatus}`}
          </div>
          <div className="notice-card-text">
            {isPending
              ? 'Confirm your service area, contact details, and food-safety compliance attestation to activate listings and reservations.'
              : 'This organization is currently restricted and cannot publish or reserve food.'}
          </div>
        </div>
        {isPending && (
          <button className="fb-btn fb-btn-primary fb-btn-sm" onClick={() => setOpen(!open)}>
            {open ? 'Close' : 'Verify organization'}
          </button>
        )}
      </div>

      {open && isPending && (
        <form onSubmit={handleVerify} className="notice-card-form">
          {error && <div className="notice error">{error}</div>}
          <div className="fb-grid-2">
            <div className="fb-field">
              <label className="fb-label">Service area *</label>
              <input
                className="fb-input"
                required
                placeholder="e.g., Downtown, Midtown"
                value={serviceArea}
                onChange={(e) => setServiceArea(e.target.value)}
              />
            </div>
            <div className="fb-field">
              <label className="fb-label">Verified contact email / phone *</label>
              <input
                className="fb-input"
                required
                placeholder="e.g., +1-555-0192 or ops@kitchen.org"
                value={contact}
                onChange={(e) => setContact(e.target.value)}
              />
            </div>
          </div>
          <label className="checkbox-row">
            <input
              type="checkbox"
              checked={attested}
              onChange={(e) => setAttested(e.target.checked)}
            />
            <span>
              I confirm that this is a legitimate food business or community organization and agree to provide accurate food-safety disclosures and inspect donations at handover.
            </span>
          </label>
          <div>
            <button className="fb-btn fb-btn-primary fb-btn-sm" type="submit" disabled={busy}>
              {busy ? 'Verifying...' : 'Confirm & activate account'}
            </button>
          </div>
        </form>
      )}
    </div>
  );
}
