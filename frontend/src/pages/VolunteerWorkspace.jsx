import React, { useState, useEffect } from 'react';
import api from '../services/api';
import { Truck, MapPin, Navigation, CheckCircle, Clock, Sparkles, Route } from 'lucide-react';
import DemoModeNotice from '../components/DemoModeNotice';

export default function VolunteerWorkspace() {
  const [pickups, setPickups] = useState([]);
  const [routeInfo, setRouteInfo] = useState(null);
  const [loading, setLoading] = useState(true);
  const [optimizing, setOptimizing] = useState(false);

  const fetchPickups = async () => {
    try {
      const res = await api.get('/pickups/assigned');
      setPickups(res.data);
    } catch (err) {
      console.error('Failed to load assigned pickups', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchPickups();
    const refresh = window.setInterval(fetchPickups, 12000);
    return () => window.clearInterval(refresh);
  }, []);

  const handleOptimizeRoute = async () => {
    setOptimizing(true);
    try {
      const res = await api.post('/pickups/optimize-route');
      setRouteInfo(res.data);
      if (res.data.optimizedStops) {
        setPickups(res.data.optimizedStops);
      }
    } catch (err) {
      alert('Failed to optimize route');
    } finally {
      setOptimizing(false);
    }
  };

  return (
    <div className="app-dashboard volunteer-dashboard max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      <DemoModeNotice />
      <div className="flex flex-col md:flex-row justify-between items-start md:items-center gap-4">
        <div>
          <h1 className="text-3xl font-extrabold text-white tracking-tight flex items-center space-x-3">
            <Truck className="h-8 w-8 text-amber-400" />
            <span>Volunteer & Route Optimization Hub</span>
          </h1>
          <p className="text-slate-400 mt-1">Manage assigned pickups and compute AI-optimized multi-stop transit routes across Andhra Pradesh</p>
        </div>
        <button
          onClick={handleOptimizeRoute}
          disabled={optimizing}
          className="flex items-center space-x-2 bg-gradient-to-r from-amber-400 to-orange-400 text-slate-950 px-5 py-2.5 rounded-xl font-bold hover:from-amber-300 hover:to-orange-300 shadow-lg shadow-amber-500/20 transition transform active:scale-95"
        >
          <Route className="h-5 w-5" />
          <span>{optimizing ? 'Computing Route...' : 'Optimize Transit Route'}</span>
        </button>
      </div>

      {routeInfo && (
        <div className="glass-card rounded-2xl p-6 border border-amber-500/40 bg-gradient-to-r from-amber-500/10 to-orange-500/10 shadow-2xl flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
          <div>
            <h3 className="text-base font-bold text-white flex items-center space-x-2">
              <Sparkles className="h-5 w-5 text-amber-400" />
              <span>AI Route Optimization Summary</span>
            </h3>
            <p className="text-xs text-slate-300 mt-1">{routeInfo.summary}</p>
          </div>
          <div className="flex items-center space-x-6 text-sm">
            <div className="bg-slate-900 px-4 py-2 rounded-xl border border-slate-700">
              Total Distance: <strong className="text-amber-400">{routeInfo.totalDistanceKm} km</strong>
            </div>
            <div className="bg-slate-900 px-4 py-2 rounded-xl border border-slate-700">
              Estimated Time: <strong className="text-emerald-400">{routeInfo.totalEstimatedMinutes} mins</strong>
            </div>
          </div>
        </div>
      )}

      {loading ? (
        <div className="p-12 text-center text-slate-400">Loading assigned pickup stops...</div>
      ) : pickups.length === 0 ? (
        <div className="p-12 text-center text-slate-400 glass-card rounded-2xl border border-slate-700">
          No active pickup stops assigned currently.
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
          {pickups.map((p, index) => (
            <div key={p.id} className="glass-card rounded-2xl p-6 border border-slate-700/50 shadow-xl relative overflow-hidden flex flex-col justify-between">
              <div className="absolute top-4 right-4 bg-slate-900/80 text-amber-400 text-xs font-mono font-bold px-3 py-1 rounded-full border border-amber-500/30">
                Stop #{index + 1}
              </div>
              <div>
                <div className="flex items-center space-x-2 mb-2">
                  <MapPin className="h-5 w-5 text-emerald-400" />
                  <h3 className="text-lg font-bold text-white">{p.district}</h3>
                </div>
                <p className="text-sm text-slate-300 mb-4">{p.location}</p>
                <div className="space-y-2 text-xs text-slate-400 pt-3 border-t border-slate-700/50">
                  <div>Status: <span className="font-bold text-emerald-400">{p.status}</span></div>
                  <div>Pickup: <strong className="text-white">{p.scheduledAt ? new Date(p.scheduledAt).toLocaleString() : 'Schedule pending'}</strong></div>
                </div>
              </div>
              <div className="mt-6">
                <a
                  href={`https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(p.location + ' ' + p.district + ' Andhra Pradesh')}`}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="w-full flex items-center justify-center space-x-2 bg-slate-800 hover:bg-slate-700 text-white py-2.5 px-4 rounded-xl text-sm font-bold border border-slate-700 transition"
                >
                  <Navigation className="h-4 w-4 text-emerald-400" />
                  <span>Navigate via Maps</span>
                </a>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
