import { useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import { ArrowRight, ArrowUpRight, Check, HeartHandshake, MapPin, UtensilsCrossed } from 'lucide-react';

const pageCopy = {
  '/about': { eyebrow: 'A BRIDGE BUILT ON KINDNESS', title: <>Good food.<br /><em>Good people.</em></>, intro: 'FoodBridge helps communities turn surplus food into timely support by connecting local donors, verified organizations, and volunteers.', section: 'Change starts close to home.', detail: 'We believe the strongest solutions are built with the people closest to the challenge. Our platform helps neighbors and community organizations coordinate food rescue with care, visibility, and trust.' },
  '/programs': { eyebrow: 'WHAT WE DO', title: <>Make good<br /><em>go further.</em></>, intro: 'We connect surplus food to community need and support the local relationships that make a fairer food system possible.', section: 'Food, shared fairly.', detail: 'FoodBridge helps donors publish available surplus, verified organizations reserve what they can use, and volunteers coordinate safe, timely handovers.' },
  '/events': { eyebrow: 'COME AS YOU ARE', title: <>Meet us<br /><em>out there.</em></>, intro: 'Our community gatherings bring local organizations, food partners, and volunteers together to make a practical difference.', section: 'Find your next good day.', detail: 'Event dates and registration are coordinated by local FoodBridge partners. Create an account to find opportunities in your community.' },
  '/volunteer': { eyebrow: 'YOUR TIME CAN TRAVEL', title: <>Show up.<br /><em>Change something.</em></>, intro: 'A few hours, a useful skill, or simply a willingness to help can move good food where it is needed.', section: 'Join the FoodBridge community.', detail: 'Create a free account to connect with participating food donors and verified recipient organizations in your area.' },
  '/donate': { eyebrow: 'GIVE WITH PURPOSE', title: <>Make room<br /><em>for more good.</em></>, intro: 'FoodBridge is built around community participation. Your support helps local partners move surplus food safely and reliably.', section: 'See what sharing can do.', detail: 'Choose a contribution amount to explore a sample impact estimate. FoodBridge does not process financial donations on this demo site.' },
  '/blog': { eyebrow: 'NOTES FROM THE NEIGHBORHOOD', title: <>Stories worth<br /><em>passing on.</em></>, intro: 'Meet the people, partnerships, and small acts of care that make our local food network stronger.', section: 'Good travels by word of mouth.', detail: 'Our community stories celebrate the people transforming surplus into support every day.' },
  '/contact': { eyebrow: 'WE’RE ALL EARS', title: <>Let’s start<br /><em>a conversation.</em></>, intro: 'Have food to share, a question about joining, or an idea for your community? We would love to hear from you.', section: 'Say hello to FoodBridge.', detail: 'Reach our community team and we will help connect you with the right local partner.' },
  '/privacy-policy': { eyebrow: 'THE IMPORTANT DETAILS', title: <>Your trust<br /><em>matters.</em></>, intro: 'We respect your privacy and aim to be clear about the information this community platform uses.', section: 'Privacy policy.', detail: 'FoodBridge uses the information you provide to support account access, food listings, reservations, and community coordination. We do not sell personal information. Contact hello@foodbridge.org with privacy questions.' },
  '/terms': { eyebrow: 'THE IMPORTANT DETAILS', title: <>Clear rules.<br /><em>Shared care.</em></>, intro: 'These terms describe the expectations for using the FoodBridge community platform.', section: 'Terms of service.', detail: 'Use FoodBridge responsibly, provide accurate information, and only list or reserve food you are authorized to handle. Food safety and handover requirements must be followed. Contact hello@foodbridge.org with questions.' },
};

const blogCards = [
  { slug: 'food-rescue', category: 'FOOD RESCUE', title: 'The journey from a good meal to a good match', image: 'https://images.unsplash.com/photo-1547592180-85f173990554?auto=format&fit=crop&w=800&q=80' },
  { slug: 'neighbors-together', category: 'COMMUNITY', title: 'What changes when neighbors work together?', image: 'https://images.unsplash.com/photo-1511632765486-a01980e01a18?auto=format&fit=crop&w=800&q=80' },
  { slug: 'volunteer-stories', category: 'PEOPLE', title: 'A volunteer’s first day, and the next hundred', image: 'https://images.unsplash.com/photo-1559027615-cd4628902d4a?auto=format&fit=crop&w=800&q=80' },
];

export default function CommunityPages() {
  const { pathname } = useLocation();
  const { programId, eventId, slug } = useParams();
  const [amount, setAmount] = useState(500);
  const [recurring, setRecurring] = useState(false);
  const [sent, setSent] = useState(false);
  const isProgramDetail = Boolean(programId);
  const isEventDetail = Boolean(eventId);
  const isBlogDetail = Boolean(slug);
  const page = pageCopy[pathname] || pageCopy['/programs'];
  const detailTitle = isProgramDetail
    ? ({ food: 'Food, shared fairly', learning: 'Room to grow', care: 'Care that reaches you', community: 'Stronger together' }[programId] || 'Our community programs')
    : isEventDetail
      ? 'Join a community event'
      : isBlogDetail
        ? blogCards.find((story) => story.slug === slug)?.title || 'A story from the community'
        : '';
  const isContact = pathname === '/contact';
  const isVolunteer = pathname === '/volunteer';
  const isDonate = pathname === '/donate';

  return (
    <div className="content-page">
      <section className="content-hero">
        <div className="content-hero-inner"><p className="eyebrow">{detailTitle ? (isBlogDetail ? 'A FOODBRIDGE COMMUNITY STORY' : isEventDetail ? 'GOOD THINGS, TOGETHER' : 'OUR PROGRAMS') : page.eyebrow}</p><h1>{detailTitle || page.title}</h1><p>{detailTitle ? 'FoodBridge brings people together around practical, local action. Learn how this work connects neighbors, strengthens partnerships, and helps good food reach further.' : page.intro}</p><Link to="/register" className="button button-coral">{isDonate ? 'Join the community' : 'Get involved'} <ArrowRight size={17} /></Link></div>
        <div className="content-hero-orb"><UtensilsCrossed size={52} strokeWidth={1} /></div>
      </section>
      <section className="content-body">
        <div className="content-copy"><p className="eyebrow">GOOD WORK, CLOSE TO HOME</p><h2>{page.section}</h2><p>{page.detail}</p>{!isContact && !isVolunteer && !isDonate && <p>Every action starts with a connection. Learn more about our work, meet the community, or take the first step by joining FoodBridge.</p>}<Link className="text-link" to="/#our-story">Back to our story <ArrowUpRight size={16} /></Link></div>

        {isDonate && <div className="page-card impact-calculator"><h3>A little goes a long way</h3><p>Choose an amount to see a sample food-rescue impact estimate.</p><div className="amount-options">{[250, 500, 1000, 2500].map((value) => <button type="button" className={amount === value ? 'amount-option amount-selected' : 'amount-option'} onClick={() => setAmount(value)} key={value}>₹{value.toLocaleString()}</button>)}</div><label className="recurring-choice"><input type="checkbox" checked={recurring} onChange={(event) => setRecurring(event.target.checked)} /> Make this a monthly contribution</label><div className="impact-estimate"><strong>≈ {Math.round(amount / 25)} meals</strong><span>illustrative estimate{recurring ? ' · monthly' : ''}</span></div><p className="form-note">This demo does not accept or process payments.</p></div>}

        {(isContact || isVolunteer) && <div className="page-card page-form-card"><h3>{isContact ? 'Send us a note' : 'Start by joining FoodBridge'}</h3>{sent ? <div className="page-success" role="status"><Check size={20} /><span>This form is a demo and did not send your message. Email <a href="mailto:hello@foodbridge.org">hello@foodbridge.org</a> to reach us.</span></div> : isVolunteer ? <div><p className="page-form-intro">Create your account to discover opportunities and connect with organizations in your area.</p><Link to="/register" className="button button-coral">Create an account <ArrowRight size={16} /></Link><div className="volunteer-highlights"><span><Check size={15} /> Choose how you help</span><span><Check size={15} /> Connect with local partners</span><span><Check size={15} /> Make a difference nearby</span></div></div> : <form onSubmit={(event) => { event.preventDefault(); setSent(true); }}><label>Name<input required name="name" autoComplete="name" /></label><label>Email<input required type="email" name="email" autoComplete="email" /></label><label>What would you like to talk about?<select name="subject" defaultValue="Food donation"><option>Food donation</option><option>Volunteering</option><option>Partnership</option><option>Something else</option></select></label><label>Your message<textarea required name="message" rows="4" /></label><button className="button button-coral" type="submit">Send message <ArrowRight size={16} /></button></form>}</div>}
      </section>

      {pathname === '/programs' && <section className="content-extra"><div className="content-extra-grid">{[['Food rescue', 'Help good surplus food reach organizations serving local communities.', 'food'], ['Children & learning', 'Support community-led spaces that help young people learn and thrive.', 'learning'], ['Community care', 'Connect trusted local partners with resources for healthier neighborhoods.', 'care'], ['Local resilience', 'Bring neighbors, businesses, and organizations together for lasting change.', 'community']].map(([title, copy, id]) => <article className="page-card" key={title}><span className="program-icon"><HeartHandshake size={20} /></span><h3>{title}</h3><p>{copy}</p><Link className="card-link" to={`/programs/${id}`}>Explore this work <ArrowRight size={15} /></Link></article>)}</div></section>}
      {pathname === '/events' && <section className="content-extra"><div className="content-extra-grid">{[['The Neighborhood Table', 'Vijayawada · January 9, 2027', 'neighborhood-table'], ['A Morning That Matters', 'Visakhapatnam · January 16, 2027', 'morning-that-matters'], ['Good Food, Good Neighbors', 'Guntur · January 23, 2027', 'good-food-neighbors']].map(([title, copy, id]) => <article className="page-card" key={title}><p className="eyebrow">UPCOMING COMMUNITY EVENT</p><h3>{title}</h3><p><MapPin size={14} /> {copy}</p><Link className="card-link" to={`/events/${id}`}>Event details <ArrowRight size={15} /></Link></article>)}</div></section>}
      {pathname === '/blog' && <section className="content-extra"><div className="content-extra-grid">{blogCards.map((card) => <article className="page-card blog-card" key={card.title}><img src={card.image} loading="lazy" alt="" /><p className="eyebrow">{card.category}</p><h3>{card.title}</h3><Link className="card-link" to={`/blog/${card.slug}`}>Read this story <ArrowRight size={15} /></Link></article>)}</div></section>}
      {pathname === '/contact' && <section className="contact-details"><div><MapPin size={18} /><span><strong>Find us</strong>Andhra Pradesh, India</span></div><div><HeartHandshake size={18} /><span><strong>Email our team</strong><a href="mailto:hello@foodbridge.org">hello@foodbridge.org</a></span></div><details><summary>How can I list surplus food?</summary><p>Create a donor account, then publish a listing with its quantity, collection window, and food-safety details.</p></details><details><summary>Who can reserve a listing?</summary><p>Verified recipient organizations can discover available listings and reserve quantities they can collect.</p></details></section>}
      <section className="page-cta"><p className="eyebrow eyebrow-light">GOOD FOOD DESERVES A GOOD HOME</p><h2>There’s room for you<br />in this story.</h2><Link to="/register" className="button button-coral">Join FoodBridge <ArrowRight size={16} /></Link></section>
    </div>
  );
}
