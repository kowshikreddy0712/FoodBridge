import React, { useEffect, useState } from 'react';
import api, { extractErrorMessage } from '../api/client';
import Icon from '../components/Icon';
import PageHeader from '../components/PageHeader';
import StatusBadge from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

const DAYS = [
  { id: 1, label: 'Monday' },
  { id: 2, label: 'Tuesday' },
  { id: 3, label: 'Wednesday' },
  { id: 4, label: 'Thursday' },
  { id: 5, label: 'Friday' },
  { id: 6, label: 'Saturday' },
  { id: 7, label: 'Sunday' }
];

const toLocalInput = (date) => {
  const pad = (n) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
};

export default function AvailabilityPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [loading, setLoading] = useState(true);
  const [windows, setWindows] = useState(
    DAYS.map((d) => ({
      dayOfWeek: d.id,
      openTime: '09:00',
      closeTime: '21:00',
      closesNextDay: false,
      nightReceivingAvailable: false,
      maxReceivingCapacity: 100,
      availableCapacity: 100,
      capacityUnit: 'PORTION',
      acceptedCategories: 'Prepared Meals,Bakery,Fresh Produce'
    }))
  );
  const [overrides, setOverrides] = useState([]);
  const [overrideForm, setOverrideForm] = useState({
    overrideDate: new Date().toISOString().slice(0, 10),
    closed: true,
    reason: ''
  });

  const [shifts, setShifts] = useState([]);
  const [shiftForm, setShiftForm] = useState({
    shiftStart: toLocalInput(new Date()),
    shiftEnd: toLocalInput(new Date(Date.now() + 4 * 3600000)),
    nightRescue: false,
    serviceArea: 'Downtown',
    maxCapacityKg: '30'
  });

  const loadData = async () => {
    try {
      if (user.role === 'VOLUNTEER') {
        const res = await api.get('/volunteers/me/shifts');
        setShifts(res.data || []);
      } else {
        const res = await api.get('/organizations/me/availability');
        if (res.data.windows?.length > 0) {
          setWindows(
            DAYS.map((d) => {
              const existing = res.data.windows.find((w) => w.dayOfWeek === d.id);
              return existing
                ? {
                    ...existing,
                    openTime: existing.openTime.slice(0, 5),
                    closeTime: existing.closeTime.slice(0, 5)
                  }
                : {
                    dayOfWeek: d.id,
                    openTime: '09:00',
                    closeTime: '21:00',
                    closesNextDay: false,
                    nightReceivingAvailable: false,
                    maxReceivingCapacity: 100,
                    availableCapacity: 100,
                    capacityUnit: 'PORTION',
                    acceptedCategories: 'Prepared Meals,Bakery,Fresh Produce'
                  };
            })
          );
        }
        setOverrides(res.data.overrides || []);
      }
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleSaveWindows = async (e) => {
    e.preventDefault();
    try {
      await api.put('/organizations/me/availability', windows);
      showToast('Receiving schedule and capacity saved.');
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleAddOverride = async (e) => {
    e.preventDefault();
    try {
      await api.post('/organizations/me/availability/overrides', overrideForm);
      showToast('Availability override recorded.');
      setOverrideForm({ ...overrideForm, reason: '' });
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleCreateShift = async (e) => {
    e.preventDefault();
    try {
      await api.post('/volunteers/me/shifts', {
        shiftStart: new Date(shiftForm.shiftStart).toISOString(),
        shiftEnd: new Date(shiftForm.shiftEnd).toISOString(),
        nightRescue: shiftForm.nightRescue,
        serviceArea: shiftForm.serviceArea,
        maxCapacityKg: Number(shiftForm.maxCapacityKg)
      });
      showToast('Volunteer shift scheduled.');
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  if (loading) {
    return (
      <div className="fb-page">
        <div className="fb-container">
          <div className="skeleton-stack">
            <div className="fb-skeleton" style={{ height: 24, width: 150 }} />
            <div className="fb-skeleton" style={{ height: 300 }} />
          </div>
        </div>
      </div>
    );
  }

  const isVolunteer = user.role === 'VOLUNTEER';

  return (
    <div className="fb-page">
      <div className="fb-container">
        <PageHeader
          eyebrow="Availability & Capacity"
          icon={isVolunteer ? 'truck' : 'clock'}
          title={isVolunteer ? 'Volunteer Shifts & Night Rescue' : 'Receiving Windows & Capacity'}
          lead={
            isVolunteer
              ? 'Schedule rescue shifts, indicate night availability, and track every shift status.'
              : 'Publish weekly receiving hours, capacity units, and temporary closures for accurate matching.'
          }
        />

        {isVolunteer ? (
          <div className="fb-grid-2" style={{ alignItems: 'start' }}>
            <section className="fb-card">
              <div className="fb-card-body">
                <div className="panel-head" style={{ marginBottom: '0.95rem' }}>
                  <h2 className="panel-title">Schedule New Shift</h2>
                  <span className="fb-pill fb-pill-brand">Volunteer</span>
                </div>
                <form onSubmit={handleCreateShift} className="form-stack">
                  <div className="fb-field">
                    <label className="fb-label">Shift Start *</label>
                    <input type="datetime-local" className="fb-input" required value={shiftForm.shiftStart} onChange={(e) => setShiftForm({ ...shiftForm, shiftStart: e.target.value })} />
                  </div>
                  <div className="fb-field">
                    <label className="fb-label">Shift End *</label>
                    <input type="datetime-local" className="fb-input" required value={shiftForm.shiftEnd} onChange={(e) => setShiftForm({ ...shiftForm, shiftEnd: e.target.value })} />
                  </div>
                  <div className="fb-grid-2" style={{ gap: '0.65rem' }}>
                    <div className="fb-field">
                      <label className="fb-label">Service Area</label>
                      <input className="fb-input" value={shiftForm.serviceArea} onChange={(e) => setShiftForm({ ...shiftForm, serviceArea: e.target.value })} />
                    </div>
                    <div className="fb-field">
                      <label className="fb-label">Max Capacity (KG)</label>
                      <input type="number" className="fb-input" value={shiftForm.maxCapacityKg} onChange={(e) => setShiftForm({ ...shiftForm, maxCapacityKg: e.target.value })} />
                    </div>
                  </div>
                  <label className="checkbox-row attest-box">
                    <input type="checkbox" checked={shiftForm.nightRescue} onChange={(e) => setShiftForm({ ...shiftForm, nightRescue: e.target.checked })} />
                    <span><Icon name="moon" size={14} /> Available for Night Rescue (after 9:30 PM)</span>
                  </label>
                  <button className="fb-btn fb-btn-primary" type="submit">
                    <Icon name="plus" size={15} />
                    Add Shift
                  </button>
                </form>
              </div>
            </section>

            <section className="fb-card">
              <div className="fb-card-body">
                <div className="panel-head" style={{ marginBottom: '0.95rem' }}>
                  <h2 className="panel-title">Scheduled Shifts</h2>
                  <span className="fb-pill fb-pill-neutral">{shifts.length} total</span>
                </div>
                {shifts.length > 0 ? (
                  <div className="shift-list">
                    {shifts.map((s) => (
                      <div key={s.id} className="shift-row">
                        <span className="fact-icon"><Icon name="calendar" size={15} /></span>
                        <div className="shift-copy">
                          <div className="shift-time">
                            {new Date(s.shiftStart).toLocaleString()} <Icon name="arrowRight" size={13} /> {new Date(s.shiftEnd).toLocaleString()}
                          </div>
                          <div className="shift-meta">
                            {s.serviceArea} · Max {s.maxCapacityKg} KG {s.nightRescue ? '· Night Rescue' : ''}
                          </div>
                        </div>
                        <StatusBadge status={s.status} />
                      </div>
                    ))}
                  </div>
                ) : (
                  <div className="empty-mini">No shifts scheduled yet.</div>
                )}
              </div>
            </section>
          </div>
        ) : (
          <div className="stack-lg">
            <section className="fb-card">
              <div className="fb-card-body">
                <div className="panel-head">
                  <div>
                    <div className="fb-eyebrow">Weekly schedule</div>
                    <h2 className="panel-title">Weekly Receiving Hours &amp; Capacity (UTC)</h2>
                  </div>
                </div>
                <form onSubmit={handleSaveWindows}>
                  <div className="table-scroll">
                    <table className="data-table schedule-table">
                      <thead>
                        <tr>
                          <th>Day</th>
                          <th>Open</th>
                          <th>Close</th>
                          <th>Overnight</th>
                          <th>Night Rescue</th>
                          <th>Available Cap.</th>
                          <th>Unit</th>
                        </tr>
                      </thead>
                      <tbody>
                        {windows.map((w, idx) => (
                          <tr key={w.dayOfWeek}>
                            <td className="col-strong">{DAYS[idx].label}</td>
                            <td>
                              <input type="time" className="fb-input table-input" value={w.openTime} onChange={(e) => {
                                const next = [...windows];
                                next[idx] = { ...w, openTime: e.target.value };
                                setWindows(next);
                              }} />
                            </td>
                            <td>
                              <input type="time" className="fb-input table-input" value={w.closeTime} onChange={(e) => {
                                const next = [...windows];
                                next[idx] = { ...w, closeTime: e.target.value };
                                setWindows(next);
                              }} />
                            </td>
                            <td className="col-center">
                              <input type="checkbox" aria-label={`Overnight on ${DAYS[idx].label}`} checked={w.closesNextDay} onChange={(e) => {
                                const next = [...windows];
                                next[idx] = { ...w, closesNextDay: e.target.checked };
                                setWindows(next);
                              }} />
                            </td>
                            <td className="col-center">
                              <input type="checkbox" aria-label={`Night rescue on ${DAYS[idx].label}`} checked={w.nightReceivingAvailable} onChange={(e) => {
                                const next = [...windows];
                                next[idx] = { ...w, nightReceivingAvailable: e.target.checked };
                                setWindows(next);
                              }} />
                            </td>
                            <td>
                              <input type="number" className="fb-input table-input" style={{ width: 96 }} value={w.availableCapacity} onChange={(e) => {
                                const next = [...windows];
                                next[idx] = { ...w, availableCapacity: Number(e.target.value), maxReceivingCapacity: Math.max(w.maxReceivingCapacity, Number(e.target.value)) };
                                setWindows(next);
                              }} />
                            </td>
                            <td>
                              <select className="fb-select table-input" style={{ width: 112 }} value={w.capacityUnit} onChange={(e) => {
                                const next = [...windows];
                                next[idx] = { ...w, capacityUnit: e.target.value };
                                setWindows(next);
                              }}>
                                <option value="PORTION">PORTION</option>
                                <option value="KG">KG</option>
                              </select>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                  <div className="form-actions" style={{ marginTop: '1.1rem' }}>
                    <button className="fb-btn fb-btn-primary" type="submit">
                      <Icon name="check" size={15} />
                      Save Receiving Schedule
                    </button>
                  </div>
                </form>
              </div>
            </section>

            <section className="fb-card">
              <div className="fb-card-body">
                <div className="panel-head">
                  <div>
                    <div className="fb-eyebrow">Exceptions</div>
                    <h2 className="panel-title">Temporary Closure / Date Override</h2>
                  </div>
                </div>
                <form onSubmit={handleAddOverride} className="override-form">
                  <div className="fb-field">
                    <label className="fb-label">Date</label>
                    <input type="date" className="fb-input" required value={overrideForm.overrideDate} onChange={(e) => setOverrideForm({ ...overrideForm, overrideDate: e.target.value })} />
                  </div>
                  <div className="fb-field" style={{ flex: 1, minWidth: 200 }}>
                    <label className="fb-label">Reason</label>
                    <input className="fb-input" placeholder="e.g., Holiday closure" value={overrideForm.reason} onChange={(e) => setOverrideForm({ ...overrideForm, reason: e.target.value })} />
                  </div>
                  <button className="fb-btn fb-btn-outline" type="submit">
                    <Icon name="calendar" size={15} />
                    Mark Closed on Date
                  </button>
                </form>
                {overrides.length > 0 ? (
                  <div className="override-list">
                    {overrides.map((o) => (
                      <div key={o.id} className="override-item">
                        <Icon name="calendar" size={14} />
                        <strong>{o.overrideDate}</strong>
                        <span>{o.closed ? 'CLOSED' : 'Custom hours'}</span>
                        {o.reason && <span className="muted">({o.reason})</span>}
                      </div>
                    ))}
                  </div>
                ) : (
                  <div className="empty-mini">No temporary overrides recorded.</div>
                )}
              </div>
            </section>
          </div>
        )}
      </div>
    </div>
  );
}
