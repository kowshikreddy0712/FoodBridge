import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Circle, CircleMarker, MapContainer, Popup, TileLayer, Tooltip } from 'react-leaflet';
import { AlertCircle, CheckCircle2, MapPin, Pause, Play, RefreshCw, Utensils, Users } from 'lucide-react';
import { Link } from 'react-router-dom';
import 'leaflet/dist/leaflet.css';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import { andhraPradeshDistricts } from '../data/andhraPradeshDistricts';
import { addDemoNeed, resolveDemoNeed, simulateHungerDistricts } from '../data/demoReports';

const numberFormat = new Intl.NumberFormat('en-IN');
const demoUpdateInterval = 5000;

const zoneStyles = {
  RED: { color: '#cf4436', fillColor: '#e65b4c', label: 'High unmet need' },
  YELLOW: { color: '#c78b19', fillColor: '#edb640', label: 'Some unmet need' },
  GREEN: { color: '#39805b', fillColor: '#60a878', label: 'Need covered' },
  NO_DATA: { color: '#68736c', fillColor: '#a3aaa5', label: 'No reports today' }
};

function districtStyle(status) {
  return zoneStyles[status] || zoneStyles.NO_DATA;
}

function DistrictZone({ district, onSelect }) {
  const style = districtStyle(district.hungerStatus);
  const radius = district.hungerStatus === 'NO_DATA'
    ? 6500
    : Math.min(26000, 10000 + district.unmetMeals * 4);

  return (
    <Circle
      center={[district.latitude, district.longitude]}
      radius={radius}
      pathOptions={{
        className: `hunger-zone hunger-zone-${district.hungerStatus.toLowerCase()}`,
        color: style.color,
        fillColor: style.fillColor,
        fillOpacity: district.hungerStatus === 'NO_DATA' ? 0.22 : 0.42,
        opacity: 0.85,
        weight: 2
      }}
      eventHandlers={{ click: () => onSelect(district) }}
    >
      <Tooltip>{district.district} · {style.label}</Tooltip>
      <Popup>
        <div className="hunger-map-popup">
          <strong>{district.district}</strong>
          <span>{style.label}</span>
          {district.recipientReports > 0 ? (
            <>
              <span>Daily need: {numberFormat.format(district.dailyMealRequirement)} meals</span>
              <span>Available portions: {numberFormat.format(district.availableMealPortions)}</span>
              <span>Unmet: {numberFormat.format(district.unmetMeals)} meals</span>
            </>
          ) : (
            <span>No recipient need reports for today.</span>
          )}
        </div>
      </Popup>
    </Circle>
  );
}

export default function HungerMap() {
  const { user } = useAuth();
  const [districts, setDistricts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [loadError, setLoadError] = useState('');
  const [isDemo, setIsDemo] = useState(false);
  const [simulationRunning, setSimulationRunning] = useState(true);
  const [simulationTick, setSimulationTick] = useState(0);
  const [pendingNeeds, setPendingNeeds] = useState({});
  const [demoFormData, setDemoFormData] = useState({ district: '', requiredMeals: '' });
  const [demoFormMessage, setDemoFormMessage] = useState('');
  const [demoFormError, setDemoFormError] = useState(false);
  const [selectedDistrict, setSelectedDistrict] = useState(null);
  const [formData, setFormData] = useState({ district: '', requiredMeals: '' });
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState('');
  const [formSuccess, setFormSuccess] = useState('');

  const loadDistricts = useCallback(async (isRefresh = false) => {
    if (isRefresh) setRefreshing(true);
    else setLoading(true);
    setLoadError('');

    try {
      const response = await api.get('/reports/hunger-map');
      if (!response.data.some(district => district.recipientReports > 0)) {
        const sampleDistricts = simulateHungerDistricts(0);
        setDistricts(current => current.length ? current : sampleDistricts);
        setIsDemo(true);
        setSelectedDistrict(current => sampleDistricts.find(district => district.district === current?.district) || sampleDistricts.find(district => district.hungerStatus === 'RED'));
        setLoadError('No live food-need reports yet. Running the auto-updating sample simulation.');
        return;
      }

      setDistricts(response.data);
      setIsDemo(false);
      setLoadError('');
      setSelectedDistrict(current => {
        if (!current) return response.data.find(district => district.hungerStatus !== 'NO_DATA') || response.data[0] || null;
        return response.data.find(district => district.district === current.district) || null;
      });
    } catch {
      setDistricts(current => current.length ? current : simulateHungerDistricts(0));
      setIsDemo(true);
      setSelectedDistrict(current => current || simulateHungerDistricts(0).find(district => district.hungerStatus === 'RED'));
      setLoadError('Showing sample data because live food-access reports are unavailable.');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    loadDistricts();
  }, [loadDistricts]);

  useEffect(() => {
    if (!isDemo || !simulationRunning) return undefined;

    const timer = window.setInterval(() => {
      setSimulationTick(currentTick => currentTick + 1);
    }, demoUpdateInterval);

    return () => window.clearInterval(timer);
  }, [isDemo, simulationRunning]);

  useEffect(() => {
    if (!isDemo) return;
    const nextDistricts = simulateHungerDistricts(simulationTick, pendingNeeds);
    setDistricts(nextDistricts);
    setSelectedDistrict(current => nextDistricts.find(district => district.district === current?.district) || nextDistricts[0]);
  }, [isDemo, simulationTick, pendingNeeds]);

  const totals = useMemo(() => districts.reduce((summary, district) => ({
    required: summary.required + district.dailyMealRequirement,
    available: summary.available + district.availableMealPortions,
    unmet: summary.unmet + district.unmetMeals,
    reports: summary.reports + district.recipientReports,
    redZones: summary.redZones + Number(district.hungerStatus === 'RED')
  }), { required: 0, available: 0, unmet: 0, reports: 0, redZones: 0 }), [districts]);

  const submitDailyNeed = async (event) => {
    event.preventDefault();
    setFormError('');
    setFormSuccess('');
    setSubmitting(true);

    try {
      if (isDemo) {
        setFormError('Live reporting is unavailable in sample mode. Start the backend to submit a real requirement.');
        return;
      }
      await api.post('/reports/hunger-map/requirements', {
        district: formData.district,
        requiredMeals: Number(formData.requiredMeals)
      });
      setFormSuccess('Today’s food requirement was reported. The district map has been updated.');
      await loadDistricts(true);
    } catch (error) {
      setFormError(error.response?.data?.message || 'Your daily requirement could not be submitted. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  const submitDemoNeed = (event) => {
    event.preventDefault();
    const requiredMeals = Number(demoFormData.requiredMeals);
    if (!demoFormData.district || !Number.isInteger(requiredMeals) || requiredMeals < 1 || requiredMeals > 100000) {
      setDemoFormMessage('Choose a district and enter a meal count between 1 and 100,000.');
      setDemoFormError(true);
      return;
    }

    const nextPendingNeeds = addDemoNeed(pendingNeeds, demoFormData.district, requiredMeals);
    const nextDistricts = simulateHungerDistricts(simulationTick, nextPendingNeeds);
    setDemoFormError(false);
    setPendingNeeds(nextPendingNeeds);
    setDistricts(nextDistricts);
    setSelectedDistrict(nextDistricts.find(district => district.district === demoFormData.district));
    setDemoFormMessage(`Added ${numberFormat.format(requiredMeals)} meals to ${demoFormData.district}. This need stays active until resolved.`);
    setDemoFormData(current => ({ ...current, requiredMeals: '' }));
  };

  const resolvePendingNeed = (districtName) => {
    const nextPendingNeeds = resolveDemoNeed(pendingNeeds, districtName);
    const nextDistricts = simulateHungerDistricts(simulationTick, nextPendingNeeds);
    setPendingNeeds(nextPendingNeeds);
    setDistricts(nextDistricts);
    setSelectedDistrict(nextDistricts.find(district => district.district === districtName));
    setDemoFormMessage(`Resolved the sample need for ${districtName}.`);
    setDemoFormError(false);
  };

  const selectedStyle = selectedDistrict ? districtStyle(selectedDistrict.hungerStatus) : null;

  return (
    <div className="app-dashboard hunger-page max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <header className="hunger-page-header">
        <div>
          <p className="eyebrow"><span className="eyebrow-dot" /> ANDHRA PRADESH · FOOD ACCESS</p>
          <h1>Where need meets <em>good food.</em></h1>
          <p>Explore daily food requirements and available meal portions across Andhra Pradesh. Red areas need more support; green areas are currently covered.</p>
        </div>
        <div className="hunger-page-actions">
          {isDemo && <button type="button" className="hunger-refresh hunger-simulation-toggle" onClick={() => setSimulationRunning(running => !running)}>
            {simulationRunning ? <Pause size={15} /> : <Play size={15} />}
            {simulationRunning ? 'Pause live demo' : 'Resume live demo'}
          </button>}
          <button type="button" className="hunger-refresh" onClick={() => loadDistricts(true)} disabled={refreshing || loading}>
            <RefreshCw size={16} className={refreshing ? 'hunger-spinning' : ''} />
            {refreshing ? 'Updating…' : 'Refresh map'}
          </button>
        </div>
      </header>

      {loadError && <div className="hunger-alert" role="status"><AlertCircle size={18} />{loadError}</div>}

      <section className="hunger-summary" aria-label="Today's food access summary">
        <article><span>Meals requested today</span><strong>{numberFormat.format(totals.required)}</strong><small>Across {numberFormat.format(totals.reports)} recipient reports{isDemo ? ' · sample' : ''}</small></article>
        <article><span>Meal portions available</span><strong>{numberFormat.format(totals.available)}</strong><small>From active donor listings marked “Portion”</small></article>
        <article className={totals.unmet > 0 ? 'hunger-summary-alert' : ''}><span>Unmet meals</span><strong>{numberFormat.format(totals.unmet)}</strong><small>{numberFormat.format(totals.redZones)} high-need districts</small></article>
      </section>

      <section className="hunger-map-layout">
        <div className="hunger-map-card">
          <div className="hunger-map-card-header">
            <div>
              <h2>District food-access map</h2>
              <p>{isDemo ? `Demo updates every ${demoUpdateInterval / 1000} seconds across all districts. ` : ''}Circle size grows with the reported unmet meal count. Select a district for details.</p>
            </div>
            <label className="hunger-district-picker">
              <MapPin size={14} />
              <span className="sr-only">Select a district to inspect</span>
              <select
                aria-label="Select a district to inspect"
                value={selectedDistrict?.district || ''}
                onChange={event => setSelectedDistrict(districts.find(district => district.district === event.target.value) || null)}
              >
                <option value="">Select district</option>
                {districts.map(district => <option key={district.district} value={district.district}>{district.district}</option>)}
              </select>
            </label>
          </div>
          <div className="hunger-map-canvas-wrap">
            {loading ? (
              <div className="hunger-map-loading" role="status">Loading Andhra Pradesh map…</div>
            ) : (
              <MapContainer
                className="hunger-map-canvas"
                center={[16.35, 80.55]}
                zoom={6}
                minZoom={5}
                maxZoom={11}
                scrollWheelZoom
                zoomControl
              >
                <TileLayer
                  attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
                  url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
                />
                {districts.map(district => (
                  <DistrictZone key={district.district} district={district} onSelect={setSelectedDistrict} />
                ))}
                {selectedDistrict && (
                  <CircleMarker
                    center={[selectedDistrict.latitude, selectedDistrict.longitude]}
                    radius={5}
                    pathOptions={{ color: '#fff', weight: 2, fillColor: selectedStyle.color, fillOpacity: 1 }}
                    interactive={false}
                  />
                )}
              </MapContainer>
            )}
          </div>
          <div className="hunger-map-legend" aria-label="Map legend">
            {['RED', 'YELLOW', 'GREEN', 'NO_DATA'].map(status => (
              <span key={status}><i className={`hunger-legend-dot hunger-legend-${status.toLowerCase()}`} />{zoneStyles[status].label}</span>
            ))}
          </div>
        </div>

        <aside className="hunger-map-sidebar">
          <section className="hunger-detail-card" aria-live="polite">
            <div className="hunger-sidebar-heading">
              <div><p className="eyebrow">DISTRICT SNAPSHOT</p><h2>{selectedDistrict?.district || 'Select a district'}</h2></div>
              {selectedDistrict && <span className={`hunger-status hunger-status-${selectedDistrict.hungerStatus.toLowerCase()}`}><i />{selectedStyle.label}</span>}
            </div>
            {selectedDistrict ? (
              <>
                <div className="hunger-detail-metrics">
                  <div><span>Daily requirement</span><strong>{numberFormat.format(selectedDistrict.dailyMealRequirement)} <small>meals</small></strong></div>
                  <div><span>Available food</span><strong>{numberFormat.format(selectedDistrict.availableMealPortions)} <small>portions</small></strong></div>
                  <div><span>Unmet need</span><strong className={selectedDistrict.unmetMeals > 0 ? 'hunger-number-red' : ''}>{numberFormat.format(selectedDistrict.unmetMeals)} <small>meals</small></strong></div>
                  <div><span>Active listings</span><strong>{numberFormat.format(selectedDistrict.activeSurplusListings)}</strong></div>
                </div>
                <p className="hunger-detail-note">
                  {selectedDistrict.recipientReports > 0
                    ? `${selectedDistrict.recipientReports} recipient ${selectedDistrict.recipientReports === 1 ? 'report' : 'reports'} counted for today.`
                    : 'No food requirement has been reported for this district today.'}
                </p>
              </>
            ) : <p className="hunger-detail-note">Choose a colored district on the map to see its reported needs and food availability.</p>}
          </section>

          {isDemo ? (
            <section className="hunger-report-card">
              <div className="hunger-report-title"><span><Utensils size={18} /></span><div><h2>Report a sample need</h2><p>Reports add together and stay active until resolved.</p></div></div>
              <form onSubmit={submitDemoNeed}>
                <label htmlFor="demo-need-district">District</label>
                <select
                  id="demo-need-district"
                  required
                  value={demoFormData.district}
                  onChange={event => setDemoFormData(current => ({ ...current, district: event.target.value }))}
                >
                  <option value="">Select district</option>
                  {andhraPradeshDistricts.map(district => <option key={district} value={district}>{district}</option>)}
                </select>
                <label htmlFor="demo-need-meals">Meals needed today</label>
                <input
                  id="demo-need-meals"
                  type="number"
                  min="1"
                  max="100000"
                  step="1"
                  required
                  value={demoFormData.requiredMeals}
                  onChange={event => setDemoFormData(current => ({ ...current, requiredMeals: event.target.value }))}
                  placeholder="For example, 120"
                />
                {demoFormMessage && <p className={`hunger-form-message ${demoFormError ? 'hunger-form-error' : 'hunger-form-success'}`} role={demoFormError ? 'alert' : 'status'}>{demoFormError ? <AlertCircle size={15} /> : <CheckCircle2 size={15} />}{demoFormMessage}</p>}
                <button className="hunger-submit" type="submit">Add need to map</button>
              </form>
              {Object.entries(pendingNeeds).length > 0 && <div className="hunger-pending-needs">
                <h3>Unresolved sample needs</h3>
                {Object.entries(pendingNeeds).map(([district, meals]) => (
                  <div className="hunger-pending-need" key={district}>
                    <span><strong>{district}</strong><small>{numberFormat.format(meals)} meals outstanding</small></span>
                    <button type="button" onClick={() => resolvePendingNeed(district)}>Resolve</button>
                  </div>
                ))}
              </div>}
            </section>
          ) : user?.role === 'RECIPIENT' ? (
            <section className="hunger-report-card">
              <div className="hunger-report-title"><span><Utensils size={18} /></span><div><h2>Report today’s need</h2><p>Share your organization’s meal requirement.</p></div></div>
              <form onSubmit={submitDailyNeed}>
                <label htmlFor="need-district">District</label>
                <select
                  id="need-district"
                  required
                  value={formData.district}
                  onChange={event => setFormData(current => ({ ...current, district: event.target.value }))}
                >
                  <option value="">Select district</option>
                  {andhraPradeshDistricts.map(district => <option key={district} value={district}>{district}</option>)}
                </select>
                <label htmlFor="need-meals">Meals needed today</label>
                <input
                  id="need-meals"
                  type="number"
                  min="1"
                  max="100000"
                  step="1"
                  required
                  value={formData.requiredMeals}
                  onChange={event => setFormData(current => ({ ...current, requiredMeals: event.target.value }))}
                  placeholder="For example, 120"
                />
                {formError && <p className="hunger-form-message hunger-form-error" role="alert"><AlertCircle size={15} />{formError}</p>}
                {formSuccess && <p className="hunger-form-message hunger-form-success" role="status"><CheckCircle2 size={15} />{formSuccess}</p>}
                <button className="hunger-submit" type="submit" disabled={submitting}>
                  {submitting ? 'Submitting…' : 'Submit daily requirement'}
                </button>
              </form>
            </section>
          ) : (
            <section className="hunger-donor-note">
              <div><Users size={18} /><h2>Find where to help</h2></div>
              <p>Red zones have the largest reported meal gaps. Choose a district when publishing a portion-based listing to make your food visible in the map totals.</p>
              {user?.role === 'DONOR' && <Link to="/donor">Manage food listings <span aria-hidden="true">→</span></Link>}
            </section>
          )}

          <p className="hunger-data-note">{isDemo ? 'Sample figures are for demonstration only and do not represent live recipient needs or donor inventory. ' : ''}Coverage compares today’s recipient reports with unreserved, unexpired listings measured in meal portions. Other listing units are shown as active listings but are not converted into meals.</p>
        </aside>
      </section>
    </div>
  );
}
