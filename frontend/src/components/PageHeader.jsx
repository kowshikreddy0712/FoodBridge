import React from 'react';
import Icon from './Icon';

export default function PageHeader({ eyebrow, title, lead, icon, actions, children }) {
  return (
    <header className="page-head">
      <div className="page-head-copy">
        {eyebrow && <div className="fb-eyebrow">{eyebrow}</div>}
        <h1 className="page-title">
          {icon && (
            <span className="page-title-icon" aria-hidden="true">
              <Icon name={icon} size={24} />
            </span>
          )}
          {title}
        </h1>
        {lead && <p className="page-lead">{lead}</p>}
        {children}
      </div>
      {actions && <div className="page-actions">{actions}</div>}
    </header>
  );
}
