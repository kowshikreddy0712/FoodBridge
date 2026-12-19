import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { AlertCircle, ArrowLeft, ArrowRight, Eye, EyeOff, LockKeyhole, Mail, UtensilsCrossed, Building2, HeartHandshake, Truck, ShieldCheck } from 'lucide-react';
import { getRoleHome } from '../utils/authRoutes';

export default function Login() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const { login } = useAuth();
  const navigate = useNavigate();

  const handleQuickDemo = async (demoEmail, demoPassword) => {
    setEmail(demoEmail);
    setPassword(demoPassword);
    setError('');
    setLoading(true);
    try {
      const user = await login(demoEmail, demoPassword);
      navigate(getRoleHome(user.role), { replace: true });
    } catch (err) {
      const status = err.response?.status;
      const serverDetail = err.response?.data?.message;
      if (status >= 500 && status !== 503) {
        setError('FoodBridge could not complete sign-in. Please try again.');
      } else {
        setError(serverDetail || err.message || 'We could not sign you in. Check your details and try again.');
      }
    } finally {
      setLoading(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const user = await login(email.trim(), password);
      navigate(getRoleHome(user.role), { replace: true });
    } catch (err) {
      const status = err.response?.status;
      const serverDetail = err.response?.data?.message;
      if (status >= 500 && status !== 503) {
        setError('FoodBridge could not complete sign-in. Please try again.');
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
          <div className="auth-story-copy">
            <p className="eyebrow eyebrow-light">GOOD FOOD. GOOD PEOPLE.</p>
            <h1>Good things<br />happen when<br /><em>we show up.</em></h1>
            <p>Every connection can help good food travel further. Welcome back to the community.</p>
          </div>
          <div className="auth-story-foot"><span>ANDHRA PRADESH, INDIA</span><span>PEOPLE-POWERED. COMMUNITY-LED.</span></div>
        </aside>
        <section className="auth-form-side" aria-labelledby="login-title">
          <Link to="/" className="auth-back"><ArrowLeft size={15} /> Back to FoodBridge</Link>
          <div className="auth-card">
            <p className="eyebrow">YOUR COMMUNITY IS HERE</p>
            <h2 id="login-title">Welcome back.</h2>
            <p className="auth-intro">Sign in to pick up where the good work left off, or pick a community role below for instant demo access.</p>

            {/* Robinhood-inspired Quick Category Login Cards for High Reliability & Easy Navigation */}
            <div className="my-6 space-y-3">
              <p className="text-xs font-bold uppercase tracking-wider text-slate-400">Quick Access by Category:</p>
              <div className="grid grid-cols-2 gap-2.5">
                <button
                  type="button"
                  onClick={() => handleQuickDemo('donor@foodbridge.org', 'password123')}
                  className="flex flex-col items-center p-3 rounded-xl border border-emerald-500/30 bg-emerald-500/10 hover:bg-emerald-500/20 text-center transition group"
                >
                  <Building2 className="h-5 w-5 text-emerald-400 mb-1 group-hover:scale-110 transition" />
                  <span className="text-xs font-bold text-white">Food Donor</span>
                  <span className="text-[10px] text-slate-400">Restaurants & Stores</span>
                </button>

                <button
                  type="button"
                  onClick={() => handleQuickDemo('recipient@foodbridge.org', 'password123')}
                  className="flex flex-col items-center p-3 rounded-xl border border-teal-500/30 bg-teal-500/10 hover:bg-teal-500/20 text-center transition group"
                >
                  <HeartHandshake className="h-5 w-5 text-teal-400 mb-1 group-hover:scale-110 transition" />
                  <span className="text-xs font-bold text-white">Recipient NGO</span>
                  <span className="text-[10px] text-slate-400">Community Kitchens</span>
                </button>

                <button
                  type="button"
                  onClick={() => handleQuickDemo('volunteer@foodbridge.org', 'password123')}
                  className="flex flex-col items-center p-3 rounded-xl border border-amber-500/30 bg-amber-500/10 hover:bg-amber-500/20 text-center transition group"
                >
                  <Truck className="h-5 w-5 text-amber-400 mb-1 group-hover:scale-110 transition" />
                  <span className="text-xs font-bold text-white">Volunteer</span>
                  <span className="text-[10px] text-slate-400">Pickup & Handover</span>
                </button>

                <button
                  type="button"
                  onClick={() => handleQuickDemo('admin@foodbridge.org', 'password123')}
                  className="flex flex-col items-center p-3 rounded-xl border border-sky-500/30 bg-sky-500/10 hover:bg-sky-500/20 text-center transition group"
                >
                  <ShieldCheck className="h-5 w-5 text-sky-400 mb-1 group-hover:scale-110 transition" />
                  <span className="text-xs font-bold text-white">Platform Admin</span>
                  <span className="text-[10px] text-slate-400">Review & Monitor</span>
                </button>
              </div>
            </div>

            <div className="relative flex py-2 items-center">
              <div className="flex-grow border-t border-slate-700/60"></div>
              <span className="flex-shrink mx-4 text-xs text-slate-500 uppercase">Or sign in with email</span>
              <div className="flex-grow border-t border-slate-700/60"></div>
            </div>

            {error && <div className="auth-error mt-4" role="alert"><AlertCircle size={18} /><span>{error}</span></div>}

            <form className="auth-form mt-4" onSubmit={handleSubmit}>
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
