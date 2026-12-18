import React, { useState, useEffect } from 'react';
import api from '../services/api';
import { Search, MapPin, Calendar, Package, Sparkles } from 'lucide-react';

export default function RecipientDiscovery() {
  const [listings, setListings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [selectedListing, setSelectedListing] = useState(null);
  const [requestedQty, setRequestedQty] = useState('');

  const fetchListings = async () => {
    try {
      const res = await api.get('/listings?status=AVAILABLE&size=50');
      setListings(res.data.content || []);
    } catch (err) {
      console.error('Failed to load listings', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchListings();
  }, []);

  const handleReserve = async (e) => {
    e.preventDefault();
    if (!selectedListing) return;
    const idempotencyKey = crypto.randomUUID();
    try {
      await api.post(`/listings/${selectedListing.id}/reservations`, {
        requestedQty: parseFloat(requestedQty)
      }, {
        headers: { 'Idempotency-Key': idempotencyKey }
      });
      alert('Reservation successfully created!');
      setSelectedListing(null);
      setRequestedQty('');
      fetchListings();
    } catch (err) {
      alert(err.response?.data?.message || 'Failed to reserve listing');
    }
  };

  return (
    <div className="app-dashboard recipient-dashboard max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      <div>
        <h1 className="text-3xl font-extrabold text-white tracking-tight">Recipient Discovery</h1>
        <p className="text-slate-400 mt-1">Discover verified surplus food listings across Andhra Pradesh and reserve securely</p>
      </div>

      {loading ? (
        <div className="p-12 text-center text-slate-400">Loading available surplus listings...</div>
      ) : listings.length === 0 ? (
        <div className="p-12 text-center text-slate-400 glass-card rounded-2xl border border-slate-700/50">
          No available surplus listings at the moment. Check back soon!
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {listings.map(l => (
            <div key={l.id} className="glass-card rounded-2xl border border-slate-700/50 overflow-hidden flex flex-col justify-between shadow-xl hover:border-emerald-500/40 transition">
              <div>
                <div className="h-48 w-full overflow-hidden bg-slate-900 relative">
                  <img
                    src={l.imageUrl || "https://images.unsplash.com/photo-1540420773420-3366772f4999?auto=format&fit=crop&w=800&q=80"}
                    alt={l.title}
                    className="w-full h-full object-cover hover:scale-105 transition duration-500"
                  />
                  <div className="absolute top-3 right-3 bg-slate-950/80 backdrop-blur-md text-emerald-300 text-xs px-3 py-1 rounded-full font-bold border border-emerald-500/30">
                    {l.category}
                  </div>
                </div>
                <div className="p-6">
                  <h3 className="text-lg font-bold text-white mb-2">{l.title}</h3>
                  <p className="text-sm text-slate-400 mb-6 line-clamp-2">{l.storageNotes || 'Fresh surplus prepared for redistribution.'}</p>
                  <div className="space-y-2.5 text-sm text-slate-300">
                    <div className="flex items-center space-x-2.5">
                      <Package className="h-4 w-4 text-emerald-400" />
                      <span>Available: <strong className="text-white">{l.quantity - l.reservedQty} {l.unit}</strong></span>
                    </div>
                    <div className="flex items-center space-x-2.5">
                      <MapPin className="h-4 w-4 text-emerald-400" />
                      <span>District: <strong className="text-white">{l.pickupDistrict || 'Andhra Pradesh'}</strong> ({l.pickupArea || 'General'})</span>
                    </div>
                    <div className="flex items-center space-x-2.5">
                      <Calendar className="h-4 w-4 text-amber-400" />
                      <span>Expires: {new Date(l.expiryAt).toLocaleString()}</span>
                    </div>
                  </div>
                </div>
              </div>
              <div className="px-6 py-4 bg-slate-900/40 border-t border-slate-700/40">
                <button
                  onClick={() => setSelectedListing(l)}
                  className="w-full bg-gradient-to-r from-emerald-400 to-teal-400 text-slate-950 py-2.5 px-4 rounded-xl text-sm font-bold hover:from-emerald-300 hover:to-teal-300 shadow-lg shadow-emerald-500/20 transition"
                >
                  Reserve Quantity
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Reservation Modal */}
      {selectedListing && (
        <div className="fixed inset-0 bg-slate-950/80 backdrop-blur-sm flex items-center justify-center p-4 z-50">
          <div className="glass-card rounded-2xl max-w-md w-full p-8 shadow-2xl border border-slate-700">
            <h3 className="text-xl font-bold text-white mb-2">Reserve: {selectedListing.title}</h3>
            <p className="text-sm text-slate-400 mb-6">
              Available quantity: <strong className="text-emerald-400">{selectedListing.quantity - selectedListing.reservedQty} {selectedListing.unit}</strong>
            </p>
            <form onSubmit={handleReserve} className="space-y-4">
              <div>
                <label className="block text-sm font-medium text-slate-300 mb-1">Requested Quantity ({selectedListing.unit})</label>
                <input
                  type="number"
                  step="0.001"
                  required
                  max={selectedListing.quantity - selectedListing.reservedQty}
                  value={requestedQty}
                  onChange={e => setRequestedQty(e.target.value)}
                  className="w-full px-4 py-2.5 bg-slate-900 border border-slate-700 rounded-xl text-white placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-emerald-500 text-sm"
                  placeholder="5.0"
                />
              </div>
              <div className="flex justify-end space-x-3 pt-4">
                <button
                  type="button"
                  onClick={() => setSelectedListing(null)}
                  className="px-4 py-2.5 bg-slate-800 border border-slate-700 rounded-xl text-sm font-medium text-slate-300 hover:bg-slate-700 transition"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="px-5 py-2.5 bg-gradient-to-r from-emerald-400 to-teal-400 text-slate-950 rounded-xl text-sm font-bold hover:from-emerald-300 hover:to-teal-300 shadow-lg shadow-emerald-500/20 transition"
                >
                  Confirm Reservation
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
