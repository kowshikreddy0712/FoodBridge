import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { AlertCircle, ArrowLeft, ArrowRight, Eye, EyeOff, LockKeyhole, Mail, UtensilsCrossed } from 'lucide-react';
import { getRoleHome } from '../utils/authRoutes';

export default function Login() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const { login } = useAuth();
  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const user = await login(email.trim(), password);
      navigate(getRoleHome(user.role), { replace: true });
    } catch (err) {
      const status = err.response?.status;
      const serverDetail = err.response?.data?.detail;
      if (status >= 500 && status !== 503) {
        const traceId = err.response?.data?.traceId;
        setError(`FoodBridge could not complete sign-in. Please try again.${traceId ? ` Reference: ${traceId}` : ''}`);
      } else {
        setError(serverDetail || err.message || 'We could not sign you in. Check your details and try again.');
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-layout">
        <aside className="auth-story-panel">
          <Link to="/" className="auth-brand"><span className="brand-mark"><UtensilsCrossed size={18} /></span>foodbridge<span>.</span></Link>
          <div className="auth-story-copy"><p className="eyebrow eyebrow-light">GOOD FOOD. GOOD PEOPLE.</p><h1>Good things<br />happen when<br /><em>we show up.</em></h1><p>Every connection can help good food travel further. Welcome back to the community.</p></div>
          <div className="auth-story-foot"><span>ANDHRA PRADESH, INDIA</span><span>PEOPLE-POWERED. COMMUNITY-LED.</span></div>
        </aside>
        <section className="auth-form-side" aria-labelledby="login-title">
          <Link to="/" className="auth-back"><ArrowLeft size={15} /> Back to FoodBridge</Link>
          <div className="auth-card">
            <p className="eyebrow">YOUR COMMUNITY IS HERE</p>
            <h2 id="login-title">Welcome back.</h2>
            <p className="auth-intro">Sign in to pick up where the good work left off.</p>

            {error && <div className="auth-error" role="alert"><AlertCircle size={18} /><span>{error}</span></div>}

            <form className="auth-form" onSubmit={handleSubmit}>
              <label htmlFor="login-email">Email address</label>
              <div className="auth-input-wrap"><Mail size={17} /><input id="login-email" type="email" autoComplete="email" required maxLength={100} value={email} onChange={(event) => setEmail(event.target.value)} placeholder="you@organization.org" /></div>

              <div className="auth-password-label"><label htmlFor="login-password">Password</label><span>Use your registered account password</span></div>
              <div className="auth-input-wrap"><LockKeyhole size={17} /><input id="login-password" type={showPassword ? 'text' : 'password'} autoComplete="current-password" required value={password} onChange={(event) => setPassword(event.target.value)} placeholder="Enter your password" /><button className="password-toggle" type="button" onClick={() => setShowPassword(!showPassword)} aria-label={showPassword ? 'Hide password' : 'Show password'}>{showPassword ? <EyeOff size={17} /> : <Eye size={17} />}</button></div>

              <button type="submit" disabled={loading} className="auth-submit">{loading ? <><span className="auth-spinner" /> Signing you in…</> : <>Sign in to FoodBridge <ArrowRight size={17} /></>}</button>
            </form>
            <p className="auth-switch">New to FoodBridge? <Link to="/register">Create an account <ArrowRight size={14} /></Link></p>
            <p className="auth-help">Need a hand? <Link to="/contact">Talk to our community team</Link></p>
          </div>
          <p className="auth-legal">By continuing, you agree to use FoodBridge with care and respect.</p>
        </section>
      </div>
    </div>
  );
}
