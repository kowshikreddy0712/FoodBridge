import React, { useState, useEffect } from 'react';
import api from '../services/api';
import { MapPin, Flame, Globe2, Sparkles, Activity, ShieldAlert } from 'lucide-react';

export default function HungerMap() {
  const [districts, setDistricts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [selectedDistrict, setSelectedDistrict] = useState(null);

  useEffect(() => {
    api.get('/reports/hunger-map')
      .then(res => {
        setDistricts(res.data);
        if (res.data.length > 0) {
          setSelectedDistrict(res.data[1]); // Default to Vijayawada / NTR
        }
      })
      .catch(err => console.error('Failed to load hunger map', err))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="app-dashboard hunger-dashboard max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      <div className="flex flex-col md:flex-row justify-between items-start md:items-center gap-4">
        <div>
          <h1 className="text-3xl font-extrabold text-white tracking-tight flex items-center space-x-3">
            <Globe2 className="h-8 w-8 text-rose-500 animate-pulse" />
            <span>Andhra Pradesh Animated Glow Heatmap & Hunger Telemetry</span>
          </h1>
          <p className="text-slate-400 mt-1">Real-time glowing intensity heat telemetry across all 26 districts of Andhra Pradesh</p>
        </div>
        <div className="flex items-center space-x-4 text-xs font-bold bg-slate-800/90 px-4 py-2.5 rounded-xl border border-slate-700 shadow-xl">
          <span className="flex items-center space-x-2"><span className="h-3.5 w-3.5 rounded-full bg-rose-500 animate-ping inline-block shadow-lg shadow-rose-500/50"></span><span className="text-rose-400">High Urgency Glow (Red)</span></span>
          <span className="flex items-center space-x-2"><span className="h-3.5 w-3.5 rounded-full bg-amber-400 animate-pulse inline-block shadow-lg shadow-amber-400/50"></span><span className="text-amber-300">Moderate (Yellow)</span></span>
          <span className="flex items-center space-x-2"><span className="h-3.5 w-3.5 rounded-full bg-emerald-400 inline-block shadow-lg shadow-emerald-400/50"></span><span className="text-emerald-300">Stable (Green)</span></span>
        </div>
      </div>

      {loading ? (
        <div className="p-12 text-center text-slate-400">Loading AP animated glow heatmap telemetry...</div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
          {/* Animated Glow Districts Heat Grid */}
          <div className="lg:col-span-2 grid grid-cols-1 sm:grid-cols-2 gap-4">
            {districts.map(d => {
              const isRed = d.hungerStatus === 'RED';
              const isYellow = d.hungerStatus === 'YELLOW';
              const isSelected = selectedDistrict?.district === d.district;

              return (
                <div
                  key={d.district}
                  onClick={() => setSelectedDistrict(d)}
                  className={`glass-card rounded-2xl p-5 cursor-pointer transition transform hover:-translate-y-1.5 shadow-2xl relative overflow-hidden ${
                    isSelected ? 'ring-2 ring-emerald-400' : ''
                  } ${
                    isRed
                      ? 'border-l-4 border-l-rose-500 bg-gradient-to-br from-rose-500/10 via-slate-900/60 to-slate-900/90 shadow-rose-500/10'
                      : isYellow
                      ? 'border-l-4 border-l-amber-400 bg-gradient-to-br from-amber-500/10 via-slate-900/60 to-slate-900/90 shadow-amber-500/10'
                      : 'border-l-4 border-l-emerald-400 bg-gradient-to-br from-emerald-500/10 via-slate-900/60 to-slate-900/90 shadow-emerald-500/10'
                  }`}
                >
                  {/* Glowing background aura */}
                  <div className={`absolute -right-6 -bottom-6 w-28 h-28 rounded-full blur-2xl opacity-20 pointer-events-none ${
                    isRed ? 'bg-rose-500 animate-pulse' : isYellow ? 'bg-amber-400' : 'bg-emerald-400'
                  }`} />

                  <div className="flex justify-between items-start mb-3 relative z-10">
                    <h3 className="text-base font-bold text-white flex items-center space-x-2">
                      <MapPin className={`h-4 w-4 ${isRed ? 'text-rose-400' : isYellow ? 'text-amber-400' : 'text-emerald-400'}`} />
                      <span>{d.district}</span>
                    </h3>
                    <span className={`px-2.5 py-0.5 text-xs font-bold rounded-full ${
                      isRed
                        ? 'bg-rose-500/20 text-rose-300 border border-rose-500/40 animate-pulse'
                        : isYellow
                        ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
                        : 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/40'
                    }`}>
                      {d.hungerStatus} INTENSITY
                    </span>
                  </div>
                  <div className="grid grid-cols-2 gap-2 text-xs text-slate-300 mt-4 pt-3 border-t border-slate-700/50 relative z-10">
                    <div>Active Surplus: <strong className="text-white">{d.activeSurplusListings} listings</strong></div>
                    <div>Meals Delivered: <strong className={isRed ? 'text-rose-400' : 'text-emerald-400'}>{d.verifiedMealsDelivered} meals</strong></div>
                  </div>
                </div>
              );
            })}
          </div>

          {/* District Glow Telemetry Sidebar */}
          <div className="glass-card rounded-2xl p-6 shadow-2xl border border-slate-700 h-fit space-y-6 bg-slate-900/80 backdrop-blur-xl">
            <h3 className="text-lg font-bold text-white flex items-center space-x-2">
              <Activity className="h-5 w-5 text-emerald-400 animate-pulse" />
              <span>AP Regional Heat Telemetry</span>
            </h3>
            {selectedDistrict ? (
              <div className="space-y-4">
                <div className="p-5 bg-gradient-to-r from-slate-900 to-slate-800 rounded-xl border border-slate-700/80 shadow-inner relative overflow-hidden">
                  <div className={`absolute top-0 right-0 w-24 h-24 rounded-full blur-xl opacity-20 ${
                    selectedDistrict.hungerStatus === 'RED' ? 'bg-rose-500 animate-pulse' : 'bg-emerald-400'
                  }`} />
                  <h4 className="font-extrabold text-white text-xl">{selectedDistrict.district}</h4>
                  <p className="text-xs text-slate-400 mt-1 font-mono">Coordinates: {selectedDistrict.latitude}° N, {selectedDistrict.longitude}° E</p>
                </div>
                <div className="space-y-3 text-sm">
                  <div className="flex justify-between py-2 border-b border-slate-700/50">
                    <span className="text-slate-400">Hunger Urgency Level:</span>
                    <strong className={selectedDistrict.hungerStatus === 'RED' ? 'text-rose-400 animate-pulse' : 'text-emerald-400'}>
                      {selectedDistrict.hungerStatus} INTENSITY
                    </strong>
                  </div>
                  <div className="flex justify-between py-2 border-b border-slate-700/50">
                    <span className="text-slate-400">Active Surplus Listings:</span>
                    <span className="font-bold text-white">{selectedDistrict.activeSurplusListings} listings</span>
                  </div>
                  <div className="flex justify-between py-2 border-b border-slate-700/50">
                    <span className="text-slate-400">Verified Meals Delivered:</span>
                    <span className="font-bold text-emerald-400">{selectedDistrict.verifiedMealsDelivered} meals</span>
                  </div>
                  <div className="flex justify-between py-2">
                    <span className="text-slate-400">Relief Status:</span>
                    <span className="font-bold text-teal-300">Active Rescue Operations</span>
                  </div>
                </div>
                <div className="p-4 rounded-xl bg-emerald-500/10 border border-emerald-500/30 text-xs text-emerald-300 flex items-center space-x-3">
                  <Sparkles className="h-5 w-5 text-emerald-400 flex-shrink-0" />
                  <span>Real-time telemetry synced with Andhra Pradesh food-rescue networks.</span>
                </div>
              </div>
            ) : (
              <p className="text-sm text-slate-400">Select any district from the AP glowing heat map to inspect real-time hunger telemetry and active food rescue operations.</p>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
