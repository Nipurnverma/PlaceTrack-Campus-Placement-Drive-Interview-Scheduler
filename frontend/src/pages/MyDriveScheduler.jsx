import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { CalendarDays, ArrowUpRight } from 'lucide-react';
import toast from 'react-hot-toast';
import api, { errorMessage } from '../api/client';
import { EmptyState, Loading, PageHeader, StatusPill } from '../components/common/Ui';

export default function MyDriveScheduler() {
  const [drives, setDrives] = useState([]); const [loading, setLoading] = useState(true);
  useEffect(() => { api.get('/drives').then(({ data }) => setDrives(data)).catch((e) => toast.error(errorMessage(e))).finally(() => setLoading(false)); }, []);
  if (loading) return <Loading />;
  return <><PageHeader eyebrow="Recruiter workspace" title="Interview scheduler" description="Choose a placement drive to configure panel availability and schedule shortlisted candidates." />
    <div className="drives-grid">{drives.filter((d) => d.status !== 'REJECTED').map((d) => <article className="drive-card" key={d.id}><div className="drive-card-top"><div><span className="company-name">{d.company.name}</span><h3>{d.title}</h3></div><StatusPill value={d.status} /></div><div className="drive-meta"><span>{d.packageLpa} LPA</span><span>{d.applicantCount} applicants</span></div><div className="drive-card-footer"><span className="muted">{d.rounds.length} rounds configured</span><Link className="btn btn-secondary btn-small" to={`/drives/${d.id}/schedule`}><CalendarDays size={13} /> Open scheduler <ArrowUpRight size={13} /></Link></div></article>)}</div>
    {!drives.length && <EmptyState title="No drives found" description="Create a drive before scheduling interviews." />}
  </>;
}
