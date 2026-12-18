import React, { useState, useEffect } from 'react';
import api from '../services/api';
import { Building2, Award, ShieldCheck, Leaf, Droplets, TrendingUp, Download, Sparkles } from 'lucide-react';

export default function SponsorDashboard() {
  const [sponsors, setSponsors] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api.get('/reports/sponsor')
      .then(res => setSponsors(res.data))
      .catch(err => console.error('Failed to load sponsor ESG metrics', err))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="app-dashboard sponsor-dashboard max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      <div className="flex flex-col md:flex-row justify-between items-start md:items-center gap-4">
        <div>
          <h1 className="text-3xl font-extrabold text-white tracking-tight flex items-center space-x-3">
            <Building2 className="h-8 w-8 text-emerald-400" />
            <span>Corporate ESG & Sponsor Impact Dashboard</span>
          </h1>
          <p className="text-slate-400 mt-1">Enterprise matching, carbon offsets, water savings, and tax-deductible surplus food contributions</p>
        </div>
        <div className="flex items-center space-x-3 bg-slate-800 px-4 py-2 rounded-xl border border-slate-700 text-xs font-bold text-emerald-300">
          <Sparkles className="h-4 w-4 text-emerald-400" />
          <span>Verified ESG Reporting Standards</span>
        </div>
      </div>

      {loading ? (
        <div className="p-12 text-center text-slate-400">Loading enterprise sponsor metrics...</div>
      ) : sponsors.length === 0 ? (
        <div className="p-12 text-center text-slate-400 glass-card rounded-2xl border border-slate-700">
          No sponsor data available.
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
          {sponsors.map(s => (
            <div key={s.partnerName} className="glass-card rounded-2xl p-6 border border-slate-700/50 shadow-2xl flex flex-col justify-between space-y-6">
              <div>
                <div className="flex justify-between items-start mb-3">
                  <h3 className="text-lg font-bold text-white">{s.partnerName}</h3>
                  <span className="bg-emerald-500/20 text-emerald-300 text-xs px-2.5 py-1 rounded-full font-bold border border-emerald-500/30">
                    {s.esgBadge}
                  </span>
                </div>
                <p className="text-xs text-slate-400 mb-6">{s.category}</p>

                <div className="space-y-3 text-sm text-slate-300">
                  <div className="flex justify-between py-1.5 border-b border-slate-700/50">
                    <span className="text-slate-400">Total Surplus Donated:</span>
                    <strong className="text-white">{s.totalSurplusDonatedKg} kg</strong>
                  </div>
                  <div className="flex justify-between py-1.5 border-b border-slate-700/50">
                    <span className="text-slate-400">Meals Provided:</span>
                    <strong className="text-emerald-400">{s.totalMealsProvided.toLocaleString()} meals</strong>
                  </div>
                  <div className="flex justify-between py-1.5 border-b border-slate-700/50">
                    <span className="text-slate-400 flex items-center space-x-1"><Leaf className="h-4 w-4 text-emerald-400 mr-1" /><span>CO₂ Offset:</span></span>
                    <strong className="text-emerald-300">{s.carbonOffsetKgCo2.toLocaleString()} kg</strong>
                  </div>
                  <div className="flex justify-between py-1.5 border-b border-slate-700/50">
                    <span className="text-slate-400 flex items-center space-x-1"><Droplets className="h-4 w-4 text-teal-400 mr-1" /><span>Water Saved:</span></span>
                    <strong className="text-teal-300">{s.waterSavedLiters.toLocaleString()} L</strong>
                  </div>
                  <div className="flex justify-between py-1.5">
                    <span className="text-slate-400">Tax Deductible Value:</span>
                    <strong className="text-amber-400">₹{s.estimatedTaxDeductibleValueInr.toLocaleString()}</strong>
                  </div>
                </div>
              </div>
              <button
                onClick={() => alert(`Downloading official ESG CSR Certificate for ${s.partnerName}`)}
                className="w-full bg-slate-800 hover:bg-slate-700 text-white py-2.5 px-4 rounded-xl text-sm font-bold border border-slate-700 transition flex items-center justify-center space-x-2"
              >
                <Download className="h-4 w-4 text-emerald-400" />
                <span>Download CSR Certificate</span>
              </button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
