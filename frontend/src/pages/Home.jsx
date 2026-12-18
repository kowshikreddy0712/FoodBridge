import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowDown, ArrowRight, ArrowUpRight, BookOpen, Check, ChevronLeft,
  ChevronRight, Clock3, HandHeart, Heart, HeartPulse, Leaf, MapPin,
  PackageCheck, Quote, Recycle, ShieldCheck, Sprout, UtensilsCrossed, Users,
} from 'lucide-react';

const photos = {
  hero: 'https://images.unsplash.com/photo-1593113598332-cd288d649433?auto=format&fit=crop&w=2200&q=85',
  mission: 'https://images.unsplash.com/photo-1532629345422-7515f3d16bb6?auto=format&fit=crop&w=1200&q=85',
  food: 'https://images.unsplash.com/photo-1547592180-85f173990554?auto=format&fit=crop&w=900&q=80',
  education: 'https://images.unsplash.com/photo-1509062522246-3755977927d7?auto=format&fit=crop&w=900&q=80',
  community: 'https://images.unsplash.com/photo-1511632765486-a01980e01a18?auto=format&fit=crop&w=900&q=80',
  volunteers: 'https://images.unsplash.com/photo-1559027615-cd4628902d4a?auto=format&fit=crop&w=900&q=80',
  gathering: 'https://images.unsplash.com/photo-1469571486292-0ba58a3f068b?auto=format&fit=crop&w=900&q=80',
  hands: 'https://images.unsplash.com/photo-1594708767771-a7502209ff51?auto=format&fit=crop&w=900&q=80',
  meal: 'https://images.unsplash.com/photo-1488521787991-ed7bbaae773c?auto=format&fit=crop&w=900&q=80',
};

const programs = [
  { icon: UtensilsCrossed, title: 'Food, shared fairly', copy: 'We rescue good surplus food and get it to local organizations serving neighbors who need it.', tag: 'FOOD RESCUE', color: 'coral' },
  { icon: BookOpen, title: 'Room to grow', copy: 'We support community-led initiatives that help children learn, feel safe, and imagine what’s possible.', tag: 'CHILDREN & LEARNING', color: 'gold' },
  { icon: HeartPulse, title: 'Care that reaches you', copy: 'We connect trusted local partners with practical resources for healthier, more resilient communities.', tag: 'COMMUNITY CARE', color: 'blue' },
  { icon: Sprout, title: 'Stronger together', copy: 'We bring people, businesses, and neighborhood organizations together around lasting local change.', tag: 'LOCAL ACTION', color: 'green' },
];

const gallery = [
  { image: photos.food, category: 'Food', caption: 'Fresh food, shared with care' },
  { image: photos.education, category: 'Education', caption: 'Making room for every learner' },
  { image: photos.volunteers, category: 'Community', caption: 'Neighbors showing up for neighbors' },
  { image: photos.meal, category: 'Food', caption: 'A meal is a moment of connection' },
  { image: photos.gathering, category: 'Events', caption: 'Many hands, one community' },
  { image: photos.hands, category: 'Community', caption: 'Small acts can travel far' },
  { image: photos.community, category: 'Events', caption: 'Building a better table together' },
  { image: photos.mission, category: 'Food', caption: 'Every contribution becomes action' },
];

const testimonials = [
  { quote: 'It’s not just the food. It’s the feeling that somebody sees you, and that your community has your back.', name: 'Ananya R.', role: 'Community partner · Hyderabad' },
  { quote: 'I came to volunteer for a Saturday. I stayed because I found people who believe change starts right here.', name: 'Rohan M.', role: 'FoodBridge volunteer · Vijayawada' },
  { quote: 'Knowing where a donation goes makes all the difference. FoodBridge helped us turn surplus into something meaningful.', name: 'Meera K.', role: 'Restaurant partner · Visakhapatnam' },
];

const events = [
  { date: '09', month: 'JAN', title: 'The Neighborhood Table', place: 'Vijayawada · One Town', time: 'Saturday, 9:00 AM', image: photos.gathering, copy: 'Join local volunteers to sort, pack, and share fresh surplus with community partners.' },
  { date: '16', month: 'JAN', title: 'A Morning That Matters', place: 'Visakhapatnam · MVP Colony', time: 'Saturday, 8:30 AM', image: photos.volunteers, copy: 'Meet the people behind the movement and help make a food rescue run happen.' },
  { date: '23', month: 'JAN', title: 'Good Food, Good Neighbors', place: 'Guntur · Arundelpet', time: 'Saturday, 10:00 AM', image: photos.food, copy: 'A hands-on community day for anyone who wants to help build a fairer food system.' },
];

const partners = ['Local kitchens', 'Community groups', 'Food donors', 'Volunteer teams', 'Neighborhood partners', 'Community kitchens', 'Local nonprofits', 'Food networks'];

function Counter({ value, label, suffix = '+' }) {
  const [count, setCount] = useState(0);
  const ref = useRef(null);
  useEffect(() => {
    const node = ref.current;
    if (!node) return undefined;
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      setCount(value);
      return undefined;
    }
    if (!('IntersectionObserver' in window)) {
      setCount(value);
      return undefined;
    }
    const observer = new IntersectionObserver(([entry]) => {
      if (!entry.isIntersecting) return;
      const start = performance.now();
      const duration = 1500;
      const animate = (now) => {
        const progress = Math.min((now - start) / duration, 1);
        setCount(Math.floor(value * (1 - (1 - progress) ** 4)));
        if (progress < 1) requestAnimationFrame(animate);
      };
      requestAnimationFrame(animate);
      observer.unobserve(node);
    }, { threshold: 0.35 });
    observer.observe(node);
    return () => observer.disconnect();
  }, [value]);
  return <div ref={ref} className="impact-stat"><strong>{count.toLocaleString()}{suffix}</strong><span>{label}</span></div>;
}

function Reveal({ children, className = '' }) {
  const ref = useRef(null);
  useEffect(() => {
    const node = ref.current;
    if (!node) return undefined;
    if (!('IntersectionObserver' in window)) {
      node.classList.add('is-visible');
      return undefined;
    }
    const observer = new IntersectionObserver(([entry]) => {
      if (entry.isIntersecting) {
        node.classList.add('is-visible');
        observer.unobserve(node);
      }
    }, { threshold: 0.12 });
    observer.observe(node);
    return () => observer.disconnect();
  }, []);
  return <div ref={ref} className={`reveal ${className}`}>{children}</div>;
}

export default function Home() {
  const [activeFilter, setActiveFilter] = useState('All');
  const [lightbox, setLightbox] = useState(null);
  const [story, setStory] = useState(0);
  const [email, setEmail] = useState('');
  const [subscribed, setSubscribed] = useState(false);
  const [emailError, setEmailError] = useState('');
  const visiblePhotos = activeFilter === 'All' ? gallery : gallery.filter((item) => item.category === activeFilter);

  const showPhoto = (direction) => {
    const index = visiblePhotos.findIndex((item) => item.image === lightbox.image);
    setLightbox(visiblePhotos[(index + direction + visiblePhotos.length) % visiblePhotos.length]);
  };

  const subscribe = (event) => {
    event.preventDefault();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      setEmailError('Please enter a valid email address.');
      return;
    }
    setEmailError('');
    setSubscribed(true);
  };

  useEffect(() => {
    if (!lightbox) return undefined;
    const handleKey = (event) => {
      if (event.key === 'Escape') setLightbox(null);
      if (event.key === 'ArrowRight') showPhoto(1);
      if (event.key === 'ArrowLeft') showPhoto(-1);
    };
    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, [lightbox, visiblePhotos]);

  useEffect(() => {
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return undefined;
    const timer = window.setInterval(() => setStory((current) => (current + 1) % testimonials.length), 7000);
    return () => window.clearInterval(timer);
  }, []);

  return (
    <div className="marketing-page">
      <div>
        <section className="hero-section" aria-labelledby="hero-title">
          <div className="hero-image" style={{ backgroundImage: `url("${photos.hero}")` }} />
          <div className="hero-shade" />
          <div className="hero-content">
            <p className="eyebrow eyebrow-light"><span className="eyebrow-dot" /> GOOD FOOD. GOOD PEOPLE. GOOD TOGETHER.</p>
            <h1 id="hero-title">A little more<br /><em>good</em> in the world.</h1>
            <p className="hero-copy">We bring surplus food and caring people together to build stronger, more nourished communities.</p>
            <div className="hero-actions">
              <Link to="/register" className="button button-coral">Be part of it <ArrowRight size={17} /></Link>
              <a href="#our-story" className="hero-story-link"><span className="play-mark">▶</span> Get to know us</a>
            </div>
            <div className="hero-footnote"><span className="hero-rule" /> A community-powered movement for a world without hunger.</div>
          </div>
          <a href="#impact" className="scroll-cue" aria-label="Scroll to our impact"><ArrowDown size={18} /></a>
          <div className="hero-side-note">ANDHRA PRADESH · INDIA</div>
        </section>

        <section className="impact-strip" id="impact" aria-label="Our impact">
          <div className="impact-intro"><span className="eyebrow eyebrow-light">OUR IMPACT, TOGETHER</span><p>Every number has<br />a human story.</p></div>
          <Counter value={142500} label="Meals shared" />
          <Counter value={1240} label="People pitching in" />
          <Counter value={26} label="Districts connected" />
          <Counter value={85} label="Local food partners" />
        </section>

        <section className="story-section section-pad" id="our-story">
          <Reveal className="story-photo-wrap">
            <img src={photos.mission} alt="Volunteers bringing food and care to a local community" loading="lazy" />
            <div className="photo-caption"><Heart size={16} fill="currentColor" /> People-powered, always.</div>
            <div className="photo-stamp">GOOD<br />GROWS<br />HERE</div>
          </Reveal>
          <Reveal className="story-copy">
            <p className="eyebrow">A BRIDGE BUILT ON KINDNESS</p>
            <h2>Food is more than a meal.<br /><em>It’s a way to show up.</em></h2>
            <p>FoodBridge is a community-powered platform connecting surplus food with the people and organizations who can put it to good use. We make it easier for donors, local nonprofits, and volunteers to turn a simple act of sharing into something that reaches further.</p>
            <p>Our work starts with a neighborhood and grows through trust, thoughtful coordination, and the belief that good food should never go to waste while people go hungry.</p>
            <ul className="values-list">
              <li><Check size={17} /> Local people lead local change</li>
              <li><Check size={17} /> Every hand and contribution matters</li>
              <li><Check size={17} /> Accountability built into every connection</li>
            </ul>
            <a href="/#impact" className="text-link">See the difference we make <ArrowUpRight size={17} /></a>
          </Reveal>
        </section>

        <section className="programs-section section-pad" id="programs">
          <Reveal className="section-heading">
            <p className="eyebrow">HOW WE MAKE A DIFFERENCE</p>
            <h2>One shared purpose.<br /><em>Many ways to help.</em></h2>
            <p>We connect the dots between what a community has and what its neighbors need.</p>
          </Reveal>
          <div className="program-grid">
            {programs.map(({ icon: Icon, title, copy, tag, color }, index) => (
              <Reveal className={`program-card program-${color}`} key={title}>
                <div className="program-card-top"><span className="program-icon"><Icon size={22} strokeWidth={1.7} /></span><span className="program-index">0{index + 1}</span></div>
                <span className="program-tag">{tag}</span>
                <h3>{title}</h3>
                <p>{copy}</p>
                <Link to="/programs" className="card-link">Discover the work <ArrowRight size={16} /></Link>
              </Reveal>
            ))}
          </div>
        </section>

        <section className="model-section" id="model">
          <div className="model-pattern" />
          <Reveal className="model-inner">
            <div className="model-heading"><p className="eyebrow eyebrow-light">A SIMPLE IDEA, MADE TO TRAVEL</p><h2>Good things happen<br /><em>when we work together.</em></h2><p>Small actions, thoughtfully connected, can make a world of difference.</p></div>
            <div className="steps-grid">
              {[
                { icon: Users, name: 'Show up', text: 'People and partners join in, bringing what they can.' },
                { icon: Recycle, name: 'Share surplus', text: 'Good food gets listed and matched with local needs.' },
                { icon: PackageCheck, name: 'Make a match', text: 'Verified community organizations reserve what helps.' },
                { icon: HandHeart, name: 'Pass it on', text: 'A safe handover gets food where it can do good.' },
              ].map(({ icon: Icon, name, text }, index) => (
                <div className="model-step" key={name}><span className="step-count">0{index + 1}</span><div className="step-icon"><Icon size={23} /></div><h3>{name}</h3><p>{text}</p></div>
              ))}
            </div>
          </Reveal>
        </section>

        <section className="gallery-section section-pad" id="moments">
          <Reveal className="gallery-heading">
            <div><p className="eyebrow">LITTLE MOMENTS, BIG MEANING</p><h2>Good in action.</h2></div>
            <p>Real people. Real neighborhoods.<br />A lot of heart in every frame.</p>
          </Reveal>
          <div className="gallery-filters" role="group" aria-label="Filter photos">
            {['All', 'Food', 'Education', 'Events', 'Community'].map((filter) => (
              <button type="button" className={activeFilter === filter ? 'filter-chip active' : 'filter-chip'} key={filter} onClick={() => setActiveFilter(filter)} aria-pressed={activeFilter === filter}>{filter}</button>
            ))}
          </div>
          <div className="gallery-grid">
            {visiblePhotos.map((item, index) => (
              <button type="button" className={`gallery-tile gallery-tile-${index % 4}`} key={`${item.caption}-${activeFilter}`} onClick={() => setLightbox(item)} aria-label={`View photo: ${item.caption}`}>
                <img src={item.image} alt={item.caption} loading="lazy" />
                <span className="gallery-overlay"><span>{item.category}</span><strong>{item.caption}</strong></span>
              </button>
            ))}
          </div>
        </section>

        <section className="voices-section">
          <div className="voices-image" style={{ backgroundImage: `url("${photos.volunteers}")` }} />
          <div className="voices-panel">
            <Reveal>
              <p className="eyebrow">THE PEOPLE ARE THE STORY</p>
              <h2>What happens<br />when we <em>care?</em></h2>
              <div className="quote-mark"><Quote size={29} /></div>
              <blockquote>“{testimonials[story].quote}”</blockquote>
              <div className="quote-author"><span className="author-avatar">{testimonials[story].name.slice(0, 1)}</span><span><strong>{testimonials[story].name}</strong><small>{testimonials[story].role}</small></span></div>
              <div className="carousel-controls">
                <span className="carousel-count">0{story + 1} <i>/</i> 0{testimonials.length}</span>
                <button type="button" onClick={() => setStory((story + testimonials.length - 1) % testimonials.length)} aria-label="Previous story"><ChevronLeft size={18} /></button>
                <button type="button" onClick={() => setStory((story + 1) % testimonials.length)} aria-label="Next story"><ChevronRight size={18} /></button>
              </div>
            </Reveal>
          </div>
        </section>

        <section className="events-section section-pad" id="events">
          <Reveal className="events-heading"><div><p className="eyebrow">COME AS YOU ARE</p><h2>There’s a place<br />for you <em>here.</em></h2><p className="events-disclaimer">Sample community event listings. Dates and availability are illustrative.</p></div><Link to="/register" className="text-link">Find your way in <ArrowUpRight size={17} /></Link></Reveal>
          <div className="events-grid">
            {events.map((event) => (
              <Reveal className="event-card" key={event.title}>
                <div className="event-image"><img src={event.image} alt="" loading="lazy" /><div className="event-date"><strong>{event.date}</strong><span>{event.month}</span></div></div>
                <div className="event-body"><div className="event-meta"><span><MapPin size={14} />{event.place}</span><span><Clock3 size={14} />{event.time}</span></div><span className="event-sample-label">SAMPLE EVENT</span><h3>{event.title}</h3><p>{event.copy}</p><Link to="/register" className="event-link">Join FoodBridge <ArrowRight size={15} /></Link></div>
              </Reveal>
            ))}
          </div>
          <div className="events-all"><Link to="/events" className="button button-outline-dark">View all events <ArrowRight size={16} /></Link></div>
        </section>

        <section className="partners-section" aria-label="Our community partners">
          <p className="eyebrow">BETTER, BECAUSE WE DO IT TOGETHER</p>
          <div className="partner-marquee"><div className="partner-track">{[...partners, ...partners].map((partner, index) => <span className="partner-name" key={`${partner}-${index}`}><Leaf size={17} />{partner}</span>)}</div></div>
        </section>

        <section className="join-section">
          <div className="join-image" style={{ backgroundImage: `url("${photos.community}")` }} />
          <div className="join-shade" />
          <Reveal className="join-content">
            <p className="eyebrow eyebrow-light">YOUR KIND OF GOOD</p>
            <h2>There’s more than<br />one way to <em>show up.</em></h2>
            <p>Bring your time, your skills, your kitchen, or simply your curiosity. We’ll find a meaningful way to put it to work.</p>
            <div className="join-actions"><Link to="/volunteer" className="button button-coral">Volunteer now <ArrowRight size={17} /></Link><Link to="/donate" className="button button-light">Donate <Heart size={16} /></Link><Link to="/contact" className="button button-outline">Partner with us <ArrowUpRight size={16} /></Link></div>
          </Reveal>
        </section>

        <section className="newsletter-section">
          <div className="newsletter-copy"><p className="eyebrow eyebrow-light">A NOTE FROM THE NEIGHBORHOOD</p><h2>Good news.<br /><em>Good things.</em></h2><p>Stories, updates, and little ways to help — delivered occasionally, with care.</p></div>
          <div className="newsletter-form-wrap">
            {subscribed ? <div className="newsletter-success" role="status"><span><Check size={21} /></span><div><strong>Thanks for joining in!</strong><p>This demo doesn’t store email addresses yet.</p></div></div> : <form onSubmit={subscribe} noValidate><label htmlFor="newsletter-email">Your email address</label><div className="newsletter-input-row"><input id="newsletter-email" type="email" autoComplete="email" placeholder="you@example.com" value={email} onChange={(event) => setEmail(event.target.value)} aria-invalid={Boolean(emailError)} aria-describedby={emailError ? 'newsletter-error' : undefined} /><button type="submit" aria-label="Subscribe to newsletter"><ArrowRight size={19} /></button></div>{emailError ? <p className="form-error" id="newsletter-error">{emailError}</p> : <p className="newsletter-privacy">No noise, just the good stuff. Unsubscribe anytime.</p>}</form>}
          </div>
        </section>

        <footer className="site-footer">
          <div className="footer-main">
            <div className="footer-brand"><Link to="/" className="brand-lockup"><span className="brand-mark"><UtensilsCrossed size={18} /></span><span>foodbridge<span className="brand-period">.</span></span></Link><p>Good food deserves a good home.<br />Let’s make sure it finds one.</p><div className="social-links"><a href="https://instagram.com" aria-label="Instagram"><span>ig</span></a><a href="https://facebook.com" aria-label="Facebook"><span>f</span></a><a href="https://linkedin.com" aria-label="LinkedIn"><span>in</span></a></div></div>
            <div className="footer-links"><h3>Explore</h3><Link to="/about">Our story</Link><Link to="/programs">What we do</Link><a href="/#moments">Good in action</a><Link to="/events">Upcoming events</Link><Link to="/blog">Community stories</Link></div>
            <div className="footer-links"><h3>Get involved</h3><Link to="/volunteer">Volunteer</Link><Link to="/register">Share surplus food</Link><Link to="/donate">Support food rescue</Link><Link to="/contact">Become a partner</Link></div>
            <div className="footer-contact"><h3>Say hello</h3><p>Andhra Pradesh, India</p><a href="mailto:hello@foodbridge.org">hello@foodbridge.org</a><p className="footer-note">Made with care, for the places we call home.</p></div>
          </div>
          <div className="footer-bottom"><span>© {new Date().getFullYear()} FoodBridge. A little good goes a long way.</span><div><Link to="/privacy-policy">Privacy</Link><Link to="/terms">Terms</Link></div><span className="footer-made">Made for humanity <Heart size={13} fill="currentColor" /></span></div>
        </footer>
      </div>

      {lightbox && <div className="lightbox" role="dialog" aria-modal="true" aria-label={lightbox.caption} onClick={() => setLightbox(null)}><button type="button" className="lightbox-close" onClick={() => setLightbox(null)} aria-label="Close photo">×</button><button type="button" className="lightbox-arrow lightbox-prev" onClick={(event) => { event.stopPropagation(); showPhoto(-1); }} aria-label="Previous photo"><ChevronLeft /></button><figure onClick={(event) => event.stopPropagation()}><img src={lightbox.image} alt={lightbox.caption} /><figcaption>{lightbox.caption}</figcaption></figure><button type="button" className="lightbox-arrow lightbox-next" onClick={(event) => { event.stopPropagation(); showPhoto(1); }} aria-label="Next photo"><ChevronRight /></button></div>}
    </div>
  );
}
