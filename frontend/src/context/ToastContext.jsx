import React, { createContext, useCallback, useContext, useState } from 'react';
import Icon from '../components/Icon';

const ToastContext = createContext(null);

const TOAST_META = {
  error: { title: 'Action needed', icon: 'alert' },
  warning: { title: 'Notice', icon: 'info' },
  success: { title: 'Success', icon: 'check' }
};

export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([]);

  const dismissToast = useCallback((id) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const showToast = useCallback((message, type = 'success') => {
    const id = `${Date.now()}-${Math.random()}`;
    setToasts((prev) => [...prev, { id, message, type }]);
    setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, 4200);
  }, []);

  return (
    <ToastContext.Provider value={{ showToast }}>
      {children}
      <div className="fb-toast-stack" aria-live="polite" aria-atomic="false">
        {toasts.map((t) => {
          const meta = TOAST_META[t.type] || TOAST_META.success;
          return (
            <div key={t.id} className={`fb-toast ${t.type}`} role="status">
              <span className="toast-icon" aria-hidden="true">
                <Icon name={meta.icon} size={16} strokeWidth={2.2} />
              </span>
              <div className="toast-copy">
                <div className="toast-title">{meta.title}</div>
                <div className="toast-msg">{t.message}</div>
              </div>
              <button
                type="button"
                className="toast-close"
                onClick={() => dismissToast(t.id)}
                aria-label="Dismiss notification"
              >
                <Icon name="x" size={14} />
              </button>
            </div>
          );
        })}
      </div>
    </ToastContext.Provider>
  );
}

export function useToast() {
  return useContext(ToastContext);
}
