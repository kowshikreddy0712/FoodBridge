import React, { useState, useEffect } from 'react';
import api from '../services/api';
import { BarChart3, Download, Calendar, Filter } from 'lucide-react';

export default function ImpactReport() {
  const [metrics, setMetrics] = useState(null);
  const [loading, setLoading] = useState(true);
  const [fromDate, setFromDate] = useState('2026-01-01');
  const [toDate, setToDate] = useState('2026-12-31');

  const fetchReport = async () => {
    setLoading(true);
    try {
      const res = await api.get(`/reports/impact?from=${fromDate}&to=${toDate}`);
      setMetrics(res.data);
    } catch (err) {
      console.error('Failed to load impact report', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchReport();
  }, []);

  const handleExportCsv = () => {
    window.open(`/api/reports/impact/export.csv?from=${fromDate}&to=${toDate}`, '_blank');
  };

  return (
    <div className="app-dashboard impact-dashboard max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <div className="flex justify-between items-center mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Impact & Redistribution Reports</h1>
          <p className="text-sm text-gray-600">Auditable SDG indicators based on recorded platform events</p>
        </div>
        <button
          onClick={handleExportCsv}
          className="flex items-center space-x-2 bg-white border border-gray-300 text-gray-700 px-4 py-2 rounded-lg text-sm font-medium hover:bg-gray-50 shadow-sm"
        >
          <Download className="h-4 w-4" />
          <span>Export CSV</span>
        </button>
      </div>

      {/* Filter Bar */}
      <div className="bg-white p-4 rounded-lg shadow border border-gray-200 mb-6 flex flex-wrap items-center gap-4">
        <div className="flex items-center space-x-2">
          <Calendar className="h-4 w-4 text-gray-400" />
          <span className="text-sm font-medium text-gray-700">From:</span>
          <input
            type="date"
            value={fromDate}
            onChange={e => setFromDate(e.target.value)}
            className="border border-gray-300 rounded-md px-3 py-1.5 text-sm"
          />
        </div>
        <div className="flex items-center space-x-2">
          <span className="text-sm font-medium text-gray-700">To:</span>
          <input
            type="date"
            value={toDate}
            onChange={e => setToDate(e.target.value)}
            className="border border-gray-300 rounded-md px-3 py-1.5 text-sm"
          />
        </div>
        <button
          onClick={fetchReport}
          className="bg-brand-600 text-white px-4 py-1.5 rounded-md text-sm font-medium hover:bg-brand-700"
        >
          Apply Filter
        </button>
      </div>

      {/* Report Metrics */}
      {loading ? (
        <div className="p-12 text-center text-gray-500">Generating report...</div>
      ) : metrics ? (
        <div className="space-y-6">
          <div className="grid grid-cols-1 md:grid-cols-4 gap-6">
            <div className="bg-white p-6 rounded-lg shadow border border-gray-200">
              <div className="text-sm font-medium text-gray-500">Listed Quantity</div>
              <div className="mt-2 text-3xl font-bold text-gray-900">{metrics.totalListedQty || 0}</div>
            </div>
            <div className="bg-white p-6 rounded-lg shadow border border-gray-200">
              <div className="text-sm font-medium text-gray-500">Reserved Quantity</div>
              <div className="mt-2 text-3xl font-bold text-brand-600">{metrics.totalReservedQty || 0}</div>
            </div>
            <div className="bg-white p-6 rounded-lg shadow border border-gray-200">
              <div className="text-sm font-medium text-gray-500">Verified Collected (Redistributed)</div>
              <div className="mt-2 text-3xl font-bold text-green-600">{metrics.totalVerifiedQty || 0}</div>
            </div>
            <div className="bg-white p-6 rounded-lg shadow border border-gray-200">
              <div className="text-sm font-medium text-gray-500">Completed Pickups</div>
              <div className="mt-2 text-3xl font-bold text-blue-600">{metrics.completedPickups || 0}</div>
            </div>
          </div>

          <div className="bg-white p-6 rounded-lg shadow border border-gray-200">
            <h3 className="text-lg font-medium text-gray-900 mb-4">Measurement Notice</h3>
            <p className="text-sm text-gray-600">
              Per FoodBridge measurement rules, only verified quantities count toward confirmed redistribution. Disputed and unverified quantities are reported separately and never mixed into verified totals.
            </p>
          </div>
        </div>
      ) : (
        <div className="p-12 text-center text-gray-500">No report data available.</div>
      )}
    </div>
  );
}
