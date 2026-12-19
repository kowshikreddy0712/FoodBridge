import React, { useState, useEffect } from 'react';
import api from '../services/api';
import { BarChart3, Download, Calendar, AlertCircle } from 'lucide-react';
import { demoImpactReports, demoMonthlyImpact } from '../data/demoReports';

export default function ImpactReport() {
  const [metrics, setMetrics] = useState(null);
  const [reports, setReports] = useState([]);
  const [loading, setLoading] = useState(true);
  const [isDemo, setIsDemo] = useState(false);
  const [fromDate, setFromDate] = useState(`${new Date().getFullYear()}-01-01`);
  const [toDate, setToDate] = useState(new Date().toISOString().slice(0, 10));

  const fetchReport = async () => {
    setLoading(true);
    try {
      const params = new URLSearchParams({ from: fromDate, to: toDate });
      const res = await api.get(`/reports/impact?${params}`);
      setMetrics(res.data);
      setReports(Array.isArray(res.data.reports) ? res.data.reports : []);
      setIsDemo(false);
    } catch {
      const sampleReports = demoImpactReports.filter(report => report.date >= fromDate && report.date <= toDate);
      setReports(sampleReports);
      setMetrics(sampleReports.reduce((summary, report) => ({
        totalListedQty: summary.totalListedQty + report.listed,
        totalReservedQty: summary.totalReservedQty + report.reserved,
        totalVerifiedQty: summary.totalVerifiedQty + report.verified,
        completedPickups: summary.completedPickups + report.pickups
      }), { totalListedQty: 0, totalReservedQty: 0, totalVerifiedQty: 0, completedPickups: 0 }));
      setIsDemo(true);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchReport();
  }, []);

  const handleExportCsv = () => {
    const header = ['Report date', 'District', 'Recipient organization', 'Listed meals', 'Reserved meals', 'Verified meals', 'Completed pickups'];
    const rows = reports.map(report => [report.date, report.district, report.organization, report.listed, report.reserved, report.verified, report.pickups]);
    const csv = [header, ...rows].map(row => row.map(value => `"${String(value ?? '').replaceAll('"', '""')}"`).join(',')).join('\r\n');
    const url = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8' }));
    const link = document.createElement('a');
    link.href = url;
    link.download = `foodbridge-impact-${fromDate}-to-${toDate}.csv`;
    link.click();
    URL.revokeObjectURL(url);
  };

  const monthlyMax = Math.max(...demoMonthlyImpact.map(item => item.meals));

  return (
    <div className="app-dashboard impact-dashboard max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <div className="flex justify-between items-center mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Impact & Redistribution Reports</h1>
          <p className="text-sm text-gray-600">Redistribution activity and verified community impact</p>
        </div>
        <button
          onClick={handleExportCsv}
          className="flex items-center space-x-2 bg-white border border-gray-300 text-gray-700 px-4 py-2 rounded-lg text-sm font-medium hover:bg-gray-50 shadow-sm"
        >
          <Download className="h-4 w-4" />
          <span>Export CSV</span>
        </button>
      </div>

      {isDemo && <div className="impact-demo-note" role="status"><AlertCircle size={16} /> Sample impact reports are shown because live reporting is unavailable. Sample figures are not live platform activity.</div>}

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
              <div className="mt-2 text-3xl font-bold text-gray-900">{metrics.totalListedQty ?? 0}</div>
            </div>
            <div className="bg-white p-6 rounded-lg shadow border border-gray-200">
              <div className="text-sm font-medium text-gray-500">Reserved Quantity</div>
              <div className="mt-2 text-3xl font-bold text-brand-600">{metrics.totalReservedQty ?? 0}</div>
            </div>
            <div className="bg-white p-6 rounded-lg shadow border border-gray-200">
              <div className="text-sm font-medium text-gray-500">Verified Collected (Redistributed)</div>
              <div className="mt-2 text-3xl font-bold text-green-600">{metrics.totalVerifiedQty ?? 0}</div>
            </div>
            <div className="bg-white p-6 rounded-lg shadow border border-gray-200">
              <div className="text-sm font-medium text-gray-500">Completed Pickups</div>
              <div className="mt-2 text-3xl font-bold text-blue-600">{metrics.completedPickups ?? 0}</div>
            </div>
          </div>

          {isDemo && <section className="impact-chart-card">
            <div className="impact-section-heading"><div><p className="eyebrow">YEAR TO DATE</p><h2>Meals redistributed each month</h2></div><BarChart3 size={20} /></div>
            <div className="impact-monthly-chart" role="img" aria-label="Sample monthly verified meals redistributed from January to December">
              {demoMonthlyImpact.map(item => <div className="impact-month-column" key={item.month}>
                <span>{item.meals.toLocaleString('en-IN')}</span>
                <i style={{ height: `${Math.max(8, item.meals / monthlyMax * 100)}%` }} />
                <small>{item.month}</small>
              </div>)}
            </div>
          </section>}

          <section className="impact-table-card">
            <div className="impact-section-heading"><div><p className="eyebrow">ACTIVITY LOG</p><h2>Redistribution reports</h2></div><span>{reports.length} reports</span></div>
            {reports.length ? <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-gray-200">
                <thead><tr>{['Date', 'District', 'Recipient organization', 'Listed', 'Reserved', 'Verified', 'Pickups'].map(label => <th key={label} className="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-gray-500">{label}</th>)}</tr></thead>
                <tbody className="divide-y divide-gray-200">
                  {reports.map(report => <tr key={report.id || `${report.date}-${report.district}`}>
                    <td className="px-4 py-3 text-sm">{report.date}</td>
                    <td className="px-4 py-3 text-sm font-medium">{report.district}</td>
                    <td className="px-4 py-3 text-sm">{report.organization}</td>
                    <td className="px-4 py-3 text-sm">{Number(report.listed).toLocaleString('en-IN')}</td>
                    <td className="px-4 py-3 text-sm">{Number(report.reserved).toLocaleString('en-IN')}</td>
                    <td className="px-4 py-3 text-sm font-semibold text-green-700">{Number(report.verified).toLocaleString('en-IN')}</td>
                    <td className="px-4 py-3 text-sm">{report.pickups}</td>
                  </tr>)}
                </tbody>
              </table>
            </div> : <p className="impact-empty-state">No redistribution reports match this date range.</p>}
          </section>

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
