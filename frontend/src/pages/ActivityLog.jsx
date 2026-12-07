import { useEffect, useState } from 'react';
import { Activity, Clock3 } from 'lucide-react';
import toast from 'react-hot-toast';
import api, { errorMessage } from '../api/client';
import { EmptyState, Loading, PageHeader } from '../components/common/Ui';

export default function ActivityLog() {
  const [items, setItems] = useState([]); const [loading, setLoading] = useState(true);
  useEffect(() => { api.get('/activity').then(({ data }) => setItems(data)).catch((e) => toast.error(errorMessage(e))).finally(() => setLoading(false)); }, []);
  if (loading) return <Loading />;
  return <><PageHeader eyebrow="Audit trail" title="Activity log" description="Recent status changes, eligibility overrides, score uploads, interview reschedules and result publications." />
    <section className="panel"><div className="panel-header"><h2>Latest activity</h2><span className="chip">Last 100 records</span></div>{items.length ? <div className="activity-list">{items.map((item) => <div className="activity-item" key={item.id}><div className="activity-icon"><Activity size={15} /></div><div className="activity-copy"><strong>{item.action.replaceAll('_', ' ')}</strong><p>{item.note}</p><small>{item.actor} · {item.entityType} #{item.entityId}</small></div><time><Clock3 size={12} /> {new Date(item.createdAt).toLocaleString()}</time></div>)}</div> : <EmptyState title="No activity recorded yet" description="Project actions will appear here as users work with drives and applications." />}</section>
  </>;
}
