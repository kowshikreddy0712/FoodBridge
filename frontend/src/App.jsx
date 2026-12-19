import React, { Suspense, lazy, useEffect } from 'react';
import { BrowserRouter, Navigate, Route, Routes, useLocation } from 'react-router-dom';
import Footer from './components/Footer';
import Navbar from './components/Navbar';
import { AuthProvider, useAuth } from './context/AuthContext';
import { ThemeProvider } from './context/ThemeContext';
import { ToastProvider } from './context/ToastContext';

const AuthPage = lazy(() => import('./pages/AuthPage'));
const AvailabilityPage = lazy(() => import('./pages/AvailabilityPage'));
const CommunityKitchenPage = lazy(() => import('./pages/CommunityKitchenPage'));
const DonorDashboard = lazy(() => import('./pages/DonorDashboard'));
const EventsPage = lazy(() => import('./pages/EventsPage'));
const FoodPassportPage = lazy(() => import('./pages/FoodPassportPage'));
const FoodRequestsPage = lazy(() => import('./pages/FoodRequestsPage'));
const HandoverVerificationPage = lazy(() => import('./pages/HandoverVerificationPage'));
const HungerMapPage = lazy(() => import('./pages/HungerMapPage'));
const ImpactDashboard = lazy(() => import('./pages/ImpactDashboard'));
const LandingPage = lazy(() => import('./pages/LandingPage'));
const ListingDetailsPage = lazy(() => import('./pages/ListingDetailsPage'));
const NotificationsPage = lazy(() => import('./pages/NotificationsPage'));
const PickupsPage = lazy(() => import('./pages/PickupsPage'));
const RecipientDiscovery = lazy(() => import('./pages/RecipientDiscovery'));
const SmartDiscoveryPage = lazy(() => import('./pages/SmartDiscoveryPage'));
const VolunteerRoutePage = lazy(() => import('./pages/VolunteerRoutePage'));
const VolunteerSourcingPage = lazy(() => import('./pages/VolunteerSourcingPage'));
const WasteDiversionPage = lazy(() => import('./pages/WasteDiversionPage'));

function ScrollToTop() {
  const { pathname } = useLocation();
  useEffect(() => {
    window.scrollTo({ top: 0, behavior: 'instant' in window ? 'auto' : 'auto' });
  }, [pathname]);
  return null;
}

function PageFallback() {
  return (
    <div className="fb-page">
      <div className="fb-container">
        <div className="skeleton-stack" aria-label="Loading page" role="status">
          <div className="fb-skeleton" style={{ height: 26, width: 140 }} />
          <div className="fb-skeleton" style={{ height: 42, width: 'min(420px, 70%)' }} />
          <div className="fb-skeleton" style={{ height: 190 }} />
        </div>
      </div>
    </div>
  );
}

function ProtectedRoute({ children, roles }) {
  const { user, loading } = useAuth();
  if (loading) {
    return <PageFallback />;
  }
  if (!user) return <Navigate to="/auth" replace />;
  if (roles && !roles.includes(user.role)) return <Navigate to="/" replace />;
  return children;
}

export default function App() {
  return (
    <ThemeProvider>
      <ToastProvider>
        <AuthProvider>
          <BrowserRouter>
            <ScrollToTop />
            <a className="skip-link" href="#main-content">Skip to main content</a>
            <div className="app-shell">
              <Navbar />
              <main id="main-content" className="app-main" tabIndex={-1}>
                <Suspense fallback={<PageFallback />}>
                  <Routes>
                    <Route path="/" element={<LandingPage />} />
                    <Route path="/auth" element={<AuthPage />} />
                    <Route path="/donor" element={<ProtectedRoute roles={['DONOR']}><DonorDashboard /></ProtectedRoute>} />
                    <Route path="/waste-diversion" element={<ProtectedRoute roles={['DONOR']}><WasteDiversionPage /></ProtectedRoute>} />
                    <Route path="/events" element={<ProtectedRoute><EventsPage /></ProtectedRoute>} />
                    <Route path="/discover" element={<ProtectedRoute roles={['RECIPIENT']}><RecipientDiscovery /></ProtectedRoute>} />
                    <Route path="/smart-discovery" element={<ProtectedRoute roles={['RECIPIENT']}><SmartDiscoveryPage /></ProtectedRoute>} />
                    <Route path="/kitchen" element={<ProtectedRoute roles={['RECIPIENT']}><CommunityKitchenPage /></ProtectedRoute>} />
                    <Route path="/sourcing" element={<ProtectedRoute roles={['VOLUNTEER']}><VolunteerSourcingPage /></ProtectedRoute>} />
                    <Route path="/routes" element={<ProtectedRoute roles={['VOLUNTEER']}><VolunteerRoutePage /></ProtectedRoute>} />
                    <Route path="/requests" element={<ProtectedRoute><FoodRequestsPage /></ProtectedRoute>} />
                    <Route path="/availability" element={<ProtectedRoute><AvailabilityPage /></ProtectedRoute>} />
                    <Route path="/hunger-map" element={<ProtectedRoute><HungerMapPage /></ProtectedRoute>} />
                    <Route path="/listings/:id" element={<ProtectedRoute><ListingDetailsPage /></ProtectedRoute>} />
                    <Route path="/pickups" element={<ProtectedRoute><PickupsPage /></ProtectedRoute>} />
                    <Route path="/pickups/:id/verify" element={<ProtectedRoute><HandoverVerificationPage /></ProtectedRoute>} />
                    <Route path="/passport/:reference" element={<ProtectedRoute><FoodPassportPage /></ProtectedRoute>} />
                    <Route path="/impact" element={<ProtectedRoute roles={['DONOR', 'RECIPIENT']}><ImpactDashboard /></ProtectedRoute>} />
                    <Route path="/notifications" element={<ProtectedRoute><NotificationsPage /></ProtectedRoute>} />
                    <Route path="*" element={<Navigate to="/" replace />} />
                  </Routes>
                </Suspense>
              </main>
              <Footer />
            </div>
          </BrowserRouter>
        </AuthProvider>
      </ToastProvider>
    </ThemeProvider>
  );
}
