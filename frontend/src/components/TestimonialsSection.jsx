import React, { useEffect, useState } from 'react';
import { fetchPublicTestimonials } from '../api/feedbackApi';
import Icon from './Icon';
import TestimonialCard from './TestimonialCard';

export default function TestimonialsSection() {
  const [testimonials, setTestimonials] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError(null);
    fetchPublicTestimonials({ page: 0, size: 6 })
      .then((data) => {
        if (cancelled) return;
        const content = Array.isArray(data?.content) ? data.content : Array.isArray(data) ? data : [];
        setTestimonials(content);
      })
      .catch(() => {
        if (cancelled) return;
        setError('Unable to load partner testimonials right now.');
        setTestimonials([]);
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => { cancelled = true; };
  }, [reloadKey]);

  return (
    <section id="testimonials" className="section testimonials-section" aria-labelledby="testimonials-heading">
      <div className="fb-container">
        <div className="section-head testimonials-head">
          <div className="section-head-copy">
            <div className="fb-eyebrow">Partner voices</div>
            <h2 id="testimonials-heading" className="section-title">What Our NGO Partners Say</h2>
          </div>
          <p className="section-lead">
            Real experiences. Meaningful connections. Shared impact.
          </p>
        </div>

        {loading ? (
          <div className="testimonial-grid" aria-busy="true" aria-label="Loading testimonials">
            {[1, 2, 3].map((n) => (
              <div key={n} className="testimonial-card skeleton-card">
                <div className="fb-skeleton" style={{ height: 18, width: 110 }} />
                <div className="fb-skeleton" style={{ height: 14, width: '92%', marginTop: 18 }} />
                <div className="fb-skeleton" style={{ height: 14, width: '78%', marginTop: 8 }} />
                <div className="fb-skeleton" style={{ height: 14, width: '60%', marginTop: 8 }} />
                <div className="testimonial-foot">
                  <div className="fb-skeleton" style={{ height: 38, width: 38, borderRadius: '50%' }} />
                  <div className="fb-skeleton" style={{ height: 14, width: 120 }} />
                </div>
              </div>
            ))}
          </div>
        ) : error ? (
          <div className="empty-state">
            <span className="empty-icon"><Icon name="alert" size={24} /></span>
            <div className="empty-title">Testimonials unavailable</div>
            <p className="empty-text">{error}</p>
            <button
              type="button"
              className="fb-btn fb-btn-outline fb-btn-sm"
              onClick={() => setReloadKey((k) => k + 1)}
            >
              <Icon name="refresh" size={14} /> Try again
            </button>
          </div>
        ) : testimonials.length === 0 ? (
          <div className="empty-state">
            <span className="empty-icon"><Icon name="message" size={24} /></span>
            <div className="empty-title">No partner stories published yet</div>
            <p className="empty-text">Approved NGO partners can share their experience from their dashboard.</p>
          </div>
        ) : (
          <div className="testimonial-grid">
            {testimonials.map((item) => (
              <TestimonialCard key={item.id} testimonial={item} />
            ))}
          </div>
        )}
      </div>
    </section>
  );
}
