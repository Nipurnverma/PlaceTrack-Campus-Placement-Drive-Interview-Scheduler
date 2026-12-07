import { useEffect, useState } from 'react';
import { BriefcaseBusiness, XCircle } from 'lucide-react';
import toast from 'react-hot-toast';
import api, { errorMessage } from '../api/client';
import { useActiveUser } from '../context/ActiveUserContext';
import { EmptyState, Loading, PageHeader, StatusPill } from '../components/common/Ui';

export default function MyApplications() {
  const { activeUser } = useActiveUser(); const [apps, setApps] = useState([]); const [loading, setLoading] = useState(true);
  const load = () => { setLoading(true); api.get('/applications', { params: { studentId: activeUser.id } }).then(({ data }) => setApps(data)).catch((e) => toast.error(errorMessage(e))).finally(() => setLoading(false)); };
  useEffect(() => { if (activeUser?.userType === 'STUDENT') load(); }, [activeUser]);
  async function withdraw(app) { if (!window.confirm(`Withdraw your application to ${app.companyName}?`)) return; try { await api.put(`/applications/${app.id}/withdraw`); toast.success('Application withdrawn.'); load(); } catch (e) { toast.error(errorMessage(e)); } }
  if (loading) return <Loading />;
  return <><PageHeader eyebrow="Student workspace" title="My applications" description="Review each application, its current round and selection status." />
    <section className="panel"><div className="panel-header"><div><h2>Application history</h2><p>{apps.length} applications</p></div></div>
      {apps.length ? <div className="data-table-wrap"><table className="data-table"><thead><tr><th>Company</th><th>Role</th><th>Package</th><th>Current round</th><th>Applied on</th><th>Status</th><th>Action</th></tr></thead><tbody>{apps.map((a) => <tr key={a.id}><td><strong>{a.companyName}</strong></td><td>{a.driveTitle}</td><td>{a.packageLpa} LPA</td><td>{a.currentRoundName || '—'}</td><td>{new Date(a.appliedAt).toLocaleDateString()}</td><td><StatusPill value={a.stage} /></td><td>{['APPLIED', 'SHORTLISTED'].includes(a.stage) ? <button className="link-button danger-link" onClick={() => withdraw(a)}><XCircle size={13} /> Withdraw</button> : '—'}</td></tr>)}</tbody></table></div> : <EmptyState title="You have not applied to a drive" description="Find an eligible placement drive and submit your first application." />}
    </section>
  </>;
}
