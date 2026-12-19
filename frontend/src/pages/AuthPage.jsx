import React, { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { extractErrorMessage } from '../api/client';
import Icon from '../components/Icon';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import heroCommunity from '../assets/hero-community.jpg';

const DEMO_ACCOUNTS = [
  { label: 'Donor', sub: 'Green Harvest', icon: 'leaf', email: 'donor@foodbridge.local', password: 'Donor123!' },
  { label: 'Recipient', sub: 'Hope Kitchen', icon: 'utensils', email: 'recipient@foodbridge.local', password: 'Recipient123!' },
  { label: 'Volunteer', sub: 'Alex Driver', icon: 'truck', email: 'volunteer@foodbridge.local', password: 'Volunteer123!' }
];

const ROLE_OPTIONS = [
  { value: 'DONOR', label: 'Donor', desc: 'Restaurant, supermarket, or caterer', icon: 'leaf' },
  { value: 'RECIPIENT', label: 'Recipient', desc: 'NGO or community kitchen', icon: 'utensils' },
  { value: 'VOLUNTEER', label: 'Volunteer', desc: 'Driver or sourcing volunteer', icon: 'truck' }
];

export default function AuthPage() {
  const { login, register } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  const [mode, setMode] = useState(searchParams.get('mode') === 'register' ? 'register' : 'login');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const [form, setForm] = useState({
    name: '',
    email: '',
    password: '',
    role: ['DONOR', 'RECIPIENT', 'VOLUNTEER'].includes(searchParams.get('role'))
      ? searchParams.get('role')
      : 'DONOR',
    organizationName: '',
    serviceArea: 'Downtown',
    contact: ''
  });

  useEffect(() => {
    const m = searchParams.get('mode');
    const r = searchParams.get('role');
    if (m === 'register') setMode('register');
    if (m === 'login') setMode('login');
    if (r && ['DONOR', 'RECIPIENT', 'VOLUNTEER'].includes(r)) {
      setForm((prev) => ({ ...prev, role: r }));
    }
  }, [searchParams]);

  const redirectByRole = (role) => {
    if (role === 'DONOR') navigate('/donor');
    else if (role === 'RECIPIENT') navigate('/discover');
    else navigate('/pickups');
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const data = mode === 'login'
        ? await login(form.email, form.password)
        : await register({
            name: form.name,
            email: form.email,
            password: form.password,
            role: form.role,
            organizationName: form.role !== 'VOLUNTEER' ? form.organizationName : null,
            serviceArea: form.role !== 'VOLUNTEER' ? form.serviceArea : null,
            contact: form.role !== 'VOLUNTEER' ? form.contact : null
          });
      showToast(mode === 'login' ? `Welcome back, ${data.user.name}` : 'Account created successfully.');
      redirectByRole(data.user.role);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleDemoLogin = async (acc) => {
    setError('');
    setBusy(true);
    try {
      const data = await login(acc.email, acc.password);
      showToast(`Signed in as ${data.user.name}`);
      redirectByRole(data.user.role);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="fb-page auth-page">
      <div className="fb-container">
        <div className="auth-shell">
          <aside className="auth-side">
            <img className="auth-side-bg" src={heroCommunity} alt="" aria-hidden="true" />
            <div className="auth-side-glow" aria-hidden="true" />
            <div className="auth-side-brand">
              <span className="brand-mark" aria-hidden="true">
                <Icon name="leaf" size={19} strokeWidth={2} />
              </span>
              FoodBridge
            </div>
            <div className="auth-side-main">
              <div className="auth-side-kicker">Food rescue network</div>
              <h1 className="auth-side-title">Good food deserves a second destination.</h1>
              <p className="auth-side-lead">
                Coordinate surplus pickup, protect food safety, and track every verified handover from one calm, clear workspace.
              </p>
            </div>
            <ul className="auth-points">
              <li><Icon name="clock" size={16} /> Expiry-aware listings that prioritise urgent food</li>
              <li><Icon name="lock" size={16} /> Atomic reservations with zero double-booking</li>
              <li><Icon name="shield" size={16} /> Two-party handover verification and audit trail</li>
            </ul>
            <div className="auth-side-stats">
              <div>
                <strong>3</strong>
                <span>connected roles</span>
              </div>
              <div>
                <strong>100%</strong>
                <span>traceable handovers</span>
              </div>
              <div>
                <strong>SDG 2 &amp; 12</strong>
                <span>aligned impact</span>
              </div>
            </div>
            <div className="auth-side-foot">
              Trusted by donors, community kitchens &amp; volunteer drivers
            </div>
          </aside>

          <div className="auth-form-side">
            <div className="auth-form-inner">
              <div className="fb-eyebrow">{mode === 'login' ? 'Welcome back' : 'Join FoodBridge'}</div>
              <h2 className="auth-title">
                {mode === 'login' ? 'Sign in to your account' : 'Create your FoodBridge account'}
              </h2>
              <p className="auth-sub">
                {mode === 'login'
                  ? 'Access your donor studio, recipient marketplace, or volunteer pickups.'
                  : 'Register as a food donor, recipient NGO, or volunteer driver.'}
              </p>

              <div className="auth-tabs" role="tablist" aria-label="Authentication mode">
                <button
                  type="button"
                  role="tab"
                  aria-selected={mode === 'login'}
                  className={`auth-tab${mode === 'login' ? ' active' : ''}`}
                  onClick={() => { setMode('login'); setError(''); }}
                >
                  Sign in
                </button>
                <button
                  type="button"
                  role="tab"
                  aria-selected={mode === 'register'}
                  className={`auth-tab${mode === 'register' ? ' active' : ''}`}
                  onClick={() => { setMode('register'); setError(''); }}
                >
                  Create account
                </button>
              </div>

              {error && (
                <div className="notice error" role="alert">
                  <Icon name="alert" size={17} />
                  <span>{error}</span>
                </div>
              )}

              <form onSubmit={handleSubmit} className="auth-form">
                {mode === 'register' && (
                  <div className="fb-field">
                    <label className="fb-label">Full name *</label>
                    <input
                      className="fb-input"
                      required
                      placeholder="Jane Doe"
                      value={form.name}
                      onChange={(e) => setForm({ ...form, name: e.target.value })}
                    />
                  </div>
                )}

                <div className="fb-field">
                  <label className="fb-label">Email address *</label>
                  <input
                    type="email"
                    className="fb-input"
                    required
                    placeholder="you@organization.org"
                    value={form.email}
                    onChange={(e) => setForm({ ...form, email: e.target.value })}
                  />
                </div>

                <div className="fb-field">
                  <label className="fb-label">Password *</label>
                  <input
                    type="password"
                    className="fb-input"
                    required
                    minLength={mode === 'register' ? 8 : 1}
                    placeholder={mode === 'register' ? 'At least 8 characters' : 'Enter your password'}
                    value={form.password}
                    onChange={(e) => setForm({ ...form, password: e.target.value })}
                  />
                </div>

                {mode === 'register' && (
                  <>
                    <div className="fb-field">
                      <label className="fb-label">Choose your role *</label>
                      <div className="role-options">
                        {ROLE_OPTIONS.map((opt) => (
                          <button
                            key={opt.value}
                            type="button"
                            className={`role-option${form.role === opt.value ? ' active' : ''}`}
                            aria-pressed={form.role === opt.value}
                            onClick={() => setForm({ ...form, role: opt.value })}
                          >
                            <span className="role-option-icon"><Icon name={opt.icon} size={17} /></span>
                            <span className="role-option-label">{opt.label}</span>
                            <span className="role-option-desc">{opt.desc}</span>
                          </button>
                        ))}
                      </div>
                    </div>

                    {form.role !== 'VOLUNTEER' && (
                      <div className="auth-org-box">
                        <div className="auth-org-title">
                          <Icon name="building" size={16} /> Organization profile
                        </div>
                        <div className="fb-field">
                          <label className="fb-label">Organization name *</label>
                          <input
                            className="fb-input"
                            required
                            placeholder="e.g., Green Harvest Bistro"
                            value={form.organizationName}
                            onChange={(e) => setForm({ ...form, organizationName: e.target.value })}
                          />
                        </div>
                        <div className="fb-grid-2">
                          <div className="fb-field">
                            <label className="fb-label">Service area *</label>
                            <input
                              className="fb-input"
                              required
                              value={form.serviceArea}
                              onChange={(e) => setForm({ ...form, serviceArea: e.target.value })}
                            />
                          </div>
                          <div className="fb-field">
                            <label className="fb-label">Contact phone / email *</label>
                            <input
                              className="fb-input"
                              required
                              placeholder="+1-555-0140"
                              value={form.contact}
                              onChange={(e) => setForm({ ...form, contact: e.target.value })}
                            />
                          </div>
                        </div>
                      </div>
                    )}
                  </>
                )}

                <button className="fb-btn fb-btn-primary fb-btn-block" type="submit" disabled={busy}>
                  {busy ? 'Please wait...' : mode === 'login' ? 'Sign in' : 'Create account'}
                  {!busy && <Icon name="arrowRight" size={16} />}
                </button>
              </form>

              {mode === 'login' && (
                <div className="demo-box">
                  <div className="demo-heading">
                    <span>Quick demo sign-in</span>
                    <span className="demo-note">dev seed accounts</span>
                  </div>
                  <div className="demo-grid">
                    {DEMO_ACCOUNTS.map((acc) => (
                      <button
                        key={acc.label}
                        type="button"
                        className="demo-btn"
                        disabled={busy}
                        onClick={() => handleDemoLogin(acc)}
                      >
                        <span className="demo-btn-icon"><Icon name={acc.icon} size={16} /></span>
                        <span className="demo-btn-copy">
                          <strong>{acc.label}</strong>
                          <small>{acc.sub}</small>
                        </span>
                      </button>
                    ))}
                  </div>
                </div>
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
