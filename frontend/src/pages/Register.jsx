import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { AlertCircle, ArrowLeft, ArrowRight, Eye, EyeOff, UtensilsCrossed } from 'lucide-react';
import { getRoleHome } from '../utils/authRoutes';

export default function Register() {
  const [formData, setFormData] = useState({
    name: '',
    email: '',
    password: '',
    confirmPassword: '',
    role: 'DONOR',
    organizationName: '',
    organizationType: 'DONOR_ORG',
    serviceArea: '',
    address: '',
    phone: '',
    contactInfo: ''
  });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const { register } = useAuth();
  const navigate = useNavigate();

  const handleChange = (e) => {
    setFormData({ ...formData, [e.target.name]: e.target.value });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (formData.password.length < 12) {
      setError('Password must be at least 12 characters long.');
      return;
    }
    if (formData.password !== formData.confirmPassword) {
      setError('Passwords do not match.');
      return;
    }
    setError('');
    setLoading(true);
    try {
      const contactInfo = [formData.phone, formData.address].filter(Boolean).join(' · ');
      const user = await register({
        ...formData,
        organizationType: formData.role === 'RECIPIENT' ? 'RECIPIENT_ORG' : 'DONOR_ORG',
        contactInfo,
        email: formData.email.trim()
      });
      navigate(getRoleHome(user.role), { replace: true });
    } catch (err) {
      setError(err.response?.data?.message || err.message || 'Registration failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page auth-register-page">
      <div className="auth-layout">
        <aside className="auth-story-panel">
          <Link to="/" className="auth-brand"><span className="brand-mark"><UtensilsCrossed size={18} /></span>foodbridge<span>.</span></Link>
          <div className="auth-story-copy"><p className="eyebrow eyebrow-light">THERE’S ROOM FOR YOU HERE</p><h1>Bring what<br />you can.<br /><em>It matters.</em></h1><p>Join neighbors, food partners, and community organizations building a better way to share.</p></div>
          <div className="auth-story-foot"><span>ANDHRA PRADESH, INDIA</span><span>PEOPLE-POWERED. COMMUNITY-LED.</span></div>
        </aside>
        <section className="auth-form-side" aria-labelledby="register-title">
          <Link to="/" className="auth-back"><ArrowLeft size={15} /> Back to FoodBridge</Link>
          <div className="auth-card">
            <p className="eyebrow">START WITH A HELLO</p>
            <h2 id="register-title">Join FoodBridge.</h2>
            <p className="auth-intro">Create your account and find your place in the community.</p>
            {error && <div className="auth-error" role="alert"><AlertCircle size={18} /><span>{error}</span></div>}
            <form className="auth-form auth-register-form" onSubmit={handleSubmit}>
              <label htmlFor="register-name">Your name</label>
              <input id="register-name" type="text" name="name" autoComplete="name" required maxLength={100} value={formData.name} onChange={handleChange} placeholder="Your full name" />
              <label htmlFor="register-email">Email address</label>
              <input id="register-email" type="email" name="email" autoComplete="email" required maxLength={100} value={formData.email} onChange={handleChange} placeholder="you@organization.org" />
              <label htmlFor="register-phone">Phone number</label>
              <input id="register-phone" type="tel" name="phone" autoComplete="tel" required maxLength={30} value={formData.phone} onChange={handleChange} placeholder="+91 98765 43210" />
              <label htmlFor="register-role">How would you like to help?</label>
              <select id="register-role" name="role" value={formData.role} onChange={handleChange}>
                <option value="DONOR">Share surplus food</option>
                <option value="RECIPIENT">Find food for my organization</option>
                <option value="VOLUNTEER">Volunteer or help with pickups</option>
              </select>
              {formData.role !== 'VOLUNTEER' && <>
                <label htmlFor="register-organization">Organization name</label>
                <input id="register-organization" type="text" name="organizationName" autoComplete="organization" required maxLength={200} value={formData.organizationName} onChange={handleChange} placeholder="Your organization or community group" />
                <label htmlFor="register-area">Service area <span className="auth-optional">(optional)</span></label>
                <input id="register-area" type="text" name="serviceArea" autoComplete="address-level2" value={formData.serviceArea} onChange={handleChange} placeholder="City or neighborhood" />
                <label htmlFor="register-address">Organization address</label>
                <input id="register-address" type="text" name="address" autoComplete="street-address" required maxLength={255} value={formData.address} onChange={handleChange} placeholder="Street, district, Andhra Pradesh" />
              </>}
              <label htmlFor="register-password">Create a password <span className="auth-optional">12 characters minimum</span></label>
              <div className="auth-input-wrap"><input id="register-password" type={showPassword ? 'text' : 'password'} name="password" autoComplete="new-password" required minLength={12} maxLength={100} value={formData.password} onChange={handleChange} placeholder="At least 12 characters" /><button className="password-toggle" type="button" onClick={() => setShowPassword(!showPassword)} aria-label={showPassword ? 'Hide password' : 'Show password'}>{showPassword ? <EyeOff size={17} /> : <Eye size={17} />}</button></div>
              <label htmlFor="register-confirm-password">Confirm password</label>
              <input id="register-confirm-password" type={showPassword ? 'text' : 'password'} name="confirmPassword" autoComplete="new-password" required minLength={12} maxLength={100} value={formData.confirmPassword} onChange={handleChange} placeholder="Re-enter your password" />
              <button type="submit" disabled={loading} className="auth-submit">{loading ? <><span className="auth-spinner" /> Creating your account…</> : <>Create account <ArrowRight size={17} /></>}</button>
            </form>
            <p className="auth-switch">Already part of the community? <Link to="/login">Sign in <ArrowRight size={14} /></Link></p>
          </div>
          <p className="auth-legal">We’ll use your information to connect you with your local FoodBridge community.</p>
        </section>
      </div>
    </div>
  );
}
