import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/client';
import Icon from '../components/Icon';
import StatusBadge from '../components/StatusBadge';
import TestimonialsSection from '../components/TestimonialsSection';
import { useAuth } from '../context/AuthContext';
import { FALLBACK_FOOD_IMAGE, formatCountdown, getFoodImage } from '../utils/foodMedia';
import heroCommunity from '../assets/hero-community.jpg';
<<<<<<< HEAD
=======
import heroProduce from '../assets/hero-produce.jpg';
>>>>>>> fd2af2f441df21c144d383602344a7077efadf1f
import roleDonor from '../assets/role-donor.jpg';
import roleKitchen from '../assets/role-kitchen.jpg';
import roleDriver from '../assets/role-driver.jpg';

export default function LandingPage() {
  const { user } = useAuth();
  const [overview, setOverview] = useState(null);
  const [loading, setLoading] = useState(true);
  const [nowMs, setNowMs] = useState(Date.now());

  useEffect(() => {
    api.get('/public/overview')
      .then((res) => setOverview(res.data))
      .catch(() => setOverview(null))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    const timer = setInterval(() => setNowMs(Date.now()), 30000);
    return () => clearInterval(timer);
  }, []);

<<<<<<< HEAD
  useEffect(() => {
    const root = document.querySelector('.landing');
    const targets = root?.querySelectorAll('[data-reveal]');

    if (
      !root ||
      !targets?.length ||
      !('IntersectionObserver' in window) ||
      window.matchMedia('(prefers-reduced-motion: reduce)').matches
    ) {
      return undefined;
    }

    root.classList.add('motion-ready');
    const observer = new IntersectionObserver((entries, currentObserver) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible');
          currentObserver.unobserve(entry.target);
        }
      });
    }, { threshold: 0.12, rootMargin: '0px 0px -24px 0px' });

    targets.forEach((target) => observer.observe(target));
    return () => {
      observer.disconnect();
      root.classList.remove('motion-ready');
    };
  }, []);

=======
>>>>>>> fd2af2f441df21c144d383602344a7077efadf1f
  const donateLink = user?.role === 'DONOR' ? '/donor' : '/auth?mode=register&role=DONOR';
  const findLink = user?.role === 'RECIPIENT' ? '/discover' : '/auth?mode=register&role=RECIPIENT';

  const verifiedTotals = overview?.verifiedQuantityByUnit
    ? Object.entries(overview.verifiedQuantityByUnit)
        .map(([unit, qty]) => `${qty} ${unit}`)
        .join(' · ')
    : null;

  const steps = [
    {
      icon: 'package',
      title: 'List & attest',
      desc: 'Verified donors publish surplus with preparation time, storage notes, allergens, and a pickup deadline.'
    },
    {
      icon: 'shield',
      title: 'Reserve atomically',
      desc: 'Community kitchens filter by area, allergens, and urgency, then lock available quantity without race conditions.'
    },
    {
      icon: 'truck',
      title: 'Schedule & collect',
      desc: 'Agree on a pickup slot; optional volunteer drivers record physical collection and upload proof.'
    },
    {
      icon: 'check',
      title: 'Two-party verify',
      desc: 'Both parties confirm handover quantities with a recipient code. Only matched handovers count as impact.'
    }
  ];

<<<<<<< HEAD
  const goals = [
    {
      icon: 'package',
      index: '01',
      title: 'Make surplus visible',
      desc: 'Help donors share useful food early, with clear quantities, collection windows, and safety details.'
    },
    {
      icon: 'mapPin',
      index: '02',
      title: 'Connect it to local need',
      desc: 'Help verified kitchens find suitable food nearby, while volunteers make timely pickups easier.'
    },
    {
      icon: 'check',
      index: '03',
      title: 'Count what reaches people',
      desc: 'Confirm each handover with both parties, so impact reflects food received—not just food offered.'
    }
  ];

=======
>>>>>>> fd2af2f441df21c144d383602344a7077efadf1f
  const roles = [
    {
      key: 'donor',
      index: '01',
      tag: 'Donors',
      image: roleDonor,
      imageAlt: 'Freshly baked loaves of bread ready to be shared with community kitchens',
      icon: 'leaf',
      tone: 'tone-brand',
      title: 'For food donors',
      desc: 'Publish surplus in seconds with expiry-aware urgency, allergen disclosures, and smart recipient matching.',
      linkLabel: 'List surplus food',
      to: donateLink
    },
    {
      key: 'kitchen',
      index: '02',
      tag: 'Community kitchens',
      image: roleKitchen,
      imageAlt: 'A colourful bowl of fresh vegetables and prepared food on a light background',
      icon: 'utensils',
      tone: 'tone-accent',
      title: 'For community kitchens',
      desc: 'Find nearby surplus sorted by deadline, reserve safely, and coordinate handovers with confirmation codes.',
      linkLabel: 'Browse marketplace',
      to: findLink
    },
    {
      key: 'driver',
      index: '03',
      tag: 'Volunteer drivers',
      image: roleDriver,
      imageAlt: 'Volunteers unloading boxes of produce from a truck onto a neighbourhood street',
      icon: 'truck',
      tone: 'tone-info',
      title: 'For volunteer drivers',
      desc: 'Claim pickups, plan efficient routes, and capture proof of collection for every rescue.',
      linkLabel: 'Join as a driver',
      to: user?.role === 'VOLUNTEER' ? '/pickups' : '/auth?mode=register&role=VOLUNTEER'
    }
  ];

  return (
    <div className="landing editorial-home">
      {/* Hero */}
<<<<<<< HEAD
      <section className="hero hero-editorial hero-cover" aria-labelledby="home-hero-title">
        <img
          className="hero-cover-image"
          src={heroCommunity}
          alt=""
          aria-hidden="true"
          fetchPriority="high"
          onError={(e) => { e.currentTarget.src = FALLBACK_FOOD_IMAGE; }}
        />
        <div className="fb-container hero-cover-inner">
          <div className="hero-copy hero-cover-copy">
            <div className="hero-pill">
              <span className="live-dot" aria-hidden="true" />
              Food rescue · local impact
            </div>
            <h1 className="hero-title" id="home-hero-title">
              Good food deserves to go <span className="hero-script-word">further.</span>
            </h1>
            <p className="hero-lead">
              FoodBridge connects verified donors, community kitchens, and volunteer drivers to move surplus safely—from pickup to confirmed handover.
            </p>
            <div className="hero-actions">
              <Link className="fb-btn fb-btn-primary fb-btn-lg" to={donateLink}>
                Be part of it <Icon name="arrowRight" size={17} />
              </Link>
              <Link className="fb-btn fb-btn-outline fb-btn-lg" to={findLink}>
                <Icon name="grid" size={17} /> Find food
              </Link>
            </div>
            <div className="hero-cover-proof">
              <span className="hero-proof-rule" aria-hidden="true" />
              <span>Verified handovers · safe matches · coordinated pickups</span>
            </div>
          </div>
          <a className="hero-cover-scroll" href="#goals" aria-label="Scroll to FoodBridge goals">
            <Icon name="chevronDown" size={18} />
          </a>
=======
      <section className="hero hero-editorial">
        <div className="fb-container hero-grid">
          <div className="hero-copy">
            <div className="hero-pill">
              <span className="live-dot" aria-hidden="true" />
              Surplus food redistribution · live network
            </div>
            <h1 className="hero-title">
              Good food deserves a <span className="hero-highlight">second destination.</span>
            </h1>
            <p className="hero-lead">
              FoodBridge connects restaurants, supermarkets, and caterers with verified community kitchens through expiry-aware prioritisation, atomic reservations, and two-party handover verification.
            </p>
            <div className="hero-actions">
              <Link className="fb-btn fb-btn-primary fb-btn-lg" to={donateLink}>
                <Icon name="leaf" size={17} />
                Donate food
              </Link>
              <Link className="fb-btn fb-btn-outline fb-btn-lg" to={findLink}>
                <Icon name="grid" size={17} />
                Find food
              </Link>
            </div>
            <div className="hero-trust">
              <span><Icon name="shield" size={15} /> Two-party verified handovers</span>
              <span><Icon name="clock" size={15} /> Expiry-aware matching</span>
              <span><Icon name="lock" size={15} /> Zero double-booking</span>
            </div>
          </div>

          <div className="hero-visual">
            <figure className="hero-photo hero-photo-main">
              <img
                src={heroCommunity}
                alt="Volunteers loading boxes of fresh produce for community redistribution"
                onError={(e) => { e.currentTarget.src = FALLBACK_FOOD_IMAGE; }}
              />
              <figcaption className="hero-photo-caption">Rescue in motion · produce on its way to a kitchen</figcaption>
            </figure>

            <figure className="hero-photo hero-photo-inset" aria-hidden="true">
              <img
                src={heroProduce}
                alt=""
                onError={(e) => { e.currentTarget.src = FALLBACK_FOOD_IMAGE; }}
              />
            </figure>

            <div className="hero-live-card">
              <span className="live-dot" aria-hidden="true" />
              <div>
                <div className="hero-live-title">Live rescue network</div>
                <div className="hero-live-sub">Updated across donors, kitchens &amp; drivers</div>
              </div>
            </div>

            <div className="hero-guarantee-card">
              <span className="hero-guarantee-icon" aria-hidden="true">
                <Icon name="shield" size={19} />
              </span>
              <div className="hero-guarantee-copy">
                <div className="hero-guarantee-title">Zero-double-booking guarantee</div>
                <div className="hero-guarantee-sub">Atomic quantity locks · Allergen disclosures · Confirmation codes</div>
              </div>
              <span className="fb-pill fb-pill-success">Live platform</span>
            </div>
          </div>
        </div>

        <div className="fb-container">
          <div className="hero-edition-line" aria-hidden="true">
            <span>Field notes · Vol. 01</span>
            <span>Food rescue, with receipts</span>
            <span>SDG 2 · Zero Hunger</span>
            <span>SDG 12 · Responsible Consumption</span>
          </div>
>>>>>>> fd2af2f441df21c144d383602344a7077efadf1f
        </div>
      </section>

      {/* Metrics */}
      <section className="metric-section" aria-label="FoodBridge network metrics">
        <div className="fb-container">
          <div className="metric-band">
            <div className="metric-item">
              <div className="metric-icon tone-brand"><Icon name="building" size={18} /></div>
              <div>
                <div className="metric-value">{overview ? overview.verifiedOrganizationsCount : '—'}</div>
                <div className="metric-label">Verified organizations</div>
              </div>
            </div>
            <div className="metric-item">
              <div className="metric-icon tone-accent"><Icon name="heart" size={18} /></div>
              <div>
                <div className="metric-value">{overview ? overview.totalVerifiedDonations : '—'}</div>
                <div className="metric-label">Verified handovers</div>
              </div>
            </div>
            <div className="metric-item">
              <div className="metric-icon tone-info"><Icon name="package" size={18} /></div>
              <div>
                <div className="metric-value">{overview ? overview.totalListingsPublished : '—'}</div>
                <div className="metric-label">Listings published</div>
              </div>
            </div>
            <div className="metric-item">
              <div className="metric-icon tone-amber"><Icon name="sparkles" size={18} /></div>
              <div>
                <div className="metric-value accent">{verifiedTotals || '100%'}</div>
                <div className="metric-label">{verifiedTotals ? 'Verified redistributed' : 'Two-party confirmed'}</div>
              </div>
            </div>
          </div>
        </div>
      </section>

<<<<<<< HEAD
      {/* Mission */}
      <section className="section mission-section">
        <div className="fb-container mission-layout">
          <div className="mission-copy" data-reveal>
            <div className="fb-eyebrow">The challenge</div>
            <h2 className="mission-title">Good food and local need can be close, but still miss each other.</h2>
            <p className="mission-description">
              Short pickup windows, changing availability, and food-safety details make redistribution hard to coordinate. FoodBridge gives donors, kitchens, and volunteers one shared way to act.
            </p>
          </div>
          <aside className="mission-goal-card" data-reveal>
            <div className="mission-goal-kicker">
              <span className="mission-goal-mark"><Icon name="sparkles" size={17} /></span>
              Our goal
            </div>
            <h3>Make every safe, usable surplus easier to get to the people who need it.</h3>
            <p>Build a dependable local bridge from food offered to food received, with care and accountability at every handover.</p>
            <a className="mission-goal-link" href="#goals">
              What guides us <Icon name="arrowRight" size={15} />
            </a>
          </aside>
        </div>
      </section>

      {/* Goals */}
      <section id="goals" className="section section-alt goals-section">
        <div className="fb-container">
          <div className="goals-heading" data-reveal>
            <div className="fb-eyebrow">What we work toward</div>
            <h2 className="section-title">A better route from surplus to shared tables.</h2>
            <p className="section-lead">
              Three practical goals keep every rescue focused on people, safe food, and results we can stand behind.
            </p>
          </div>
          <div className="goals-grid">
            {goals.map((goal) => (
              <article className="goal-card" key={goal.index} data-reveal>
                <div className="goal-card-top">
                  <span className="goal-index">{goal.index}</span>
                  <span className="goal-icon"><Icon name={goal.icon} size={21} /></span>
                </div>
                <h3>{goal.title}</h3>
                <p>{goal.desc}</p>
              </article>
            ))}
          </div>
        </div>
      </section>

=======
>>>>>>> fd2af2f441df21c144d383602344a7077efadf1f
      {/* How It Works */}
      <section id="how-it-works" className="section editorial-section">
        <div className="fb-container">
          <div className="editorial-split">
<<<<<<< HEAD
            <div className="editorial-intro" data-reveal>
              <div className="fb-eyebrow">Our approach</div>
              <h2 className="section-title">A clear route from food offered to food received.</h2>
=======
            <div className="editorial-intro">
              <div className="fb-eyebrow">Workflow</div>
              <h2 className="section-title">How FoodBridge works</h2>
>>>>>>> fd2af2f441df21c144d383602344a7077efadf1f
              <p className="section-lead">
                Every surplus donation moves through an auditable lifecycle so nothing is over-promised or miscounted.
              </p>
              <div className="editorial-stamp" aria-hidden="true">
                <span className="editorial-stamp-mark"><Icon name="leaf" size={22} /></span>
                <span>
                  <strong>Four accountable steps</strong>
                  <small>From kitchen counter to shared table</small>
                </span>
              </div>
            </div>

            <div className="steps-grid steps-editorial">
              {steps.map((item, index) => (
<<<<<<< HEAD
                <article key={item.title} className="step-card" data-reveal>
=======
                <article key={item.title} className="step-card">
>>>>>>> fd2af2f441df21c144d383602344a7077efadf1f
                  <div className="step-top">
                    <span className="step-index">0{index + 1}</span>
                    <span className="step-icon"><Icon name={item.icon} size={20} /></span>
                  </div>
                  <h3 className="step-title">{item.title}</h3>
                  <p className="step-desc">{item.desc}</p>
                </article>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* Roles */}
      <section className="section section-alt roles-section">
        <div className="fb-container">
<<<<<<< HEAD
          <div className="section-head" data-reveal>
            <div className="section-head-copy">
              <div className="fb-eyebrow">How you can help</div>
              <h2 className="section-title">Every role moves a rescue forward.</h2>
=======
          <div className="section-head">
            <div className="section-head-copy">
              <div className="fb-eyebrow">Built for every link</div>
              <h2 className="section-title">One network, three superpowers</h2>
>>>>>>> fd2af2f441df21c144d383602344a7077efadf1f
            </div>
            <p className="section-lead">
              Each participant gets a focused workspace that makes food rescue faster and more trustworthy.
            </p>
          </div>
          <div className="roles-grid roles-editorial">
            {roles.map((role) => (
<<<<<<< HEAD
              <Link key={role.key} className="role-card role-card-photo" to={role.to} data-reveal>
=======
              <Link key={role.key} className="role-card role-card-photo" to={role.to}>
>>>>>>> fd2af2f441df21c144d383602344a7077efadf1f
                <figure className="role-media">
                  <img src={role.image} alt={role.imageAlt} loading="lazy" />
                  <span className="role-media-tag">{role.index} · {role.tag}</span>
                </figure>
                <div className="role-body">
                  <span className={`role-icon ${role.tone}`}><Icon name={role.icon} size={22} /></span>
                  <h3 className="role-title">{role.title}</h3>
                  <p className="role-desc">{role.desc}</p>
                  <span className="role-link">{role.linkLabel} <Icon name="arrowRight" size={15} /></span>
                </div>
              </Link>
            ))}
          </div>
        </div>
      </section>

      {/* Available Food Preview */}
      <section id="available-surplus" className="section feed-section">
        <div className="fb-container">
<<<<<<< HEAD
          <div className="section-head" data-reveal>
=======
          <div className="section-head">
>>>>>>> fd2af2f441df21c144d383602344a7077efadf1f
            <div className="section-head-copy">
              <div className="fb-eyebrow">Live surplus feed</div>
              <h2 className="section-title">Available food right now</h2>
            </div>
            <Link className="fb-btn fb-btn-outline fb-btn-sm" to={findLink}>
              Explore full marketplace
              <Icon name="arrowRight" size={15} />
            </Link>
          </div>

          {loading ? (
            <div className="fb-grid-3">
              {[1, 2, 3].map((n) => (
                <div key={n} className="fb-card">
                  <div className="fb-skeleton" style={{ height: 190 }} />
                  <div className="fb-card-body">
                    <div className="fb-skeleton" style={{ height: 18, width: '70%', marginBottom: 10 }} />
                    <div className="fb-skeleton" style={{ height: 13, width: '45%' }} />
                  </div>
                </div>
              ))}
            </div>
          ) : overview?.availablePreview?.length > 0 ? (
            <div className="fb-grid-3">
              {overview.availablePreview.map((item) => (
                <article key={item.id} className="food-card">
                  <Link className="food-media" to={user ? `/listings/${item.id}` : '/auth?mode=register&role=RECIPIENT'}>
                    <img
                      src={getFoodImage(item.photoUrl, item.category)}
                      alt={item.title}
                      onError={(e) => { e.currentTarget.src = FALLBACK_FOOD_IMAGE; }}
                    />
                  </Link>
                  <div className="food-card-body">
                    <div className="food-badges">
                      <span className="fb-pill fb-pill-neutral">{item.category}</span>
                      <StatusBadge status={item.urgencyLevel} />
                    </div>
                    <h3 className="food-title">{item.title}</h3>
                    <div className="food-sub">
                      <Icon name="mapPin" size={14} /> {item.pickupArea || 'Local pickup'}
                    </div>
                    <div className="food-qty-row">
                      <strong>{item.availableQty} {item.unit}</strong> available
                    </div>
                    <div className="food-foot">
                      <span className="food-countdown"><Icon name="clock" size={14} /> {formatCountdown(item.expiryAt, nowMs)}</span>
                      <Link
                        className="food-link"
                        to={user ? `/listings/${item.id}` : '/auth?mode=register&role=RECIPIENT'}
                      >
                        View details <Icon name="arrowRight" size={14} />
                      </Link>
                    </div>
                  </div>
                </article>
              ))}
            </div>
          ) : (
            <div className="empty-state">
              <span className="empty-icon"><Icon name="inbox" size={24} /></span>
              <div className="empty-title">No active surplus listings right now</div>
              <p className="empty-text">Check back soon or list surplus from your kitchen to get the next rescue moving.</p>
              <Link className="fb-btn fb-btn-primary fb-btn-sm" to={donateLink}>Post surplus food</Link>
            </div>
          )}
        </div>
      </section>

      {/* Impact & SDG */}
      <section id="impact-sdg" className="section section-alt impact-section">
        <div className="fb-container">
<<<<<<< HEAD
          <div className="impact-split impact-editorial" data-reveal>
=======
          <div className="impact-split impact-editorial">
>>>>>>> fd2af2f441df21c144d383602344a7077efadf1f
            <div className="impact-copy-col">
              <div className="fb-eyebrow">Measurable contribution</div>
              <h2 className="section-title">Evidence-based SDG 2 &amp; SDG 12 impact</h2>
              <p className="impact-copy">
                FoodBridge never equates listed surplus with food delivered. Only handovers confirmed by both donor and recipient count toward verified redistribution metrics, while expired and disputed quantities remain transparently audited.
              </p>
              <div className="impact-pills">
                <span className="fb-pill fb-pill-success">SDG 2 · Zero Hunger</span>
                <span className="fb-pill fb-pill-info">SDG 12 · Responsible Consumption</span>
              </div>
              <ul className="impact-points">
                <li><Icon name="check" size={15} /> Listed, reserved, and verified quantities tracked separately</li>
                <li><Icon name="check" size={15} /> Disputes and expiry visible in the audit trail</li>
                <li><Icon name="check" size={15} /> Digital food passport connects every handover</li>
              </ul>
            </div>
            <div className="impact-panel">
              <div className="impact-panel-head">
                <span className="fb-eyebrow">Network ledger</span>
                <span className="impact-panel-live"><span className="live-dot" aria-hidden="true" /> Live</span>
              </div>
              <div className="impact-grid">
                <div className="impact-tile">
                  <div className="impact-label">Published listings</div>
                  <div className="impact-value">{overview ? overview.totalListingsPublished : 0}</div>
                </div>
                <div className="impact-tile dark">
                  <div className="impact-label">Verified handovers</div>
                  <div className="impact-value">{overview ? overview.totalVerifiedDonations : 0}</div>
                </div>
                <div className="impact-tile">
                  <div className="impact-label">Verified organizations</div>
                  <div className="impact-value">{overview ? overview.verifiedOrganizationsCount : 0}</div>
                </div>
                <div className="impact-tile">
                  <div className="impact-label">Verified redistributed</div>
                  <div className="impact-value accent">{verifiedTotals || '100%'}</div>
                </div>
              </div>
            </div>
          </div>

<<<<<<< HEAD
          <div className="cta-band" data-reveal>
=======
          <div className="cta-band">
>>>>>>> fd2af2f441df21c144d383602344a7077efadf1f
            <div className="cta-copy">
              <div className="fb-eyebrow">Join the next rescue</div>
              <h2>Ready to rescue good food today?</h2>
              <p>Join verified donors, kitchens, and drivers turning surplus into shared meals with a transparent audit trail.</p>
            </div>
            <div className="cta-actions">
              <Link className="fb-btn fb-btn-accent fb-btn-lg" to={donateLink}>
                <Icon name="leaf" size={17} /> Donate food
              </Link>
              <Link className="fb-btn fb-btn-ghost-light fb-btn-lg" to={findLink}>
                Find food <Icon name="arrowRight" size={16} />
              </Link>
            </div>
          </div>
        </div>
      </section>

      <TestimonialsSection />
    </div>
  );
}
