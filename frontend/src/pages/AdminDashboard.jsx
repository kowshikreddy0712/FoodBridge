import React, { useEffect, useState } from 'react';
import api from '../services/api';
import { ShieldCheck, Users, Building2, UtensilsCrossed, PackageCheck, Search, Ban, CheckCircle } from 'lucide-react';
import DemoModeNotice from '../components/DemoModeNotice';

export default function AdminDashboard() {
  const [stats, setStats] = useState(null);
  const [organizations, setOrganizations] = useState([]);
  const [users, setUsers] = useState([]);
  const [audit, setAudit] = useState([]);
  const [reservations, setReservations] = useState([]);
  const [pickups, setPickups] = useState([]);
  const [search, setSearch] = useState('');
  const [role, setRole] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = async () => {
    setLoading(true);
    setError('');
    try {
      const [statsRes, orgRes, usersRes, auditRes, reservationsRes, pickupsRes] = await Promise.all([
        api.get('/admin/stats'),
        api.get('/organizations?size=50'),
        api.get(`/admin/users?size=50${role ? `&role=${role}` : ''}${search ? `&search=${encodeURIComponent(search)}` : ''}`),
        api.get('/admin/audit?size=30'),
        api.get('/reservations/mine?size=30'),
        api.get('/pickups/assigned')
      ]);
      setStats(statsRes.data);
      setOrganizations(orgRes.data.items || orgRes.data.content || []);
      setUsers(usersRes.data.items || []);
      setAudit(auditRes.data.items || []);
      setReservations(reservationsRes.data.items || []);
      setPickups(pickupsRes.data || []);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load admin dashboard');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
    const refresh = window.setInterval(load, 12000);
    return () => window.clearInterval(refresh);
  }, []);

  const verifyOrganization = async (id, status) => {
    const reason = status === 'REJECTED'
      ? window.prompt('Reason for rejecting this organization:')
      : 'Organization verification approved';
    if (status === 'REJECTED' && !reason) return;
    try {
      await api.patch(`/organizations/${id}/verification`, { status, reason });
      await load();
    } catch (err) {
      setError(err.response?.data?.message || 'Verification update failed');
    }
  };

  const updateUserStatus = async (id, status) => {
    try {
      await api.patch(`/admin/users/${id}/status`, { status });
      await load();
    } catch (err) {
      setError(err.response?.data?.message || 'User status update failed');
    }
  };

  const cards = stats ? [
    ['Users', stats.totalUsers, Users],
    ['Organizations', stats.totalOrganizations, Building2],
    ['Pending', stats.pendingOrganizations, ShieldCheck],
    ['Listings', stats.totalListings, UtensilsCrossed],
    ['Available', stats.availableListings, PackageCheck],
    ['Reservations', stats.totalReservations, CheckCircle],
    ['Verified deliveries', stats.completedPickups, CheckCircle],
    ['Verified quantity', stats.verifiedQuantity, PackageCheck]
  ] : [];

  return (
    <div className="app-dashboard admin-dashboard max-w-7xl mx-auto px-4 py-8 space-y-8">
      <DemoModeNotice />
      <div>
        <h1 className="text-3xl font-extrabold text-white">Platform Administration</h1>
        <p className="text-slate-400 mt-1">Verify organizations, manage users, and monitor platform activity.</p>
      </div>
      {error && <div role="alert" className="auth-error">{error}</div>}
      {loading ? <div className="p-12 text-center text-slate-400">Loading platform data...</div> : (
        <>
          <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-6 gap-4">
            {cards.map(([label, value, Icon]) => (
              <div key={label} className="glass-card rounded-2xl p-5 border border-slate-700/50">
                <Icon className="h-5 w-5 text-emerald-400 mb-3" />
                <div className="text-2xl font-bold text-white">{value ?? 0}</div>
                <div className="text-xs text-slate-400 mt-1">{label}</div>
              </div>
            ))}
          </div>

          <section className="glass-card rounded-2xl border border-slate-700/50 overflow-hidden">
            <div className="px-6 py-5 border-b border-slate-700/50">
              <h2 className="text-lg font-bold text-white">Live orders and deliveries</h2>
            </div>
            <div className="grid lg:grid-cols-2 divide-y lg:divide-y-0 lg:divide-x divide-slate-700/50">
              <div className="p-6 space-y-3">
                <h3 className="text-sm font-bold text-slate-300">Reservations</h3>
                {reservations.map(item => (
                  <div key={item.id} className="flex items-center justify-between gap-3 rounded-xl bg-slate-900/40 px-4 py-3">
                    <div><p className="text-sm font-semibold text-white">{item.listingTitle?.replace(/^\[DEMO\]\s*/, '')}</p><p className="text-xs text-slate-400">{item.requestedQty} {item.unit}</p></div>
                    <span className="text-xs text-emerald-300">{item.status.replaceAll('_', ' ')}</span>
                  </div>
                ))}
                {reservations.length === 0 && <p className="text-sm text-slate-500">No reservations yet.</p>}
              </div>
              <div className="p-6 space-y-3">
                <h3 className="text-sm font-bold text-slate-300">Volunteer pickups</h3>
                {pickups.map(item => (
                  <div key={item.id} className="flex items-center justify-between gap-3 rounded-xl bg-slate-900/40 px-4 py-3">
                    <div><p className="text-sm font-semibold text-white">{item.district} · {item.location}</p><p className="text-xs text-slate-400">Reservation #{item.reservationId}</p></div>
                    <span className="text-xs text-amber-300">{item.status.replaceAll('_', ' ')}</span>
                  </div>
                ))}
                {pickups.length === 0 && <p className="text-sm text-slate-500">No pickup tasks yet.</p>}
              </div>
            </div>
          </section>

          <section className="glass-card rounded-2xl border border-slate-700/50 overflow-hidden">
            <div className="px-6 py-5 border-b border-slate-700/50 flex items-center justify-between">
              <h2 className="text-lg font-bold text-white">Organization verification</h2>
              <span className="text-xs text-slate-400">{organizations.length} organizations</span>
            </div>
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-slate-700/50">
                <thead><tr>{['Organization','Type','Status','Actions'].map(h => <th key={h} className="px-6 py-3 text-left text-xs text-slate-400 uppercase">{h}</th>)}</tr></thead>
                <tbody className="divide-y divide-slate-700/40">
                  {organizations.map(org => (
                    <tr key={org.id}>
                      <td className="px-6 py-4"><div className="text-sm font-bold text-white">{org.name}</div><div className="text-xs text-slate-400">{org.serviceArea || org.contactInfo || 'No details'}</div></td>
                      <td className="px-6 py-4 text-sm text-slate-300">{org.type}</td>
                      <td className="px-6 py-4"><span className="text-xs px-2 py-1 rounded-full border border-slate-600 text-slate-300">{org.verificationStatus}</span></td>
                      <td className="px-6 py-4 space-x-2">
                        <button onClick={() => verifyOrganization(org.id, 'APPROVED')} className="text-xs px-3 py-1.5 rounded-lg bg-emerald-500/20 text-emerald-300 border border-emerald-500/30">Approve</button>
                        <button onClick={() => verifyOrganization(org.id, 'REJECTED')} className="text-xs px-3 py-1.5 rounded-lg bg-rose-500/20 text-rose-300 border border-rose-500/30">Reject</button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>

          <section className="glass-card rounded-2xl border border-slate-700/50 p-6 space-y-4">
            <div className="flex flex-col md:flex-row gap-3 md:items-center md:justify-between">
              <h2 className="text-lg font-bold text-white">Users</h2>
              <div className="flex gap-2">
                <div className="auth-input-wrap"><Search className="h-4 w-4" /><input value={search} onChange={e => setSearch(e.target.value)} placeholder="Search name or email" /></div>
                <select value={role} onChange={e => setRole(e.target.value)} className="rounded-xl bg-slate-900 border border-slate-700 px-3 text-sm text-white"><option value="">All roles</option>{['ADMIN','DONOR','RECIPIENT','VOLUNTEER'].map(r => <option key={r}>{r}</option>)}</select>
                <button onClick={load} className="px-4 rounded-xl bg-slate-800 border border-slate-700 text-sm text-white">Search</button>
              </div>
            </div>
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-slate-700/50">
                <tbody className="divide-y divide-slate-700/40">{users.map(user => (
                  <tr key={user.id}>
                    <td className="px-4 py-3"><div className="text-sm font-bold text-white">{user.name}</div><div className="text-xs text-slate-400">{user.email}</div></td>
                    <td className="px-4 py-3 text-sm text-slate-300">{user.role}</td>
                    <td className="px-4 py-3 text-sm text-slate-300">{user.status}</td>
                    <td className="px-4 py-3 text-right">
                      {user.status === 'ACTIVE'
                        ? <button onClick={() => updateUserStatus(user.id, 'DISABLED')} className="text-xs px-3 py-1.5 rounded-lg bg-rose-500/20 text-rose-300 border border-rose-500/30"><Ban className="h-3 w-3 inline mr-1" />Disable</button>
                        : <button onClick={() => updateUserStatus(user.id, 'ACTIVE')} className="text-xs px-3 py-1.5 rounded-lg bg-emerald-500/20 text-emerald-300 border border-emerald-500/30">Enable</button>}
                    </td>
                  </tr>
                ))}</tbody>
              </table>
            </div>
          </section>

          <section className="glass-card rounded-2xl border border-slate-700/50 p-6">
            <h2 className="text-lg font-bold text-white mb-4">Recent audit events</h2>
            <div className="space-y-2">
              {audit.map(event => <div key={event.id} className="flex justify-between gap-4 rounded-xl border border-slate-700/40 bg-slate-900/30 px-4 py-3 text-sm"><span className="text-slate-300"><strong className="text-white">{event.action}</strong> · {event.entityType} #{event.entityId}</span><span className="text-xs text-slate-500">{new Date(event.createdAt).toLocaleString()}</span></div>)}
              {audit.length === 0 && <p className="text-sm text-slate-400">No audit events yet.</p>}
            </div>
          </section>
        </>
      )}
    </div>
  );
}
