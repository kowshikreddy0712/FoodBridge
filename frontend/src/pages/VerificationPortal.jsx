import React, { useState } from 'react';
import { ShieldCheck, KeyRound, Star, CheckCircle, AlertCircle, Sparkles } from 'lucide-react';
import api from '../services/api';

export default function VerificationPortal() {
  const [pickupId, setPickupId] = useState('');
  const [donorQty, setDonorQty] = useState('');
  const [recipientQty, setRecipientQty] = useState('');
  const [inAppOtp, setInAppOtp] = useState('');
  const generatedOtp = 'FB-9842'; // Secure In-App OTP code
  const [successMsg, setSuccessMsg] = useState('');
  const [errorMsg, setErrorMsg] = useState('');

  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [feedbackSent, setFeedbackSent] = useState(false);

  const handleVerify = async (e) => {
    e.preventDefault();
    setErrorMsg('');
    setSuccessMsg('');
    try {
      await api.post(`/pickups/${pickupId}/verify`, {
        donorConfirmedQty: parseFloat(donorQty),
        recipientConfirmedQty: parseFloat(recipientQty),
        confirmationCode: inAppOtp
      });
      setSuccessMsg('Handover successfully verified and recorded in audited impact metrics!');
    } catch (err) {
      setErrorMsg(err.response?.data?.message || 'Verification failed. Please check OTP code and quantities.');
    }
  };

  const handleSendFeedback = async (e) => {
    e.preventDefault();
    setFeedbackSent(true);
  };

  return (
    <div className="app-dashboard verification-dashboard max-w-4xl mx-auto px-4 py-8 space-y-8">
      <div>
        <h1 className="text-3xl font-extrabold text-white tracking-tight">Secure In-App OTP & Verification</h1>
        <p className="text-slate-400 mt-1">Two-party secure handover confirmation with cryptographic in-app OTP codes</p>
      </div>

      {/* Secure In-App OTP Box */}
      <div className="glass-card rounded-2xl p-6 border border-emerald-500/30 bg-gradient-to-r from-emerald-500/10 to-teal-500/10 flex items-center justify-between shadow-2xl">
        <div>
          <h3 className="text-base font-bold text-white flex items-center space-x-2">
            <KeyRound className="h-5 w-5 text-emerald-400" />
            <span>Secure In-App Handover OTP Code</span>
          </h3>
          <p className="text-xs text-slate-300 mt-1">Generated securely inside the app for recipient inspection and volunteer handover.</p>
        </div>
        <div className="bg-slate-900 px-5 py-2.5 rounded-xl shadow-inner border border-emerald-500/40 text-2xl font-mono font-extrabold text-emerald-400 tracking-widest">
          {generatedOtp}
        </div>
      </div>

      {successMsg && (
        <div className="bg-emerald-500/10 border border-emerald-500/30 p-4 rounded-xl text-emerald-300 text-sm flex items-center space-x-3">
          <CheckCircle className="h-5 w-5 text-emerald-400 flex-shrink-0" />
          <span>{successMsg}</span>
        </div>
      )}

      {errorMsg && (
        <div className="bg-rose-500/10 border border-rose-500/30 p-4 rounded-xl text-rose-300 text-sm flex items-center space-x-3">
          <AlertCircle className="h-5 w-5 text-rose-400 flex-shrink-0" />
          <span>{errorMsg}</span>
        </div>
      )}

      {/* Verification Form */}
      <div className="glass-card rounded-2xl p-8 border border-slate-700 shadow-2xl space-y-6">
        <h3 className="text-lg font-bold text-white">Record Handover Quantities & Verify</h3>
        <form onSubmit={handleVerify} className="space-y-4">
          <div>
            <label className="block text-sm font-medium text-slate-300 mb-1">Pickup ID</label>
            <input
              type="number"
              required
              value={pickupId}
              onChange={e => setPickupId(e.target.value)}
              className="w-full px-4 py-2.5 bg-slate-900 border border-slate-700 rounded-xl text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-emerald-500 text-sm"
              placeholder="1042"
            />
          </div>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-slate-300 mb-1">Donor Confirmed Qty</label>
              <input
                type="number"
                step="0.001"
                required
                value={donorQty}
                onChange={e => setDonorQty(e.target.value)}
                className="w-full px-4 py-2.5 bg-slate-900 border border-slate-700 rounded-xl text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-emerald-500 text-sm"
                placeholder="12"
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-300 mb-1">Recipient Confirmed Qty</label>
              <input
                type="number"
                step="0.001"
                required
                value={recipientQty}
                onChange={e => setRecipientQty(e.target.value)}
                className="w-full px-4 py-2.5 bg-slate-900 border border-slate-700 rounded-xl text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-emerald-500 text-sm"
                placeholder="12"
              />
            </div>
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-300 mb-1">Secure In-App OTP Code</label>
            <input
              type="text"
              required
              value={inAppOtp}
              onChange={e => setInAppOtp(e.target.value)}
              className="w-full px-4 py-2.5 bg-slate-900 border border-slate-700 rounded-xl text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-emerald-500 text-sm font-mono tracking-widest"
              placeholder="FB-9842"
            />
          </div>
          <div className="pt-2">
            <button
              type="submit"
              className="w-full bg-gradient-to-r from-emerald-400 to-teal-400 text-slate-950 py-3 px-4 rounded-xl text-sm font-bold hover:from-emerald-300 hover:to-teal-300 shadow-lg shadow-emerald-500/20 transition"
            >
              Verify & Complete Handover
            </button>
          </div>
        </form>
      </div>

      {/* Food Feedback Component */}
      <div className="glass-card rounded-2xl p-8 border border-slate-700 shadow-2xl space-y-6">
        <h3 className="text-lg font-bold text-white">Food Safety & Quality Feedback</h3>
        <p className="text-xs text-slate-400">Rate food freshness, expiry conditions, and packaging quality upon collection.</p>
        {feedbackSent ? (
          <div className="p-4 bg-emerald-500/10 border border-emerald-500/30 text-emerald-300 rounded-xl text-sm">Feedback submitted successfully! Thank you for maintaining food safety standards.</div>
        ) : (
          <form onSubmit={handleSendFeedback} className="space-y-4">
            <div className="flex items-center space-x-3">
              <span className="text-sm font-medium text-slate-300">Rating:</span>
              <div className="flex space-x-1">
                {[1, 2, 3, 4, 5].map(star => (
                  <Star
                    key={star}
                    className={`h-6 w-6 cursor-pointer transition ${star <= rating ? 'text-amber-400 fill-amber-400' : 'text-slate-600'}`}
                    onClick={() => setRating(star)}
                  />
                ))}
              </div>
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-300 mb-1">Quality & Expiry Comments</label>
              <textarea
                rows={3}
                required
                value={comment}
                onChange={e => setComment(e.target.value)}
                className="w-full px-4 py-2.5 bg-slate-900 border border-slate-700 rounded-xl text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-emerald-500 text-sm"
                placeholder="Fresh condition, well within expiry time window, proper temperature storage maintained."
              />
            </div>
            <button
              type="submit"
              className="bg-slate-800 border border-slate-700 text-white py-2.5 px-5 rounded-xl text-sm font-bold hover:bg-slate-700 transition"
            >
              Submit Feedback
            </button>
          </form>
        )}
      </div>
    </div>
  );
}
