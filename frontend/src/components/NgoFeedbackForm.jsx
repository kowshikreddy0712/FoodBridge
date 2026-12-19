import React, { useEffect, useState } from 'react';
import { extractErrorMessage } from '../api/client';
import {
  deleteFeedback,
  fetchMyFeedback,
  submitFeedback,
  updateFeedback
} from '../api/feedbackApi';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import ConfirmDialog from './ConfirmDialog';
import FeedbackStars from './FeedbackStars';
import Icon from './Icon';

const MAX_LENGTH = 300;

export default function NgoFeedbackForm() {
  const { organization } = useAuth();
  const { showToast } = useToast();
  const [existing, setExisting] = useState(null);
  const [loading, setLoading] = useState(true);
  const [rating, setRating] = useState(0);
  const [feedback, setFeedback] = useState('');
  const [publicConsent, setPublicConsent] = useState(false);
  const [saving, setSaving] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [confirmDelete, setConfirmDelete] = useState(false);

  const isApproved = organization?.verificationStatus === 'APPROVED';

  useEffect(() => {
    if (!isApproved) {
      setLoading(false);
      return;
    }
    let cancelled = false;
    setLoading(true);
    fetchMyFeedback()
      .then((data) => {
        if (cancelled) return;
        if (data) {
          setExisting(data);
          setRating(data.rating || 0);
          setFeedback(data.feedback || '');
          setPublicConsent(Boolean(data.publicConsent));
        }
      })
      .catch((err) => {
        if (cancelled) return;
        setError(extractErrorMessage(err));
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => { cancelled = true; };
  }, [isApproved]);

  const resetToBlank = () => {
    setExisting(null);
    setRating(0);
    setFeedback('');
    setPublicConsent(false);
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError('');
    setSuccess('');

    const trimmed = feedback.trim();
    if (!Number.isInteger(rating) || rating < 1 || rating > 5) {
      setError('Please select a star rating from 1 to 5.');
      return;
    }
    if (trimmed.length < 1) {
      setError('Please share a short message about your experience.');
      return;
    }
    if (trimmed.length > MAX_LENGTH) {
      setError(`Feedback must be ${MAX_LENGTH} characters or fewer.`);
      return;
    }

    setSaving(true);
    try {
      const payload = { rating, feedback: trimmed, publicConsent: Boolean(publicConsent) };
      const saved = existing ? await updateFeedback(payload) : await submitFeedback(payload);
      setExisting(saved);
      setRating(saved.rating);
      setFeedback(saved.feedback);
      setPublicConsent(Boolean(saved.publicConsent));
      const message = existing
        ? 'Your feedback has been updated.'
        : 'Thank you! Your feedback has been submitted.';
      setSuccess(message);
      showToast(message, 'success');
    } catch (err) {
      const message = extractErrorMessage(err);
      setError(message);
      showToast(message, 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    setDeleting(true);
    setError('');
    setSuccess('');
    try {
      await deleteFeedback();
      setConfirmDelete(false);
      resetToBlank();
      setSuccess('Your feedback has been removed.');
      showToast('Feedback removed.', 'success');
    } catch (err) {
      const message = extractErrorMessage(err);
      setError(message);
      showToast(message, 'error');
    } finally {
      setDeleting(false);
    }
  };

  const counterClass = feedback.length > MAX_LENGTH
    ? ' is-over'
    : feedback.length >= MAX_LENGTH - 30
      ? ' is-near'
      : '';

  return (
    <section className="panel feedback-panel" aria-labelledby="ngo-feedback-heading">
      <div className="panel-head">
        <div>
          <div className="fb-eyebrow">NGO Feedback</div>
          <h2 id="ngo-feedback-heading" className="panel-title">Share Feedback</h2>
          <p className="panel-note">
            Tell us how FoodBridge is working for your kitchen. You can edit or remove your feedback at any time.
          </p>
        </div>
        {existing && (
          <span className={`fb-pill ${existing.publicConsent ? 'fb-pill-success' : 'fb-pill-neutral'}`}>
            <Icon name={existing.publicConsent ? 'sparkles' : 'lock'} size={13} />
            {existing.publicConsent ? 'Visible on homepage' : 'Private feedback'}
          </span>
        )}
      </div>

      {loading ? (
        <div className="stack-sm" aria-busy="true" aria-label="Loading your feedback">
          <div className="fb-skeleton" style={{ height: 44, width: '60%' }} />
          <div className="fb-skeleton" style={{ height: 104 }} />
          <div className="fb-skeleton" style={{ height: 38, width: '45%' }} />
        </div>
      ) : !isApproved ? (
        <div className="notice warning" role="status">
          <Icon name="shield" size={16} />
          <span>Only approved NGO organizations can submit feedback. Complete organization verification to share your experience.</span>
        </div>
      ) : (
        <form className="form-stack feedback-form" onSubmit={handleSubmit} noValidate>
          <div className="feedback-org-row">
            <span className="feedback-org-icon" aria-hidden="true"><Icon name="building" size={17} /></span>
            <div className="feedback-org-copy">
              <span className="fb-label">Submitting as</span>
              <strong>{organization?.name || 'Your NGO organization'}</strong>
            </div>
          </div>

          <div className="fb-field">
            <label className="fb-label" id="feedback-rating-label">Overall experience *</label>
            <FeedbackStars
              value={rating}
              onChange={setRating}
              size={26}
              label="Overall experience"
            />
          </div>

          <div className="fb-field">
            <div className="feedback-textarea-head">
              <label className="fb-label" htmlFor="ngo-feedback-text">Your feedback *</label>
              <span className={`char-counter${counterClass}`} aria-live="polite">
                {feedback.length} / {MAX_LENGTH}
              </span>
            </div>
            <textarea
              id="ngo-feedback-text"
              className="fb-textarea"
              rows={4}
              maxLength={MAX_LENGTH}
              required
              placeholder="What has worked well? What could we improve for community kitchens?"
              value={feedback}
              onChange={(e) => setFeedback(e.target.value)}
              aria-describedby="ngo-feedback-help"
            />
            <span id="ngo-feedback-help" className="feedback-help">
              1–{MAX_LENGTH} characters. Your message is shown as plain text.
            </span>
          </div>

          <label className="checkbox-row feedback-consent">
            <input
              type="checkbox"
              checked={publicConsent}
              onChange={(e) => setPublicConsent(e.target.checked)}
            />
            <span>
              Allow my feedback to appear on the FoodBridge homepage.
              <span className="feedback-consent-note">
                Only your organization name, rating, message, and submission date are shown.
              </span>
            </span>
          </label>

          <div aria-live="polite">
            {error && (
              <div className="notice error" role="alert">
                <Icon name="alert" size={16} />
                <span>{error}</span>
              </div>
            )}
            {success && !error && (
              <div className="notice success" role="status">
                <Icon name="check" size={16} />
                <span>{success}</span>
              </div>
            )}
          </div>

          <div className="form-actions feedback-actions">
            {existing && (
              <button
                type="button"
                className="fb-btn fb-btn-danger fb-btn-sm"
                onClick={() => setConfirmDelete(true)}
                disabled={saving || deleting}
              >
                <Icon name="x" size={14} />
                Delete Feedback
              </button>
            )}
            <button type="submit" className="fb-btn fb-btn-primary" disabled={saving || deleting}>
              <Icon name={saving ? 'refresh' : existing ? 'check' : 'send'} size={15} />
              {saving ? 'Saving...' : existing ? 'Update Feedback' : 'Submit Feedback'}
            </button>
          </div>
        </form>
      )}

      <ConfirmDialog
        open={confirmDelete}
        title="Delete your feedback?"
        message="Your organization's feedback will be removed from FoodBridge and will no longer appear on the homepage."
        confirmLabel={deleting ? 'Deleting...' : 'Delete Feedback'}
        danger
        onConfirm={handleDelete}
        onCancel={() => { if (!deleting) setConfirmDelete(false); }}
      />
    </section>
  );
}
