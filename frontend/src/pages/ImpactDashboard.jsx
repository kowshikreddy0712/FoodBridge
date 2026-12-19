import React, { useEffect, useState } from 'react';
import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import api, { extractErrorMessage } from '../api/client';
import Icon from '../components/Icon';
import PageHeader from '../components/PageHeader';
import StatusBadge from '../components/StatusBadge';
import { useToast } from '../context/ToastContext';

export default function ImpactDashboard() {
  const { showToast } = useToast();
  const [report, setReport] = useState(null);
  const [category, setCategory] = useState('');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');
  const [loading, setLoading] = useState(true);

  const buildParams = () => {
    const params = {};
    if (category) params.category = category;
    if (fromDate) params.from = new Date(fromDate).toISOString();
    if (toDate) params.to = new Date(toDate + 'T23:59:59Z').toISOString();
    return params;
  };

  const loadReport = async () => {
    setLoading(true);
    try {
      const res = await api.get('/reports/impact', { params: buildParams() });
      setReport(res.data);
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadReport();
  }, []);

  const downloadCsv = async () => {
    try {
      const res = await api.get('/reports/impact/export', {
        params: { ...buildParams(), format: 'csv' },
        responseType: 'blob'
      });
      const url = window.URL.createObjectURL(new Blob([res.data]));
      const a = document.createElement('a');
      a.href = url;
      a.setAttribute('download', 'foodbridge-impact-report.csv');
      document.body.appendChild(a);
      a.click();
      a.remove();
      showToast('CSV report downloaded.');
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  return (
    <div className="fb-page">
      <div className="fb-container">
        <PageHeader
          eyebrow="SDG 2 & SDG 12 Audit"
          icon="chart"
          title="Verified Impact Report"
          lead="Listed, reserved, and verified quantities are tracked separately so only two-party confirmed handovers count as impact."
          actions={
            <>
              <button className="fb-btn fb-btn-outline fb-btn-sm no-print" onClick={downloadCsv}>
                <Icon name="download" size={15} />
                Export CSV
              </button>
              <button className="fb-btn fb-btn-primary fb-btn-sm no-print" onClick={() => window.print()}>
                <Icon name="printer" size={15} />
                Print / PDF
              </button>
            </>
          }
        />

        <section className="fb-card no-print filter-panel">
          <div className="filter-grid">
            <div className="fb-field">
              <label className="fb-label">From Date</label>
              <input type="date" className="fb-input" value={fromDate} onChange={(e) => setFromDate(e.target.value)} />
            </div>
            <div className="fb-field">
              <label className="fb-label">To Date</label>
              <input type="date" className="fb-input" value={toDate} onChange={(e) => setToDate(e.target.value)} />
            </div>
            <div className="fb-field">
              <label className="fb-label">Category</label>
              <input className="fb-input" placeholder="All categories" value={category} onChange={(e) => setCategory(e.target.value)} />
            </div>
            <div className="fb-field" style={{ justifyContent: 'flex-end' }}>
              <button className="fb-btn fb-btn-primary" onClick={loadReport}>
                <Icon name="refresh" size={15} />
                Refresh Report
              </button>
            </div>
          </div>
        </section>

        {loading ? (
          <div className="stat-grid">
            {[1, 2, 3, 4].map((n) => <div key={n} className="fb-skeleton" style={{ height: 112 }} />)}
          </div>
        ) : report ? (
          <>
            <div className="stat-grid">
              <div className="stat-card">
                <span className="stat-icon tone-brand"><Icon name="package" size={18} /></span>
                <div className="stat-copy">
                  <div className="stat-label">Listings Published</div>
                  <div className="stat-value">{report.summary.listingsPublishedCount}</div>
                </div>
              </div>
              <div className="stat-card stat-success">
                <span className="stat-icon tone-success"><Icon name="shield" size={18} /></span>
                <div className="stat-copy">
                  <div className="stat-label">Verified Handovers</div>
                  <div className="stat-value">{report.summary.verifiedDonationsCount}</div>
                </div>
              </div>
              <div className="stat-card">
                <span className="stat-icon tone-accent"><Icon name="alert" size={18} /></span>
                <div className="stat-copy">
                  <div className="stat-label">Disputed / Expired</div>
                  <div className="stat-value">
                    {report.summary.disputedDonationsCount} <span className="stat-value-sep">/</span> {report.summary.expiredListingsCount}
                  </div>
                </div>
              </div>
              <div className="stat-card">
                <span className="stat-icon tone-info"><Icon name="clock" size={18} /></span>
                <div className="stat-copy">
                  <div className="stat-label">Avg Collection Time</div>
                  <div className="stat-value">
                    {report.summary.averageTimeToCollectionMinutes != null
                      ? `${report.summary.averageTimeToCollectionMinutes.toFixed(0)}m`
                      : 'N/A'}
                  </div>
                </div>
              </div>
            </div>

            <section className="fb-card section-gap">
              <div className="fb-card-body">
                <div className="panel-head">
                  <h2 className="panel-title">Quantities by Unit</h2>
                  <span className="fb-pill fb-pill-neutral">{report.byUnit.length} units tracked</span>
                </div>
                <div className="table-scroll">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Unit</th>
                        <th>Listed</th>
                        <th>Reserved</th>
                        <th className="col-success">Verified Redistributed</th>
                        <th>Disputed</th>
                        <th>Expired</th>
                      </tr>
                    </thead>
                    <tbody>
                      {report.byUnit.map((u) => (
                        <tr key={u.unit}>
                          <td className="col-strong">{u.unit}</td>
                          <td>{u.listedQty}</td>
                          <td>{u.reservedQty}</td>
                          <td className="col-success col-strong">{u.verifiedQty}</td>
                          <td>{u.disputedQty}</td>
                          <td>{u.expiredQty}</td>
                        </tr>
                      ))}
                      {report.byUnit.length === 0 && (
                        <tr><td colSpan="6" className="table-empty">No activity in selected range.</td></tr>
                      )}
                    </tbody>
                  </table>
                </div>
              </div>
            </section>

            {report.byUnit.length > 0 && (
              <section className="fb-card section-gap">
                <div className="fb-card-body">
                  <div className="panel-head">
                    <h2 className="panel-title">Listed vs Reserved vs Verified</h2>
                  </div>
                  <div style={{ height: 300 }}>
                    <ResponsiveContainer width="100%" height="100%">
                      <BarChart data={report.byUnit}>
                        <CartesianGrid strokeDasharray="3 3" stroke="var(--fb-line)" vertical={false} />
                        <XAxis dataKey="unit" tickLine={false} axisLine={false} />
                        <YAxis tickLine={false} axisLine={false} />
                        <Tooltip cursor={{ fill: 'var(--fb-surface-2)' }} contentStyle={{ background: 'var(--fb-surface)', border: '1px solid var(--fb-line)', borderRadius: 12, color: 'var(--fb-text)' }} />
                        <Legend iconType="circle" />
                        <Bar dataKey="listedQty" name="Listed" fill="var(--fb-line-strong)" radius={[6, 6, 0, 0]} />
                        <Bar dataKey="reservedQty" name="Reserved" fill="var(--fb-info)" radius={[6, 6, 0, 0]} />
                        <Bar dataKey="verifiedQty" name="Verified" fill="var(--fb-brand)" radius={[6, 6, 0, 0]} />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>
                </div>
              </section>
            )}

            {report.discrepancies.length > 0 && (
              <section className="fb-card section-gap">
                <div className="fb-card-body">
                  <div className="panel-head">
                    <h2 className="panel-title">Discrepancy Log</h2>
                    <span className="fb-pill fb-pill-warning">{report.discrepancies.length} flagged</span>
                  </div>
                  <div className="table-scroll">
                    <table className="data-table">
                      <thead>
                        <tr>
                          <th>Listing</th>
                          <th>Donor</th>
                          <th>Recipient</th>
                          <th>Status</th>
                          <th>Note</th>
                        </tr>
                      </thead>
                      <tbody>
                        {report.discrepancies.map((d) => (
                          <tr key={d.pickupId}>
                            <td className="col-strong">{d.listingTitle}</td>
                            <td>{d.donorConfirmedQty} {d.unit}</td>
                            <td>{d.recipientConfirmedQty} {d.unit}</td>
                            <td><StatusBadge status={d.status} /></td>
                            <td>{d.discrepancyNote}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              </section>
            )}

            <div className="impact-footnote">
              <Icon name="info" size={15} />
              <span>{report.sdgNote}</span>
            </div>
          </>
        ) : null}
      </div>
    </div>
  );
}
