import { LoaderCircle, SearchX } from 'lucide-react';

export function PageHeader({ eyebrow, title, description, actions }) {
  return <div className="page-header"><div><div className="eyebrow">{eyebrow}</div><h1>{title}</h1>{description && <p>{description}</p>}</div>{actions && <div className="page-actions">{actions}</div>}</div>;
}

export function StatCard({ label, value, hint, icon: Icon, accent = 'orange' }) {
  return <div className={`stat-card accent-${accent}`}><div className="stat-card-top"><span>{label}</span>{Icon && <span className="stat-icon"><Icon size={18} /></span>}</div><strong>{value ?? '—'}</strong>{hint && <small>{hint}</small>}</div>;
}

export function StatusPill({ value }) {
  const normalized = String(value || 'UNKNOWN').toLowerCase().replaceAll('_', '-');
  return <span className={`status-pill status-${normalized}`}>{String(value || 'UNKNOWN').replaceAll('_', ' ')}</span>;
}

export function Loading({ label = 'Loading...' }) {
  return <div className="loading-state"><LoaderCircle className="spin" size={24} /><span>{label}</span></div>;
}

export function EmptyState({ title = 'Nothing here yet', description = 'New information will appear here when it is available.' }) {
  return <div className="empty-state"><SearchX size={28} /><strong>{title}</strong><p>{description}</p></div>;
}

export function ErrorNotice({ children }) {
  return <div className="error-notice" role="alert">{children}</div>;
}
