import { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { ArrowUpRight, Menu, Moon, Sun, UtensilsCrossed, X } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { getRoleHome } from '../utils/authRoutes';

const publicLinks = [
  ['About', '/about'],
  ['What we do', '/#programs'],
  ['Our impact', '/#impact'],
  ['Events', '/#events'],
  ['Get involved', '/volunteer'],
  ['Blog', '/blog'],
];

export default function Navbar() {
  const { user, logout } = useAuth();
  const location = useLocation();
  const [scrolled, setScrolled] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);
  const [progress, setProgress] = useState(0);
  const [darkMode, setDarkMode] = useState(() => document.documentElement.dataset.theme === 'dark');
  const isHome = location.pathname === '/';
  const dashboardPath = user ? getRoleHome(user.role) : '/';

  const toggleTheme = () => {
    const nextTheme = darkMode ? 'light' : 'dark';
    document.documentElement.dataset.theme = nextTheme;
    setDarkMode(nextTheme === 'dark');
    try {
      localStorage.setItem('foodbridge_theme', nextTheme);
    } catch (error) {
      console.warn('FoodBridge could not save the color theme preference.', error);
    }
  };

  useEffect(() => {
    const updateScroll = () => {
      setScrolled(window.scrollY > 24);
      const scrollable = document.documentElement.scrollHeight - window.innerHeight;
      setProgress(scrollable > 0 ? (window.scrollY / scrollable) * 100 : 0);
    };
    updateScroll();
    window.addEventListener('scroll', updateScroll, { passive: true });
    return () => window.removeEventListener('scroll', updateScroll);
  }, []);

  useEffect(() => {
    document.body.style.overflow = menuOpen ? 'hidden' : '';
    return () => { document.body.style.overflow = ''; };
  }, [menuOpen]);

  useEffect(() => {
    setMenuOpen(false);
  }, [location.pathname, location.hash]);

  useEffect(() => {
    const closeOnEscape = (event) => {
      if (event.key === 'Escape') setMenuOpen(false);
    };
    window.addEventListener('keydown', closeOnEscape);
    return () => window.removeEventListener('keydown', closeOnEscape);
  }, []);

  useEffect(() => {
    const titles = {
      '/': 'FoodBridge — Good food deserves a good home',
      '/about': 'Our story | FoodBridge',
      '/programs': 'Our programs | FoodBridge',
      '/events': 'Community events | FoodBridge',
      '/volunteer': 'Volunteer with us | FoodBridge',
      '/donate': 'Support local food rescue | FoodBridge',
      '/blog': 'Community stories | FoodBridge',
      '/contact': 'Contact FoodBridge',
      '/privacy-policy': 'Privacy policy | FoodBridge',
      '/terms': 'Terms of service | FoodBridge',
    };
    const title = titles[location.pathname] || 'FoodBridge — Good food deserves a good home';
    document.title = title;
    const description = document.querySelector('meta[name="description"]');
    if (description) description.setAttribute('content', 'FoodBridge connects surplus food donors, verified recipient organizations, and volunteers to build stronger, more nourished communities.');
  }, [location.pathname]);

  return (
    <header className={`site-nav${scrolled ? ' nav-scrolled' : ''}${isHome ? ' nav-home' : ''}`}>
      <div className="nav-progress" style={{ width: `${progress}%` }} />
      <div className="nav-inner">
        <Link to="/" className="brand-lockup" aria-label="FoodBridge home">
          <span className="brand-mark"><UtensilsCrossed size={18} /></span>
          <span>foodbridge<span className="brand-period">.</span></span>
        </Link>
        <nav className="desktop-nav" aria-label="Main navigation">
          {user ? <>
            <Link to={dashboardPath}>Workspace</Link>
            {user.role === 'DONOR' && <Link to="/donor">Your listings</Link>}
            {user.role === 'RECIPIENT' && <Link to="/recipient">Find food</Link>}
            {user.role === 'VOLUNTEER' && <Link to="/volunteer-workspace">Route Hub</Link>}
            {user.role === 'ADMIN' && <Link to="/admin">Admin</Link>}
            {user.role === 'DONOR' && <Link to="/sponsor-dashboard">Sponsor ESG</Link>}
            <Link to="/hunger-map">Hunger Map</Link>
            {(user.role === 'VOLUNTEER' || user.role === 'ADMIN') && <Link to="/verification">Handover</Link>}
            <Link to="/reports">Impact</Link>
          </> : <>
            {publicLinks.map(([label, href]) => <a href={href} key={label}>{label}</a>)}
            <Link to="/contact">Contact</Link>
          </>}
        </nav>
        <div className="nav-actions">
          <button type="button" className="theme-toggle" onClick={toggleTheme} aria-label={`Switch to ${darkMode ? 'light' : 'dark'} mode`} title={`Switch to ${darkMode ? 'light' : 'dark'} mode`}>
            {darkMode ? <Sun size={18} /> : <Moon size={18} />}
          </button>
          {user ? (
            <>
              <Link to={dashboardPath} className="nav-account">{user.name}</Link>
              <button type="button" className="nav-sign-in" onClick={logout}>Sign out</button>
            </>
          ) : <Link to="/login" className="nav-sign-in">Sign in</Link>}
          <Link to={user ? dashboardPath : '/register'} className="nav-cta">{user?.role === 'DONOR' ? 'Share food' : user ? 'Open workspace' : 'Get involved'} <ArrowUpRight size={15} /></Link>
          <button type="button" className="menu-toggle" onClick={() => setMenuOpen(!menuOpen)} aria-label={menuOpen ? 'Close navigation menu' : 'Open navigation menu'} aria-expanded={menuOpen} aria-controls="mobile-navigation">
            {menuOpen ? <X size={23} /> : <Menu size={23} />}
          </button>
        </div>
      </div>
      <div className={`mobile-nav${menuOpen ? ' mobile-nav-open' : ''}`} id="mobile-navigation" aria-hidden={!menuOpen}>
        <nav aria-label="Mobile navigation">
          {!user && <>
            {publicLinks.map(([label, href]) => <a href={href} key={label} tabIndex={menuOpen ? 0 : -1}>{label}<ArrowUpRight size={17} /></a>)}
            <Link to="/contact" tabIndex={menuOpen ? 0 : -1}>Contact<ArrowUpRight size={17} /></Link>
          </>}
          {user && <>
            <Link to={dashboardPath} tabIndex={menuOpen ? 0 : -1}>Your workspace<ArrowUpRight size={17} /></Link>
            {user.role === 'DONOR' && <Link to="/donor" tabIndex={menuOpen ? 0 : -1}>Your listings<ArrowUpRight size={17} /></Link>}
            {user.role === 'RECIPIENT' && <Link to="/recipient" tabIndex={menuOpen ? 0 : -1}>Find food<ArrowUpRight size={17} /></Link>}
            {user.role === 'VOLUNTEER' && <Link to="/volunteer-workspace" tabIndex={menuOpen ? 0 : -1}>Route Hub<ArrowUpRight size={17} /></Link>}
            {user.role === 'DONOR' && <Link to="/sponsor-dashboard" tabIndex={menuOpen ? 0 : -1}>Sponsor ESG<ArrowUpRight size={17} /></Link>}
            {user.role === 'ADMIN' && <Link to="/admin" tabIndex={menuOpen ? 0 : -1}>Admin dashboard<ArrowUpRight size={17} /></Link>}
            <Link to="/hunger-map" tabIndex={menuOpen ? 0 : -1}>Hunger map<ArrowUpRight size={17} /></Link>
            {(user.role === 'VOLUNTEER' || user.role === 'ADMIN') && <Link to="/verification" tabIndex={menuOpen ? 0 : -1}>Handover<ArrowUpRight size={17} /></Link>}
            <Link to="/reports" tabIndex={menuOpen ? 0 : -1}>Impact reports<ArrowUpRight size={17} /></Link>
          </>}
          <Link className="mobile-nav-cta" to={user ? dashboardPath : '/register'} tabIndex={menuOpen ? 0 : -1}>{user ? 'Open workspace' : 'Get involved'} <ArrowUpRight size={17} /></Link>
          {user ? <button type="button" onClick={logout} tabIndex={menuOpen ? 0 : -1}>Sign out</button> : <Link to="/login" tabIndex={menuOpen ? 0 : -1}>Sign in <ArrowUpRight size={17} /></Link>}
        </nav>
        <p>Good food deserves a good home.</p>
      </div>
    </header>
  );
}
