import React, { useEffect, useRef, useState } from 'react';
import { Link, NavLink, useLocation, useNavigate } from 'react-router-dom';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import Icon from './Icon';
import StatusBadge from './StatusBadge';

function getInitials(name) {
  if (!name) return 'FB';
  return name
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0].toUpperCase())
    .join('') || 'FB';
}

function getNavItems(user) {
  if (!user) return [];
  const items = [];
  if (user.role === 'DONOR') {
    items.push(
      { to: '/donor', label: 'Donor Studio', icon: 'leaf' },
      { to: '/events', label: 'Events', icon: 'calendar' },
      { to: '/waste-diversion', label: 'Waste Diversion', icon: 'recycle' }
    );
  }
  if (user.role === 'RECIPIENT') {
    items.push(
      { to: '/discover', label: 'Marketplace', icon: 'grid' },
      { to: '/smart-discovery', label: 'Smart Discovery', icon: 'compass' },
      { to: '/kitchen', label: 'NightBridge', icon: 'utensils' }
    );
  }
  if (user.role === 'VOLUNTEER') {
    items.push(
      { to: '/sourcing', label: 'Sourcing & ID', icon: 'shield' },
      { to: '/routes', label: 'Route Optimizer', icon: 'route' }
    );
  }
  items.push(
    { to: '/requests', label: 'Requests', icon: 'inbox' },
    { to: '/availability', label: 'Availability', icon: 'clock' },
    { to: '/pickups', label: user.role === 'VOLUNTEER' ? 'My Tasks' : 'Pickups', icon: 'truck' },
    { to: '/hunger-map', label: 'Hunger Map', icon: 'mapPin' }
  );
  if (user.role !== 'VOLUNTEER') {
    items.push({ to: '/impact', label: 'Impact', icon: 'chart' });
  }
  return items;
}

export default function Navbar() {
  const { user, organization, logout } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const navigate = useNavigate();
  const location = useLocation();
  const [unreadCount, setUnreadCount] = useState(0);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [userMenuOpen, setUserMenuOpen] = useState(false);
  const userMenuRef = useRef(null);

  useEffect(() => {
    if (!user) {
      setUnreadCount(0);
      return;
    }
    let active = true;
    const fetchUnread = async () => {
      try {
        const res = await api.get('/notifications?size=1');
        if (active) setUnreadCount(res.data.unreadCount || 0);
      } catch {
        // ignore polling error
      }
    };
    fetchUnread();
    const timer = setInterval(fetchUnread, 15000);
    return () => {
      active = false;
      clearInterval(timer);
    };
  }, [user, location.pathname]);

  useEffect(() => {
    setMobileOpen(false);
    setUserMenuOpen(false);
  }, [location.pathname]);

  useEffect(() => {
    if (!userMenuOpen) return undefined;
    const handlePointer = (e) => {
      if (userMenuRef.current && !userMenuRef.current.contains(e.target)) {
        setUserMenuOpen(false);
      }
    };
    const handleKey = (e) => {
      if (e.key === 'Escape') setUserMenuOpen(false);
    };
    document.addEventListener('mousedown', handlePointer);
    document.addEventListener('keydown', handleKey);
    return () => {
      document.removeEventListener('mousedown', handlePointer);
      document.removeEventListener('keydown', handleKey);
    };
  }, [userMenuOpen]);

  useEffect(() => {
    if (!mobileOpen) return undefined;
    const handleKey = (e) => {
      if (e.key === 'Escape') setMobileOpen(false);
    };
    document.addEventListener('keydown', handleKey);
    return () => document.removeEventListener('keydown', handleKey);
  }, [mobileOpen]);

  useEffect(() => {
    document.body.style.overflow = mobileOpen ? 'hidden' : '';
    return () => {
      document.body.style.overflow = '';
    };
  }, [mobileOpen]);

  const handleLogout = async () => {
    setUserMenuOpen(false);
    setMobileOpen(false);
    await logout();
    navigate('/');
  };

  const navItems = getNavItems(user);
<<<<<<< HEAD
  const isLandingPage = location.pathname === '/';

  return (
    <>
      <header className={`site-header no-print${isLandingPage ? ' site-header-home' : ''}`}>
=======

  return (
    <>
      <header className="site-header no-print">
>>>>>>> fd2af2f441df21c144d383602344a7077efadf1f
        <div className="fb-container nav-inner">
        <Link className="nav-brand" to="/" aria-label="FoodBridge home">
          <span className="brand-mark" aria-hidden="true">
            <Icon name="leaf" size={19} strokeWidth={2} />
          </span>
          <span className="brand-text-wrap">
            <span className="brand-text">FoodBridge</span>
            <span className="brand-sub">Surplus rescue network</span>
          </span>
        </Link>

        {!user ? (
          <nav className="nav-public" aria-label="Primary">
            <a className="nav-link" href="/#how-it-works">How it works</a>
            <a className="nav-link" href="/#available-surplus">Available food</a>
            <a className="nav-link" href="/#impact-sdg">Impact</a>
          </nav>
        ) : (
          <nav className="nav-links" aria-label="Primary">
            {navItems.map((item) => (
              <NavLink
                key={item.to}
                className={({ isActive }) => `nav-link${isActive ? ' active' : ''}`}
                to={item.to}
              >
                <Icon name={item.icon} size={15} />
                <span>{item.label}</span>
              </NavLink>
            ))}
          </nav>
        )}

        <div className="nav-actions">
          <button
            type="button"
            className="icon-btn"
            onClick={toggleTheme}
            aria-label={`Switch to ${theme === 'dark' ? 'light' : 'dark'} theme`}
            title={`Switch to ${theme === 'dark' ? 'light' : 'dark'} theme`}
          >
            <Icon name={theme === 'dark' ? 'sun' : 'moon'} size={18} />
          </button>

          {!user ? (
            <>
              <Link className="fb-btn fb-btn-outline fb-btn-sm nav-desktop-only" to="/auth">Sign in</Link>
              <Link className="fb-btn fb-btn-primary fb-btn-sm nav-desktop-only" to="/auth?mode=register">
                Get started
                <Icon name="arrowRight" size={15} />
              </Link>
              <Link className="icon-btn nav-mobile-only" to="/auth?mode=register" aria-label="Get started">
                <Icon name="arrowUpRight" size={18} />
              </Link>
            </>
          ) : (
            <>
              <Link
                className="icon-btn nav-bell"
                to="/notifications"
                aria-label={`Alerts${unreadCount > 0 ? `, ${unreadCount} unread` : ''}`}
                title="Alerts"
              >
                <Icon name="bell" size={18} />
                {unreadCount > 0 && <span className="nav-badge">{unreadCount > 9 ? '9+' : unreadCount}</span>}
              </Link>

              <div className="nav-user" ref={userMenuRef}>
                <button
                  type="button"
                  className={`nav-user-trigger${userMenuOpen ? ' open' : ''}`}
                  onClick={() => setUserMenuOpen((prev) => !prev)}
                  aria-haspopup="menu"
                  aria-expanded={userMenuOpen}
                >
                  <span className="nav-avatar" aria-hidden="true">{getInitials(user.name)}</span>
                  <span className="nav-user-meta">
                    <span className="nav-user-name">{user.name}</span>
                    <span className="nav-user-role">{organization ? organization.name : user.role}</span>
                  </span>
                  <Icon name="chevronDown" size={15} />
                </button>

                {userMenuOpen && (
                  <div className="nav-user-panel" role="menu">
                    <div className="nav-user-panel-head">
                      <div className="nav-user-panel-name">{user.name}</div>
                      <div className="nav-user-panel-org">
                        {organization ? organization.name : user.role}
                      </div>
                      <div className="nav-user-panel-tags">
                        <span className="fb-pill fb-pill-neutral">{user.role.replaceAll('_', ' ')}</span>
                        {organization && <StatusBadge status={organization.verificationStatus} />}
                      </div>
                    </div>
                    <Link className="nav-menu-item" to="/notifications" role="menuitem">
                      <Icon name="bell" size={16} />
                      Alerts
                      {unreadCount > 0 && <span className="nav-menu-count">{unreadCount}</span>}
                    </Link>
                    <Link className="nav-menu-item" to="/requests" role="menuitem">
                      <Icon name="inbox" size={16} />
                      Requests
                    </Link>
                    <button type="button" className="nav-menu-item danger" onClick={handleLogout} role="menuitem">
                      <Icon name="logout" size={16} />
                      Sign out
                    </button>
                  </div>
                )}
              </div>

              <button
                type="button"
                className="icon-btn nav-menu-btn"
                onClick={() => setMobileOpen((prev) => !prev)}
                aria-label={mobileOpen ? 'Close menu' : 'Open menu'}
                aria-expanded={mobileOpen}
              >
                <Icon name={mobileOpen ? 'x' : 'menu'} size={20} />
              </button>
            </>
          )}
        </div>
      </div>
      </header>

      {user && mobileOpen && (
        <>
          <div className="nav-scrim no-print" onClick={() => setMobileOpen(false)} aria-hidden="true" />
          <div className="mobile-drawer no-print" role="dialog" aria-label="Navigation menu" aria-modal="true">
            <div className="mobile-account">
              <span className="nav-avatar" aria-hidden="true">{getInitials(user.name)}</span>
              <div>
                <div className="nav-user-panel-name">{user.name}</div>
                <div className="nav-user-panel-org">{organization ? organization.name : user.role}</div>
              </div>
              {organization && <StatusBadge status={organization.verificationStatus} />}
            </div>
            <nav className="mobile-nav-grid" aria-label="Mobile navigation">
              {navItems.map((item) => (
                <NavLink
                  key={item.to}
                  className={({ isActive }) => `mobile-nav-link${isActive ? ' active' : ''}`}
                  to={item.to}
                  onClick={() => setMobileOpen(false)}
                >
                  <Icon name={item.icon} size={17} />
                  {item.label}
                </NavLink>
              ))}
              <NavLink
                className={({ isActive }) => `mobile-nav-link${isActive ? ' active' : ''}`}
                to="/notifications"
                onClick={() => setMobileOpen(false)}
              >
                <Icon name="bell" size={17} />
                Alerts
                {unreadCount > 0 && <span className="nav-menu-count">{unreadCount}</span>}
              </NavLink>
            </nav>
            <div className="mobile-drawer-foot">
              <button type="button" className="fb-btn fb-btn-outline fb-btn-block" onClick={handleLogout}>
                <Icon name="logout" size={16} />
                Sign out
              </button>
            </div>
          </div>
        </>
      )}
    </>
  );
}
