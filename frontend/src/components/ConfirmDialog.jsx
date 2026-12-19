import React, { useEffect } from 'react';
import Icon from './Icon';

export default function ConfirmDialog({
  open,
  title,
  message,
  confirmLabel = 'Confirm',
  danger = false,
  onConfirm,
  onCancel
}) {
  useEffect(() => {
    if (!open) return undefined;
    const onKey = (e) => {
      if (e.key === 'Escape') onCancel?.();
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [open, onCancel]);

  if (!open) return null;

  return (
    <div
      className="fb-modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="confirm-dialog-title"
      onMouseDown={(e) => {
        if (e.target === e.currentTarget) onCancel?.();
      }}
    >
      <div className="fb-modal confirm-modal">
        <div className={`modal-icon${danger ? ' danger' : ''}`} aria-hidden="true">
          <Icon name={danger ? 'alert' : 'info'} size={20} />
        </div>
        <h3 id="confirm-dialog-title" className="modal-title">{title}</h3>
        <p className="modal-message">{message}</p>
        <div className="modal-actions">
          <button type="button" className="fb-btn fb-btn-outline fb-btn-sm" onClick={onCancel}>
            Cancel
          </button>
          <button
            type="button"
            className={`fb-btn fb-btn-sm ${danger ? 'fb-btn-danger-solid' : 'fb-btn-primary'}`}
            onClick={onConfirm}
          >
            {confirmLabel}
          </button>
        </div>
      </div>
    </div>
  );
}
