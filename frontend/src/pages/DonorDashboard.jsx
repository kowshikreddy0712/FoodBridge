import React, { useState, useEffect } from 'react';
import api from '../services/api';
import { Package, Plus, AlertTriangle, CheckCircle, Clock, Sparkles } from 'lucide-react';
import { andhraPradeshDistricts } from '../data/andhraPradeshDistricts';
import DemoModeNotice from '../components/DemoModeNotice';

export default function DonorDashboard() {
  const [listings, setListings] = useState([]);
  const [reservations, setReservations] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showModal, setShowModal] = useState(false);
  const [formData, setFormData] = useState({
    title: '',
    category: '',
    quantity: '',
    unit: 'KG',
    expiryAt: '',
    storageNotes: '',
    allergenStatus: 'NONE_DECLARED',
    allergens: '',
    pickupArea: '',
    pickupDistrict: '',
    pickupAddress: '',
    donorAttested: true,
    publishNow: true
  });

  const fetchListings = async () => {
    try {
      const res = await api.get('/listings/mine?size=50');
      setListings(res.data.items || []);
    } catch (err) {
      console.error('Failed to load listings', err);
    } finally {
      setLoading(false);
    }
  };

  const fetchReservations = async () => {
    try {
      const res = await api.get('/reservations/mine?size=50');
      setReservations(res.data.items || []);
    } catch (err) {
      console.error('Failed to load donor reservation history', err);
    }
  };

  useEffect(() => {
    fetchListings();
    fetchReservations();
    const refresh = window.setInterval(() => {
      fetchListings();
      fetchReservations();
    }, 12000);
    return () => window.clearInterval(refresh);
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await api.post('/listings', {
        ...formData,
        quantity: parseFloat(formData.quantity),
        expiryAt: new Date(formData.expiryAt).toISOString()
      });
      setShowModal(false);
      fetchListings();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to create listing');
    }
  };

  return (
    <div className="app-dashboard donor-dashboard max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      <DemoModeNotice />
      <div className="flex flex-col md:flex-row justify-between items-start md:items-center gap-4">
        <div>
          <h1 className="text-3xl font-extrabold text-white tracking-tight">Donor Hub</h1>
          <p className="text-slate-400 mt-1">Manage surplus food listings and guarantee safe community handover</p>
        </div>
        <button
          onClick={() => setShowModal(true)}
          className="flex items-center space-x-2 bg-gradient-to-r from-emerald-400 to-teal-400 text-slate-950 px-5 py-2.5 rounded-xl font-bold hover:from-emerald-300 hover:to-teal-300 shadow-lg shadow-emerald-500/20 transition transform active:scale-95"
        >
          <Plus className="h-5 w-5" />
          <span>New Surplus Listing</span>
        </button>
      </div>

      <section className="glass-card rounded-2xl border border-slate-700/50 overflow-hidden">
        <div className="px-6 py-5 border-b border-slate-700/50 flex items-center justify-between">
          <h2 className="text-lg font-bold text-white">Orders and delivery progress</h2>
          <span className="text-xs text-slate-400">{reservations.length} records · refreshes automatically</span>
        </div>
        {reservations.length === 0 ? (
          <p className="p-6 text-sm text-slate-400">Recipient reservations and demo deliveries will appear here.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-700/50">
              <thead><tr>{['Listing','Quantity','Status','Order date','Pickup time'].map(label => <th key={label} className="px-6 py-3 text-left text-xs text-slate-400 uppercase">{label}</th>)}</tr></thead>
              <tbody className="divide-y divide-slate-700/40">
                {reservations.map(reservation => (
                  <tr key={reservation.id}>
                    <td className="px-6 py-4 text-sm font-bold text-white">{reservation.listingTitle?.replace(/^\[DEMO\]\s*/, '')}</td>
                    <td className="px-6 py-4 text-sm text-slate-300">{reservation.requestedQty} {reservation.unit}</td>
                    <td className="px-6 py-4"><span className="rounded-full border border-emerald-500/30 bg-emerald-500/10 px-3 py-1 text-xs text-emerald-300">{reservation.status.replaceAll('_', ' ')}</span></td>
                    <td className="px-6 py-4 text-sm text-slate-400">{new Date(reservation.createdAt).toLocaleDateString()}</td>
                    <td className="px-6 py-4 text-sm text-slate-400">{reservation.pickupSlotAt ? new Date(reservation.pickupSlotAt).toLocaleString() : 'Awaiting schedule'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {/* Listings Table Card */}
      <div className="glass-card rounded-2xl overflow-hidden border border-slate-700/50 shadow-2xl">
        <div className="px-6 py-5 border-b border-slate-700/50 bg-slate-800/40 flex items-center justify-between">
          <h3 className="text-lg font-bold text-white">Your food listings and history</h3>
          <span className="text-xs bg-emerald-500/20 text-emerald-300 px-3 py-1 rounded-full font-bold border border-emerald-500/30">
            {listings.length} Listings
          </span>
        </div>
        {loading ? (
          <div className="p-12 text-center text-slate-400">Loading surplus inventory...</div>
        ) : listings.length === 0 ? (
          <div className="p-12 text-center text-slate-400">No surplus listings created yet. Click 'New Surplus Listing' to get started.</div>
        ) : (
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-700/50">
              <thead className="bg-slate-900/50">
                <tr>
                  <th className="px-6 py-4 text-left text-xs font-semibold text-slate-400 uppercase tracking-wider">Title / Category</th>
                  <th className="px-6 py-4 text-left text-xs font-semibold text-slate-400 uppercase tracking-wider">Quantity</th>
                  <th className="px-6 py-4 text-left text-xs font-semibold text-slate-400 uppercase tracking-wider">Status</th>
                  <th className="px-6 py-4 text-left text-xs font-semibold text-slate-400 uppercase tracking-wider">Expiry Deadline</th>
                  <th className="px-6 py-4 text-left text-xs font-semibold text-slate-400 uppercase tracking-wider">Area</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-700/40 bg-slate-800/20">
                {listings.map(l => (
                  <tr key={l.id} className="hover:bg-slate-800/50 transition">
                    <td className="px-6 py-4 whitespace-nowrap">
                      <div className="text-sm font-bold text-white">{l.title.replace(/^\[DEMO\]\s*/, '')}</div>
                      <div className="text-xs text-slate-400">{l.category}</div>
                    </td>
                    <td className="px-6 py-4 whitespace-nowrap text-sm text-slate-200 font-semibold">
                      {l.quantity} {l.unit} <span className="text-xs text-emerald-400 font-normal">(Res: {l.reservedQty})</span>
                    </td>
                    <td className="px-6 py-4 whitespace-nowrap">
                      <span className={`px-3 py-1 inline-flex text-xs font-bold rounded-full ${
                        l.status === 'AVAILABLE' ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/30' : 'bg-slate-700 text-slate-300'
                      }`}>
                        {l.status}
                      </span>
                    </td>
                    <td className="px-6 py-4 whitespace-nowrap text-sm text-slate-300 flex items-center space-x-1.5 pt-5">
                      <Clock className="h-4 w-4 text-amber-400" />
                      <span>{new Date(l.expiryAt).toLocaleString()}</span>
                    </td>
                    <td className="px-6 py-4 whitespace-nowrap text-sm text-slate-300">
                      {l.pickupDistrict ? `${l.pickupDistrict} · ` : ''}{l.pickupArea || 'Andhra Pradesh'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Modal for Creating Listing */}
      {showModal && (
        <div className="fixed inset-0 bg-slate-950/80 backdrop-blur-sm flex items-center justify-center p-4 z-50">
          <div className="glass-card rounded-2xl max-w-lg w-full p-8 shadow-2xl border border-slate-700">
            <h3 className="text-xl font-bold text-white mb-4">Create Surplus Food Listing</h3>
            <form onSubmit={handleCreate} className="space-y-4">
              <div>
                <label className="block text-sm font-medium text-slate-300 mb-1">Title</label>
                <input
                  type="text"
                  required
                  value={formData.title}
                  onChange={e => setFormData({ ...formData, title: e.target.value })}
                  className="w-full px-4 py-2.5 bg-slate-900 border border-slate-700 rounded-xl text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-emerald-500 text-sm"
                  placeholder="Fresh Sourdough Bread & Pastries"
                />
              </div>
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="block text-sm font-medium text-slate-300 mb-1">Category</label>
                  <input
                    type="text"
                    required
                    value={formData.category}
                    onChange={e => setFormData({ ...formData, category: e.target.value })}
                    className="w-full px-4 py-2.5 bg-slate-900 border border-slate-700 rounded-xl text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-emerald-500 text-sm"
                    placeholder="Bakery"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-slate-300 mb-1">Unit</label>
                  <select
                    value={formData.unit}
                    onChange={e => setFormData({ ...formData, unit: e.target.value })}
                    className="w-full px-4 py-2.5 bg-slate-900 border border-slate-700 rounded-xl text-white focus:outline-none focus:ring-2 focus:ring-emerald-500 text-sm"
                  >
                    <option value="KG">KG</option>
                    <option value="PORTION">Portion</option>
                    <option value="L">Litres</option>
                    <option value="PIECE">Pieces</option>
                  </select>
                </div>
              </div>
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="block text-sm font-medium text-slate-300 mb-1">Quantity</label>
                  <input
                    type="number"
                    step="0.001"
                    required
                    value={formData.quantity}
                    onChange={e => setFormData({ ...formData, quantity: e.target.value })}
                    className="w-full px-4 py-2.5 bg-slate-900 border border-slate-700 rounded-xl text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-emerald-500 text-sm"
                    placeholder="25.0"
                  />
                </div>
                <div>
                  <label className="block text-sm font-medium text-slate-300 mb-1">Pickup Deadline</label>
                  <input
                    type="datetime-local"
                    required
                    value={formData.expiryAt}
                    onChange={e => setFormData({ ...formData, expiryAt: e.target.value })}
                    className="w-full px-4 py-2.5 bg-slate-900 border border-slate-700 rounded-xl text-white focus:outline-none focus:ring-2 focus:ring-emerald-500 text-sm"
                  />
                </div>
              </div>
              <div>
                <label className="block text-sm font-medium text-slate-300 mb-1">District</label>
                <select
                  required
                  value={formData.pickupDistrict}
                  onChange={e => setFormData({ ...formData, pickupDistrict: e.target.value })}
                  className="w-full px-4 py-2.5 bg-slate-900 border border-slate-700 rounded-xl text-white focus:outline-none focus:ring-2 focus:ring-emerald-500 text-sm"
                >
                  <option value="">Select an Andhra Pradesh district</option>
                  {andhraPradeshDistricts.map(district => <option key={district} value={district}>{district}</option>)}
                </select>
                <p className="mt-1 text-xs text-slate-400">This district is used to match your available food with reported local needs.</p>
              </div>
              <div>
                <label className="block text-sm font-medium text-slate-300 mb-1">Pickup Area / Region in AP</label>
                <input
                  type="text"
                  required
                  value={formData.pickupArea}
                  onChange={e => setFormData({ ...formData, pickupArea: e.target.value })}
                  className="w-full px-4 py-2.5 bg-slate-900 border border-slate-700 rounded-xl text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-emerald-500 text-sm"
                  placeholder="Vijayawada Central / Benz Circle"
                />
              </div>
              <div>
                <label className="block text-sm font-medium text-slate-300 mb-1">Allergen Status</label>
                <select
                  value={formData.allergenStatus}
                  onChange={e => setFormData({ ...formData, allergenStatus: e.target.value })}
                  className="w-full px-4 py-2.5 bg-slate-900 border border-slate-700 rounded-xl text-white focus:outline-none focus:ring-2 focus:ring-emerald-500 text-sm"
                >
                  <option value="NONE_DECLARED">None Declared</option>
                  <option value="DECLARED">Declared</option>
                  <option value="UNKNOWN">Unknown</option>
                </select>
              </div>
              <div className="flex justify-end space-x-3 pt-4">
                <button
                  type="button"
                  onClick={() => setShowModal(false)}
                  className="px-4 py-2.5 bg-slate-800 border border-slate-700 rounded-xl text-sm font-medium text-slate-300 hover:bg-slate-700 transition"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-5 py-2.5 bg-gradient-to-r from-emerald-400 to-teal-400 text-slate-950 rounded-xl text-sm font-bold hover:from-emerald-300 hover:to-teal-300 shadow-lg shadow-emerald-500/20 transition"
                >
                  Publish Listing
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
