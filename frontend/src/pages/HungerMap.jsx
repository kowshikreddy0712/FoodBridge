import React, { useState, useEffect } from 'react';
import api from '../services/api';
import { MapPin, Flame, Globe2 } from 'lucide-react';

export default function HungerMap() {
  const [districts, setDistricts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [selectedDistrict, setSelectedDistrict] = useState(null);

  useEffect(() => {
    api.get('/reports/hunger-map')
      .then(res => setDistricts(res.data))
      .catch(err => console.error('Failed to load hunger map', err))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="app-dashboard hunger-dashboard max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      <div className="flex flex-col md:flex-row justify-between items-start md:items-center gap-4">
        <div>
          <h1 className="text-3xl font-extrabold text-white tracking-tight flex items-center space-x-3">
            <Globe2 className="h-8 w-8 text-rose-500 animate-pulse" />
            <span>Andhra Pradesh Hunger & Surplus Telemetry</span>
          </h1>
          <p className="text-slate-400 mt-1">Real-time district-level monitoring across all 26 districts of AP</p>
        </div>
        <div className="flex items-center space-x-4 text-xs font-bold bg-slate-800/80 px-4 py-2 rounded-xl border border-slate-700">
          <span className="flex items-center space-x-1.5"><span className="h-3 w-3 rounded-full bg-rose-500 animate-ping inline-block"></span><span className="text-rose-400">High Urgency (Red)</span></span>
          <span className="flex items-center space-x-1.5"><span className="h-3 w-3 rounded-full bg-amber-400 inline-block"></span><span className="text-amber-300">Moderate (Yellow)</span></span>
          <span className="flex items-center space-x-1.5"><span className="h-3 w-3 rounded-full bg-emerald-400 inline-block"></span><span className="text-emerald-300">Stable (Green)</span></span>
        </div>
      </div>

      {loading ? (
        <div className="p-12 text-center text-slate-400">Loading AP Hunger Map telemetry...</div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          {/* Districts Grid */}
          <div className="lg:col-span-2 grid grid-cols-1 md:grid-cols-2 gap-4">
            {districts.map(d => {
              const isRed = d.hungerStatus === 'RED';
              const isYellow = d.hungerStatus === 'YELLOW';
              return (
                <div
                  key={d.district}
                  onClick={() => setSelectedDistrict(d)}
                  className={`glass-card rounded-2xl p-5 cursor-pointer transition transform hover:-translate-y-1 shadow-xl ${
                    isRed ? 'border-l-4 border-l-rose-500 bg-rose-500/5' : isYellow ? 'border-l-4 border-l-amber-400' : 'border-l-4 border-l-emerald-400'
                  }`}
                >
                  <div className="flex justify-between items-start mb-3">
                    <h3 className="text-lg font-bold text-white flex items-center space-x-2">
                      <MapPin className="h-4 w-4 text-emerald-400" />
                      <span>{d.district}</span>
                    </h3>
                    <span className={`px-2.5 py-0.5 text-xs font-bold rounded-full ${
                      isRed ? 'bg-rose-500/20 text-rose-300 border border-rose-500/30 animate-pulse' : isYellow ? 'bg-amber-500/20 text-amber-300 border border-amber-500/30' : 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/30'
                    }`}>
                      {d.hungerStatus}
                    </span>
                  </div>
                  <div className="grid grid-cols-2 gap-2 text-sm text-slate-300 mt-3 pt-3 border-t border-slate-700/50">
                    <div>Active Surplus: <strong className="text-white">{d.activeSurplusListings}</strong></div>
                    <div>Meals Delivered: <strong className="text-emerald-400">{d.verifiedMealsDelivered}</strong></div>
                  </div>
                </div>
              );
            })}
          </div>

          {/* District Details Sidebar */}
          <div className="glass-card rounded-2xl p-6 shadow-2xl border border-slate-700 h-fit space-y-6">
            <h3 className="text-lg font-bold text-white flex items-center space-x-2">
              <Flame className="h-5 w-5 text-rose-500 animate-pulse" />
              <span>Regional Focus</span>
            </h3>
            {selectedDistrict ? (
              <div className="space-y-4">
                <div className="p-4 bg-slate-900/60 rounded-xl border border-slate-700/50">
                  <h4 className="font-bold text-white text-xl">{selectedDistrict.district} District</h4>
                  <p className="text-xs text-slate-400 mt-1">GPS: {selectedDistrict.latitude}, {selectedDistrict.longitude}</p>
                </div>
                <div className="space-y-3 text-sm">
                  <div className="flex justify-between py-2 border-b border-slate-700/50">
                    <span className="text-slate-400">Hunger Urgency Level:</span>
                    <strong className={selectedDistrict.hungerStatus === 'RED' ? 'text-rose-400' : 'text-emerald-400'}>
                      {selectedDistrict.hungerStatus}
                    </strong>
                  </div>
                  <div className="flex justify-between py-2 border-b border-slate-700/50">
                    <span className="text-slate-400">Active Surplus Listings:</span>
                    <span className="font-bold text-white">{selectedDistrict.activeSurplusListings}</span>
                  </div>
                  <div className="flex justify-between py-2">
                    <span className="text-slate-400">Verified Meals Delivered:</span>
                    <span className="font-bold text-emerald-400">{selectedDistrict.verifiedMealsDelivered}</span>
                  </div>
                </div>
              </div>
            ) : (
              <p className="text-sm text-slate-400">Select any district from the AP map grid to inspect regional hunger telemetry and active food rescue operations.</p>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
