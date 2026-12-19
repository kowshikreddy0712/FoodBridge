import React, { useEffect, useState } from 'react';
import api, { extractErrorMessage } from '../api/client';
import Icon from '../components/Icon';
import OrganizationVerificationBanner from '../components/OrganizationVerificationBanner';
import PageHeader from '../components/PageHeader';
import StatusBadge from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export default function CommunityKitchenPage() {
  const { organization } = useAuth();
  const { showToast } = useToast();
  const [availableKitchens, setAvailableKitchens] = useState([]);
  const [dashboard, setDashboard] = useState(null);
  const [isKitchen, setIsKitchen] = useState(false);
  const [loading, setLoading] = useState(true);

  const [capForm, setCapForm] = useState({
    registerAsCommunityKitchen: true,
    maxCapacity: '350',
    availableCapacity: '350',
    capacityUnit: 'PORTION',
    refrigeratedStorage: true,
    hotHolding: true,
    ambientStorage: true,
    staffAvailable: true,
    acceptedCategories: 'Prepared Meals,Bakery,Fresh Produce'
  });

  const [receiptForm, setReceiptForm] = useState({
    title: '',
    foodCategory: 'Prepared Meals',
    quantity: '50',
    unit: 'PORTION',
    safeConsumptionDeadline: new Date(Date.now() + 6 * 3600000).toISOString().slice(0, 16),
    storageMethod: 'HOT_HOLDING'
  });

  const [inspForm, setInspForm] = useState({
    batchId: '',
    outcome: 'APPROVED_TEMP_STORAGE',
    acceptedQty: '50',
    rejectedQty: '0',
    temperatureC: '62',
    rejectionReason: ''
  });

  const [partnerOrgId, setPartnerOrgId] = useState('');
  const [transferForm, setTransferForm] = useState({ batchId: '', partnerNgoOrgId: '', quantity: '20' });

  const loadData = async () => {
    try {
      const availRes = await api.get('/kitchens/available');
      setAvailableKitchens(availRes.data || []);

      try {
        const dashRes = await api.get('/kitchens/me/dashboard');
        setDashboard(dashRes.data);
        setIsKitchen(true);
        if (dashRes.data.capabilities) {
          setCapForm({ ...dashRes.data.capabilities, registerAsCommunityKitchen: true });
        }
        if (dashRes.data.inventory?.length > 0 && !inspForm.batchId) {
          setInspForm((prev) => ({ ...prev, batchId: String(dashRes.data.inventory[0].id) }));
          setTransferForm((prev) => ({ ...prev, batchId: String(dashRes.data.inventory[0].id) }));
        }
      } catch {
        setIsKitchen(false);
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

  const handleSaveCapabilities = async (e) => {
    e.preventDefault();
    try {
      await api.put('/kitchens/me/capabilities', {
        ...capForm,
        maxCapacity: Number(capForm.maxCapacity),
        availableCapacity: Number(capForm.availableCapacity)
      });
      showToast('Community kitchen capabilities saved.');
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleRecordReceipt = async (e) => {
    e.preventDefault();
    try {
      await api.post('/kitchens/me/receipts', {
        ...receiptForm,
        quantity: Number(receiptForm.quantity),
        safeConsumptionDeadline: new Date(receiptForm.safeConsumptionDeadline).toISOString()
      });
      showToast('Incoming food batch recorded.');
      setReceiptForm({ ...receiptForm, title: '' });
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleRecordInspection = async (e) => {
    e.preventDefault();
    try {
      await api.post('/kitchens/me/inspections', {
        batchId: Number(inspForm.batchId),
        outcome: inspForm.outcome,
        acceptedQty: Number(inspForm.acceptedQty),
        rejectedQty: Number(inspForm.rejectedQty),
        temperatureC: inspForm.temperatureC ? Number(inspForm.temperatureC) : null,
        rejectionReason: inspForm.rejectionReason || null
      });
      showToast('Safety inspection recorded.');
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleAddPartnership = async (e) => {
    e.preventDefault();
    try {
      await api.post('/kitchens/me/partnerships', { partnerNgoOrgId: Number(partnerOrgId) });
      showToast('Connected NGO partnership added.');
      setPartnerOrgId('');
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  const handleTransfer = async (e) => {
    e.preventDefault();
    try {
      await api.post('/kitchens/me/transfers', {
        batchId: Number(transferForm.batchId),
        partnerNgoOrgId: Number(transferForm.partnerNgoOrgId),
        quantity: Number(transferForm.quantity)
      });
      showToast('Onward distribution batch transferred to partner NGO.');
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    }
  };

  return (
    <div className="fb-page">
      <div className="fb-container">
        <OrganizationVerificationBanner />

        <PageHeader
          eyebrow="FoodBridge NightBridge"
          icon="utensils"
          title="Community Kitchen Bridge"
          lead="Simulated demo community kitchens, night receiving capacity, safety inspections, and traceable onward NGO transfers."
        />

        <div className="section-bar" style={{ marginTop: 0 }}>
          <div>
            <div className="fb-eyebrow">Open now</div>
            <h2 className="section-h2">Currently Open Community Kitchens ({availableKitchens.length})</h2>
          </div>
        </div>
        {loading ? (
          <div className="fb-grid-3 section-gap">
            {[1, 2, 3].map((n) => <div key={n} className="fb-skeleton" style={{ height: 160 }} />)}
          </div>
        ) : availableKitchens.length > 0 ? (
          <div className="fb-grid-3 section-gap">
            {availableKitchens.map((k) => (
              <article key={k.orgId} className="fb-card fb-card-hover kitchen-card">
                <div className="fb-card-body">
                  <div className="food-badges">
                    <span className="fb-pill fb-pill-success"><span className="fb-pill-dot" />Open Now</span>
                    {k.simulatedDemo && <span className="fb-pill fb-pill-neutral">Simulated Demo</span>}
                  </div>
                  <h3 className="listing-title">{k.name}</h3>
                  <div className="food-sub">
                    <Icon name="mapPin" size={14} /> {k.serviceArea}
                  </div>
                  <div className="kitchen-capacity">
                    <div className="kitchen-capacity-row">
                      <span>Available capacity</span>
                      <strong>{k.availableCapacity} / {k.maxCapacity} {k.capacityUnit}</strong>
                    </div>
                    <div className="progress-track" aria-hidden="true">
                      <div
                        className="progress-fill"
                        style={{ width: `${k.maxCapacity > 0 ? Math.min(100, Math.round((k.availableCapacity / k.maxCapacity) * 100)) : 0}%` }}
                      />
                    </div>
                  </div>
                  <div className="kitchen-storage">
                    <Icon name="layers" size={14} />
                    {[k.refrigeratedStorage && 'Refrigerated', k.hotHolding && 'Hot-holding', k.ambientStorage && 'Ambient'].filter(Boolean).join(', ')}
                  </div>
                </div>
              </article>
            ))}
          </div>
        ) : (
          <div className="empty-state section-gap">
            <span className="empty-icon"><Icon name="utensils" size={24} /></span>
            <div className="empty-title">No community kitchens are open right now</div>
            <p className="empty-text">No community kitchens are open at this exact UTC time. Configure overnight windows in Availability to test night bridge matching.</p>
          </div>
        )}

        {!isKitchen ? (
          <section className="panel">
            <div className="panel-head">
              <div>
                <div className="fb-eyebrow">Kitchen mode</div>
                <h2 className="panel-title">Operate {organization?.name} as a Community Kitchen</h2>
              </div>
              <span className="fb-pill fb-pill-neutral">COMMUNITY_KITCHEN</span>
            </div>
            <p className="panel-note">
              Kitchen inventory and inspection controls are restricted to organizations registered as <code>COMMUNITY_KITCHEN</code>.
            </p>
            <form onSubmit={handleSaveCapabilities} className="inline-form">
              <div className="fb-field">
                <label className="fb-label">Max Capacity</label>
                <input type="number" className="fb-input" value={capForm.maxCapacity} onChange={(e) => setCapForm({ ...capForm, maxCapacity: e.target.value, availableCapacity: e.target.value })} />
              </div>
              <div className="fb-field">
                <label className="fb-label">Unit</label>
                <select className="fb-select" value={capForm.capacityUnit} onChange={(e) => setCapForm({ ...capForm, capacityUnit: e.target.value })}>
                  <option value="PORTION">PORTION</option>
                  <option value="KG">KG</option>
                </select>
              </div>
              <button className="fb-btn fb-btn-primary" type="submit">
                <Icon name="utensils" size={15} />
                Enable Community Kitchen Mode
              </button>
            </form>
          </section>
        ) : (
          <div className="stack-lg">
            <div className="fb-grid-2">
              <section className="fb-card">
                <div className="fb-card-body">
                  <div className="panel-head" style={{ marginBottom: '0.9rem' }}>
                    <h2 className="panel-title">Record Incoming Batch</h2>
                    <span className="fb-pill fb-pill-brand">Intake</span>
                  </div>
                  <form onSubmit={handleRecordReceipt} className="form-stack">
                    <div className="fb-field">
                      <label className="fb-label">Batch Title *</label>
                      <input className="fb-input" required placeholder="Batch Title" value={receiptForm.title} onChange={(e) => setReceiptForm({ ...receiptForm, title: e.target.value })} />
                    </div>
                    <div className="fb-grid-3" style={{ gap: '0.5rem' }}>
                      <div className="fb-field">
                        <label className="fb-label">Quantity</label>
                        <input type="number" step="0.001" min="0.001" className="fb-input" required value={receiptForm.quantity} onChange={(e) => setReceiptForm({ ...receiptForm, quantity: e.target.value })} />
                      </div>
                      <div className="fb-field">
                        <label className="fb-label">Unit</label>
                        <select className="fb-select" value={receiptForm.unit} onChange={(e) => setReceiptForm({ ...receiptForm, unit: e.target.value })}>
                          <option value="PORTION">PORTION</option>
                          <option value="KG">KG</option>
                        </select>
                      </div>
                      <div className="fb-field">
                        <label className="fb-label">Storage</label>
                        <select className="fb-select" value={receiptForm.storageMethod} onChange={(e) => setReceiptForm({ ...receiptForm, storageMethod: e.target.value })}>
                          <option value="HOT_HOLDING">HOT HOLDING</option>
                          <option value="REFRIGERATED">REFRIGERATED</option>
                          <option value="AMBIENT">AMBIENT</option>
                        </select>
                      </div>
                    </div>
                    <div className="fb-field">
                      <label className="fb-label">Safe Consumption Deadline *</label>
                      <input type="datetime-local" className="fb-input" required value={receiptForm.safeConsumptionDeadline} onChange={(e) => setReceiptForm({ ...receiptForm, safeConsumptionDeadline: e.target.value })} />
                    </div>
                    <button className="fb-btn fb-btn-primary fb-btn-sm" type="submit">
                      <Icon name="plus" size={15} />
                      Receive Batch
                    </button>
                  </form>
                </div>
              </section>

              <section className="fb-card">
                <div className="fb-card-body">
                  <div className="panel-head" style={{ marginBottom: '0.9rem' }}>
                    <h2 className="panel-title">Record Safety Inspection</h2>
                    <span className="fb-pill fb-pill-warning">Safety</span>
                  </div>
                  <form onSubmit={handleRecordInspection} className="form-stack">
                    <div className="fb-field">
                      <label className="fb-label">Batch *</label>
                      <select className="fb-select" required value={inspForm.batchId} onChange={(e) => setInspForm({ ...inspForm, batchId: e.target.value })}>
                        <option value="">Select batch...</option>
                        {(dashboard?.inventory || []).map((b) => <option key={b.id} value={b.id}>{b.batchCode} — {b.title}</option>)}
                      </select>
                    </div>
                    <div className="fb-field">
                      <label className="fb-label">Outcome</label>
                      <select className="fb-select" value={inspForm.outcome} onChange={(e) => setInspForm({ ...inspForm, outcome: e.target.value })}>
                        <option value="IMMEDIATE_DISTRIBUTION">Immediate Distribution</option>
                        <option value="APPROVED_TEMP_STORAGE">Approved Temp Storage</option>
                        <option value="REJECTED">Rejected for Human Consumption</option>
                      </select>
                    </div>
                    <div className="fb-grid-3" style={{ gap: '0.5rem' }}>
                      <div className="fb-field">
                        <label className="fb-label">Accepted</label>
                        <input type="number" step="0.001" className="fb-input" placeholder="Accepted" value={inspForm.acceptedQty} onChange={(e) => setInspForm({ ...inspForm, acceptedQty: e.target.value })} />
                      </div>
                      <div className="fb-field">
                        <label className="fb-label">Rejected</label>
                        <input type="number" step="0.001" className="fb-input" placeholder="Rejected" value={inspForm.rejectedQty} onChange={(e) => setInspForm({ ...inspForm, rejectedQty: e.target.value })} />
                      </div>
                      <div className="fb-field">
                        <label className="fb-label">Temp °C</label>
                        <input type="number" step="0.1" className="fb-input" placeholder="Temp °C" value={inspForm.temperatureC} onChange={(e) => setInspForm({ ...inspForm, temperatureC: e.target.value })} />
                      </div>
                    </div>
                    <div className="fb-field">
                      <label className="fb-label">Rejection Reason</label>
                      <input className="fb-input" placeholder="Rejection reason (if rejecting)" value={inspForm.rejectionReason} onChange={(e) => setInspForm({ ...inspForm, rejectionReason: e.target.value })} />
                    </div>
                    <button className="fb-btn fb-btn-accent fb-btn-sm" type="submit">
                      <Icon name="shield" size={15} />
                      Save Inspection
                    </button>
                  </form>
                </div>
              </section>
            </div>

            <div className="fb-grid-2">
              <section className="fb-card">
                <div className="fb-card-body">
                  <div className="panel-head" style={{ marginBottom: '0.9rem' }}>
                    <h2 className="panel-title">Inventory Batches</h2>
                    <span className="fb-pill fb-pill-neutral">{dashboard?.inventory?.length || 0} batches</span>
                  </div>
                  {(dashboard?.inventory || []).length > 0 ? (
                    <div className="shift-list">
                      {(dashboard?.inventory || []).map((b) => (
                        <div key={b.id} className="shift-row">
                          <span className="fact-icon"><Icon name="package" size={15} /></span>
                          <div className="shift-copy">
                            <div className="shift-time">{b.batchCode} · {b.title}</div>
                            <div className="shift-meta">
                              Remaining: {b.remainingQty} / {b.quantity} {b.unit} · Safe until {new Date(b.safeConsumptionDeadline).toLocaleString()}
                            </div>
                          </div>
                          <StatusBadge status={b.status} />
                        </div>
                      ))}
                    </div>
                  ) : (
                    <div className="empty-mini">No inventory batches recorded yet.</div>
                  )}
                </div>
              </section>

              <section className="fb-card">
                <div className="fb-card-body">
                  <div className="panel-head" style={{ marginBottom: '0.9rem' }}>
                    <h2 className="panel-title">Connected NGOs &amp; Onward Transfers</h2>
                  </div>
                  <form onSubmit={handleAddPartnership} className="inline-form" style={{ marginBottom: '1rem', alignItems: 'flex-end' }}>
                    <div className="fb-field" style={{ flex: 1, minWidth: 160 }}>
                      <label className="fb-label">Partner NGO Org ID</label>
                      <input type="number" className="fb-input" required placeholder="Partner NGO Org ID" value={partnerOrgId} onChange={(e) => setPartnerOrgId(e.target.value)} />
                    </div>
                    <button className="fb-btn fb-btn-outline fb-btn-sm" type="submit">Link NGO</button>
                  </form>
                  <form onSubmit={handleTransfer} className="form-stack">
                    <div className="fb-field">
                      <label className="fb-label">Batch</label>
                      <select className="fb-select" required value={transferForm.batchId} onChange={(e) => setTransferForm({ ...transferForm, batchId: e.target.value })}>
                        <option value="">Select batch...</option>
                        {(dashboard?.inventory || []).filter((b) => b.remainingQty > 0 && b.status !== 'REJECTED').map((b) => (
                          <option key={b.id} value={b.id}>{b.batchCode} ({b.remainingQty} {b.unit})</option>
                        ))}
                      </select>
                    </div>
                    <div className="fb-field">
                      <label className="fb-label">Partner NGO</label>
                      <select className="fb-select" required value={transferForm.partnerNgoOrgId} onChange={(e) => setTransferForm({ ...transferForm, partnerNgoOrgId: e.target.value })}>
                        <option value="">Select partner NGO...</option>
                        {(dashboard?.partnerships || []).map((p) => (
                          <option key={p.id} value={p.partnerNgoOrgId}>{p.partnerNgoName}</option>
                        ))}
                      </select>
                    </div>
                    <div className="inline-form" style={{ alignItems: 'flex-end' }}>
                      <div className="fb-field" style={{ flex: 1 }}>
                        <label className="fb-label">Quantity</label>
                        <input type="number" step="0.001" min="0.001" className="fb-input" value={transferForm.quantity} onChange={(e) => setTransferForm({ ...transferForm, quantity: e.target.value })} />
                      </div>
                      <button className="fb-btn fb-btn-primary fb-btn-sm" type="submit">
                        <Icon name="send" size={15} />
                        Transfer Onward
                      </button>
                    </div>
                  </form>
                </div>
              </section>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
