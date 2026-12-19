import React from 'react';
import FeedbackStars from './FeedbackStars';
import Icon from './Icon';

function initialsOf(name) {
  const cleaned = (name || '').trim();
  if (!cleaned) return 'FB';
  const words = cleaned.split(/\s+/).filter(Boolean);
  if (words.length === 1) return words[0].slice(0, 2).toUpperCase();
  return `${words[0][0]}${words[1][0]}`.toUpperCase();
}

function formatDate(value) {
  if (!value) return '';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return '';
  return date.toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' });
}

export default function TestimonialCard({ testimonial }) {
  const { ngoName, rating, feedback, createdAt } = testimonial;
  const submittedDate = formatDate(createdAt);

  return (
    <article className="testimonial-card">
      <span className="testimonial-quote-icon" aria-hidden="true">
        <Icon name="quote" size={22} />
      </span>
      <FeedbackStars value={rating} readOnly size={17} label={`${ngoName || 'NGO'} rating`} />
      <p className="testimonial-message">{feedback}</p>
      <footer className="testimonial-foot">
        <span className="testimonial-avatar" aria-hidden="true">{initialsOf(ngoName)}</span>
        <span className="testimonial-meta">
          <strong className="testimonial-name">{ngoName || 'NGO Partner'}</strong>
          <span className="testimonial-role">Verified NGO Partner</span>
        </span>
        {submittedDate && (
          <time className="testimonial-date" dateTime={createdAt}>{submittedDate}</time>
        )}
      </footer>
    </article>
  );
}
