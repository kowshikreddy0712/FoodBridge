import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import Navbar from './components/Navbar';
import Home from './pages/Home';
import Login from './pages/Login';
import Register from './pages/Register';
import DonorDashboard from './pages/DonorDashboard';
import RecipientDiscovery from './pages/RecipientDiscovery';
import VolunteerWorkspace from './pages/VolunteerWorkspace';
import SponsorDashboard from './pages/SponsorDashboard';
import ImpactReport from './pages/ImpactReport';
import HungerMap from './pages/HungerMap';
import VerificationPortal from './pages/VerificationPortal';
import CommunityPages from './pages/CommunityPages';
import AdminDashboard from './pages/AdminDashboard';

function PrivateRoute({ children, allowedRoles }) {
  const { user, loading } = useAuth();

  if (loading) {
    return <div className="route-loading" role="status"><span className="auth-spinner" /> Loading your FoodBridge workspace…</div>;
  }

  if (!user) {
    return <Navigate to="/login" replace />;
  }

  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return <Navigate to="/" replace />;
  }

  return children;
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
      <div className="app-shell">
          <a className="skip-link" href="#main-content">Skip to content</a>
          <Navbar />
          <main className="flex-grow" id="main-content" tabIndex="-1">
            <Routes>
              <Route path="/" element={<Home />} />
              <Route path="/login" element={<Login />} />
              <Route path="/register" element={<Register />} />

              <Route path="/donor" element={
                <PrivateRoute allowedRoles={['DONOR', 'ADMIN']}>
                  <DonorDashboard />
                </PrivateRoute>
              } />

              <Route path="/recipient" element={
                <PrivateRoute allowedRoles={['RECIPIENT', 'ADMIN']}>
                  <RecipientDiscovery />
                </PrivateRoute>
              } />

              <Route path="/volunteer-workspace" element={
                <PrivateRoute allowedRoles={['VOLUNTEER', 'ADMIN']}>
                  <VolunteerWorkspace />
                </PrivateRoute>
              } />

              <Route path="/sponsor-dashboard" element={
                <PrivateRoute allowedRoles={['DONOR', 'ADMIN']}>
                  <SponsorDashboard />
                </PrivateRoute>
              } />

              <Route path="/hunger-map" element={
                <PrivateRoute>
                  <HungerMap />
                </PrivateRoute>
              } />

              <Route path="/verification" element={
                <PrivateRoute allowedRoles={['VOLUNTEER', 'ADMIN']}>
                  <VerificationPortal />
                </PrivateRoute>
              } />

              <Route path="/reports" element={
                <PrivateRoute>
                  <ImpactReport />
                </PrivateRoute>
              } />

              <Route path="/admin" element={
                <PrivateRoute allowedRoles={['ADMIN']}>
                  <AdminDashboard />
                </PrivateRoute>
              } />

              <Route path="/about" element={<CommunityPages />} />
              <Route path="/programs" element={<CommunityPages />} />
              <Route path="/programs/:programId" element={<CommunityPages />} />
              <Route path="/events" element={<CommunityPages />} />
              <Route path="/events/:eventId" element={<CommunityPages />} />
              <Route path="/volunteer" element={<CommunityPages />} />
              <Route path="/donate" element={<CommunityPages />} />
              <Route path="/blog" element={<CommunityPages />} />
              <Route path="/blog/:slug" element={<CommunityPages />} />
              <Route path="/contact" element={<CommunityPages />} />
              <Route path="/privacy-policy" element={<CommunityPages />} />
              <Route path="/terms" element={<CommunityPages />} />

              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </main>
        </div>
      </BrowserRouter>
    </AuthProvider>
  );
}
