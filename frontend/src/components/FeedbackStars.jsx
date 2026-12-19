import React, { useRef } from 'react';
import Icon from './Icon';

const LABELS = ['', 'Poor', 'Fair', 'Good', 'Very good', 'Excellent'];

export default function FeedbackStars({
  value = 0,
  onChange,
  readOnly = false,
  size = 18,
  label = 'Rating'
}) {
  const interactive = !readOnly && typeof onChange === 'function';
  const buttonsRef = useRef([]);

  if (!interactive) {
    const rounded = Math.max(0, Math.min(5, Math.round(Number(value) || 0)));
    return (
      <span
        className="fb-stars"
        role="img"
        aria-label={`${label}: ${rounded} out of 5 stars`}
      >
        {[1, 2, 3, 4, 5].map((n) => (
          <span key={n} className={`fb-star${n <= rounded ? ' filled' : ''}`}>
            <Icon name="star" size={size} />
          </span>
        ))}
      </span>
    );
  }

  const handleKeyDown = (event, index) => {
    let nextIndex = null;
    if (event.key === 'ArrowRight' || event.key === 'ArrowUp') {
      nextIndex = (index + 1) % 5;
    } else if (event.key === 'ArrowLeft' || event.key === 'ArrowDown') {
      nextIndex = (index + 4) % 5;
    } else if (event.key === 'Home') {
      nextIndex = 0;
    } else if (event.key === 'End') {
      nextIndex = 4;
    }
    if (nextIndex !== null) {
      event.preventDefault();
      onChange(nextIndex + 1);
      buttonsRef.current[nextIndex]?.focus();
    }
  };

  const current = Math.max(1, Math.min(5, Number(value) || 1));

  return (
    <div className="fb-star-picker">
      <div className="fb-stars interactive" role="radiogroup" aria-label={label}>
        {[1, 2, 3, 4, 5].map((n, index) => (
          <button
            key={n}
            ref={(el) => { buttonsRef.current[index] = el; }}
            type="button"
            role="radio"
            aria-checked={Number(value) === n}
            aria-label={`${n} out of 5 stars — ${LABELS[n]}`}
            tabIndex={n === current ? 0 : -1}
            className={`fb-star-btn${n <= (Number(value) || 0) ? ' filled' : ''}`}
            onClick={() => onChange(n)}
            onKeyDown={(e) => handleKeyDown(e, index)}
          >
            <Icon name="star" size={size} />
          </button>
        ))}
      </div>
      {Number(value) > 0 && (
        <span className="fb-stars-caption">{value} / 5 · {LABELS[Math.round(Number(value))]}</span>
      )}
    </div>
  );
}
