import React, { useEffect, useState } from 'react';
import api, { extractErrorMessage } from '../api/client';
import Icon from '../components/Icon';
import PageHeader from '../components/PageHeader';
import { useToast } from '../context/ToastContext';

export default function NotificationsPage() {
  const { showToast } = useToast();
  const [items, setItems] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [loading, setLoading] = useState(true);

  const loadNotifications = async () => {
    try {
      const res = await api.get('/notifications?size=50');
      setItems(res.data.items || []);
      setUnreadCount(res.data.unreadCount || 0);
    } catch (err) {
      showToast(extractErrorMessage(err), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadNotifications();
  }, []);

  const markRead = async (id) => {
    await api.patch(`/notifications/${id}/read`);
    loadNotifications();
  };

  const markAllRead = async () => {
    await api.patch('/notifications/read-all');
    showToast('All alerts marked as read.');
    loadNotifications();
  };

  return (
    <div className="fb-page">
      <div className="fb-container" style={{ maxWidth: '840px' }}>
        <PageHeader
          eyebrow="Activity Feed"
          icon="bell"
          title="Alerts & Notifications"
          lead={unreadCount > 0 ? `You have ${unreadCount} unread ${unreadCount === 1 ? 'alert' : 'alerts'} waiting for review.` : 'You are all caught up.'}
          actions={
            unreadCount > 0 && (
              <button className="fb-btn fb-btn-outline fb-btn-sm" onClick={markAllRead}>
                <Icon name="check" size={15} />
                Mark All Read
              </button>
            )
          }
        />

        {loading ? (
          <div className="stack">
            {[1, 2, 3].map((n) => <div key={n} className="fb-skeleton" style={{ height: 96 }} />)}
          </div>
        ) : items.length > 0 ? (
          <div className="stack">
            {items.map((n) => (
              <article key={n.id} className={`fb-card notif-card${!n.readAt ? ' unread' : ''}`}>
                <div className="notif-body">
                  <span className={`notif-icon${!n.readAt ? ' unread' : ''}`} aria-hidden="true">
                    <Icon name={!n.readAt ? 'bell' : 'check'} size={17} />
                  </span>
                  <div className="notif-copy">
                    <div className="notif-title">{n.title}</div>
                    <div className="notif-message">{n.message}</div>
                    <div className="notif-meta">
                      <Icon name="clock" size={13} />
                      {new Date(n.createdAt).toLocaleString()}
                      <span className="dot-sep">·</span>
                      <span className="fb-pill fb-pill-neutral">{String(n.type || 'ALERT').replaceAll('_', ' ')}</span>
                    </div>
                  </div>
                  {!n.readAt && (
                    <button className="fb-btn fb-btn-outline fb-btn-sm" onClick={() => markRead(n.id)}>
                      Mark Read
                    </button>
                  )}
                </div>
              </article>
            ))}
          </div>
        ) : (
          <div className="empty-state">
            <span className="empty-icon"><Icon name="inbox" size={24} /></span>
            <div className="empty-title">No alerts yet</div>
            <p className="empty-text">Reservation updates, pickup reminders, and verification activity will land here.</p>
          </div>
        )}
      </div>
    </div>
  );
}
