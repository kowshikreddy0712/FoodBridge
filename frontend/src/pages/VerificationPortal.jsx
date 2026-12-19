import React, { useEffect, useState } from 'react';
import { Clock, PackageCheck, ShieldCheck } from 'lucide-react';
import api from '../services/api';
import DemoModeNotice from '../components/DemoModeNotice';

export default function VerificationPortal() {
  const [pickups, setPickups] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadPickups = async () => {
    try {
      const response = await api.get('/pickups/assigned');
      setPickups(response.data || []);
      setError('');
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Could not load pickup status.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadPickups();
    const refresh = window.setInterval(loadPickups, 12000);
    return () => window.clearInterval(refresh);
  }, []);

  return (
    <div className="app-dashboard verification-dashboard max-w-5xl mx-auto px-4 py-8 space-y-8">
      <DemoModeNotice />
      <header>
        <p className="eyebrow">PICKUP STATUS</p>
        <h1 className="text-3xl font-extrabold text-white">Handover activity</h1>
        <p className="text-slate-400 mt-2">Track assigned pickups and completed deliveries as their recorded status changes.</p>
      </header>

      {error && <div role="alert" className="auth-error">{error}</div>}
      {loading ? (
        <div className="p-12 text-center text-slate-400">Loading live handover activity...</div>
      ) : pickups.length === 0 ? (
        <div className="glass-card rounded-2xl border border-slate-700/50 p-10 text-center text-slate-400">
          No pickup activity yet. Newly reserved demo food will appear here automatically.
        </div>
      ) : (
        <div className="space-y-4">
          {pickups.map(pickup => (
            <article key={pickup.id} className="glass-card rounded-2xl border border-slate-700/50 p-6 flex flex-col md:flex-row md:items-center md:justify-between gap-5">
              <div>
                <h2 className="text-lg font-bold text-white">{pickup.district} · {pickup.location}</h2>
                <p className="text-sm text-slate-400 mt-1">Pickup #{pickup.id} · Reservation #{pickup.reservationId}</p>
                <p className="text-xs text-slate-500 mt-2">
                  {pickup.scheduledAt
                    ? `Scheduled ${new Date(pickup.scheduledAt).toLocaleString()}`
                    : 'Pickup schedule pending'}
                  {pickup.collectedAt && ` · Collected ${new Date(pickup.collectedAt).toLocaleString()}`}
                </p>
              </div>
              <span className="inline-flex items-center gap-2 rounded-full border border-emerald-500/30 bg-emerald-500/10 px-4 py-2 text-sm font-bold text-emerald-300">
                {pickup.status === 'COLLECTED' ? <PackageCheck size={16} /> : <Clock size={16} />}
                {pickup.status.replaceAll('_', ' ')}
              </span>
            </article>
          ))}
        </div>
      )}
      <p className="flex items-start gap-2 text-xs text-slate-500">
        <ShieldCheck className="h-4 w-4 shrink-0" />
        Demo handovers are simulated locally. This screen reports saved pickup statuses; it does not claim a live two-party OTP verification.
      </p>
    </div>
  );
}
