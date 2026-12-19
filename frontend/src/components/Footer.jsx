import React from 'react';
import { Link } from 'react-router-dom';
import Icon from './Icon';

export default function Footer() {
  return (
    <footer className="site-footer no-print">
      <div className="fb-container">
        <div className="footer-masthead">
          <div>
            <div className="footer-kicker">Surplus rescue network</div>
            <Link className="footer-brand" to="/">
              <span className="brand-mark" aria-hidden="true">
                <Icon name="leaf" size={19} strokeWidth={2} />
              </span>
              FoodBridge
            </Link>
          </div>
          <p className="footer-copy">
            Connecting verified food donors, community kitchens, and volunteer drivers with expiry-aware logistics and two-party handover verification.
          </p>
        </div>

        <div className="footer-grid">
          <div className="footer-col">
            <div className="footer-heading">Platform</div>
            <div className="footer-links">
              <Link to="/auth?mode=register&role=DONOR">Donate surplus food</Link>
              <Link to="/auth?mode=register&role=RECIPIENT">Find surplus for NGOs</Link>
              <Link to="/auth?mode=register&role=VOLUNTEER">Join as a volunteer driver</Link>
              <Link to="/#how-it-works">How it works</Link>
            </div>
          </div>
          <div className="footer-col">
            <div className="footer-heading">Explore the network</div>
            <div className="footer-links">
              <Link to="/#available-surplus">Available food right now</Link>
              <Link to="/#impact-sdg">Verified impact</Link>
              <Link to="/#testimonials">Partner voices</Link>
            </div>
            <div className="footer-pills">
              <span className="fb-pill">SDG 2 · Zero Hunger</span>
              <span className="fb-pill">SDG 12 · Responsible Consumption</span>
            </div>
          </div>
          <div className="footer-col footer-col-note">
            <div className="footer-heading">SDG alignment &amp; safety</div>
            <p className="footer-note">
              Aligned with UN SDG 2 (Zero Hunger) and SDG 12 (Responsible Consumption). Only two-party verified handovers count toward redistributed impact.
            </p>
          </div>
        </div>

        <div className="footer-bottom">
          <span>© {new Date().getFullYear()} FoodBridge Platform</span>
          <span>Donors provide food disclosures; recipients inspect at collection.</span>
        </div>
      </div>
    </footer>
  );
}
