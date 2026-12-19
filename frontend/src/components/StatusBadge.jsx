import React from 'react';

const CLASS_MAP = {
  AVAILABLE: 'fb-pill-success',
  APPROVED: 'fb-pill-success',
  VERIFIED: 'fb-pill-success',
  MATCHED: 'fb-pill-success',
  CONFIRMED: 'fb-pill-info',
  PICKUP_CONFIRMED: 'fb-pill-info',
  RESERVED: 'fb-pill-info',
  PROPOSED: 'fb-pill-info',
  COLLECTED: 'fb-pill-warning',
  PENDING: 'fb-pill-warning',
  AWAITING_BOTH: 'fb-pill-warning',
  AWAITING_DONOR: 'fb-pill-warning',
  AWAITING_RECIPIENT: 'fb-pill-warning',
  HIGH: 'fb-pill-warning',
  MEDIUM: 'fb-pill-info',
  CRITICAL: 'fb-pill-danger',
  DISPUTED: 'fb-pill-danger',
  MISMATCHED: 'fb-pill-danger',
  REJECTED: 'fb-pill-danger',
  SUSPENDED: 'fb-pill-danger',
  DRAFT: 'fb-pill-neutral',
  NORMAL: 'fb-pill-neutral',
  EXPIRED: 'fb-pill-neutral',
  CANCELLED: 'fb-pill-neutral'
};

export default function StatusBadge({ status }) {
  if (!status) return null;
  const cls = CLASS_MAP[status] || 'fb-pill-neutral';
  return (
    <span className={`fb-pill ${cls}`}>
      <span className="fb-pill-dot" aria-hidden="true" />
      {String(status).replaceAll('_', ' ')}
    </span>
  );
}
