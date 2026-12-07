import { useEffect, useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { BriefcaseBusiness, CalendarDays, ChartNoAxesCombined, Clock3, GraduationCap, IndianRupee, Users, TicketCheck } from 'lucide-react';
import { format } from 'date-fns';
import toast from 'react-hot-toast';
import api, { errorMessage } from '../api/client';
import { useActiveUser } from '../context/ActiveUserContext';
import { EmptyState, Loading, PageHeader, StatCard, StatusPill } from '../components/common/Ui';

export default function Dashboard() {
  const { activeUser } = useActiveUser();
  const [dashboard, setDashboard] = useState(null);
  const [report, setReport] = useState(null);
  const [drives, setDrives] = useState([]);
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();

  useEffect(() => {
    if (!activeUser) return;
    let alive = true;
    setLoading(true);
    if (activeUser.userType === 'STUDENT') {
      api.get('/dashboard', { params: { studentId: activeUser.id } })
        .then(({ data }) => alive && setDashboard(data))
        .catch((e) => toast.error(errorMessage(e)))
        .finally(() => alive && setLoading(false));
    } else {
      Promise.all([api.get('/reports/summary'), api.get('/drives')])
        .then(([r, d]) => { if (alive) { setReport(r.data); setDrives(d.data); } })
        .catch((e) => toast.error(errorMessage(e)))
        .finally(() => alive && setLoading(false));
    }
    return () => { alive = false; };
  }, [activeUser]);

  if (loading) return <Loading label="Loading your placement dashboard" />;
  if (activeUser.userType === 'STUDENT') {
    const profile = dashboard?.profile;
    const profileScore = profile ? [profile.rollNo, profile.branch, profile.cgpa, profile.graduationYear, profile.activeBacklogs, profile.skills?.length ? 'skills' : null].filter(Boolean).length / 6 * 100 : 0;
    return <>
      <PageHeader eyebrow="Student workspace" title={`Welcome, ${activeUser.fullName.split(' ')[0]} 👋`} description="Your placement activity, upcoming interviews and application progress in one place." actions={<button className="btn btn-secondary" onClick={() => navigate('/drives')}><BriefcaseBusiness size={15} /> Explore drives</button>} />
      <div className="stat-grid">
        <StatCard label="Eligible drives" value={dashboard?.eligibleDrives ?? 0} hint="Currently open to you" icon={BriefcaseBusiness} />
        <StatCard label="Applied" value={dashboard?.applied ?? 0} hint="Applications submitted" icon={TicketCheck} accent="blue" />
        <StatCard label="Interviews" value={dashboard?.interviews ?? 0} hint="Scheduled interviews" icon={CalendarDays} accent="purple" />
        <StatCard label="Offers" value={dashboard?.offers ?? 0} hint="Selected applications" icon={IndianRupee} accent="green" />
      </div>
      <div className="content-grid">
        <section className="panel"><div className="panel-header"><div><h2>Next interview</h2><p>Your upcoming interview slot</p></div><CalendarDays size={17} color="#E8792B" /></div>
          <div className="panel-body">{dashboard?.nextInterview ? <div className="next-interview"><div className="calendar-icon"><CalendarDays size={21} /></div><div><strong>{dashboard.nextInterview.driveTitle} · {dashboard.nextInterview.roundName}</strong><p>{format(new Date(dashboard.nextInterview.startAt), 'EEE, dd MMM yyyy · hh:mm a')} – {format(new Date(dashboard.nextInterview.endAt), 'hh:mm a')}</p><small>{dashboard.nextInterview.panelistName} · {dashboard.nextInterview.room || 'Room to be confirmed'}</small><div style={{ marginTop: 12 }}><Link to="/interviews" className="btn btn-secondary btn-small">View details</Link></div></div></div> : <EmptyState title="No interview scheduled" description="When an interview is assigned, its date and panel details will appear here." />}</div>
        </section>
        <section className="panel"><div className="panel-header"><div><h2>Profile strength</h2><p>Keep your academic profile updated</p></div><GraduationCap size={18} color="#3868D9" /></div>
          <div className="panel-body"><div style={{ display: 'flex', alignItems: 'baseline', justifyContent: 'space-between' }}><strong style={{ fontSize: 23, color: '#1E293B' }}>{Math.round(profileScore)}%</strong><span className="muted">{profile?.cgpa} CGPA · {profile?.branch} · {profile?.activeBacklogs} backlogs</span></div><div className="profile-meter"><span style={{ width: `${profileScore}%` }} /></div><small className="muted">{profileScore >= 100 ? 'Your profile is complete.' : 'Add or update your skills and academic details to improve your profile.'}</small><div style={{ marginTop: 13 }}><Link to="/profile" className="btn btn-secondary btn-small">Update profile</Link></div></div>
        </section>
      </div>
      <section className="panel"><div className="panel-header"><div><h2>Application tracker</h2><p>Track every active placement application</p></div><Link to="/applications" className="panel-link">View all</Link></div>
        {dashboard?.applications?.length ? <div className="data-table-wrap"><table className="data-table"><thead><tr><th>Company</th><th>Role</th><th>Round</th><th>Status</th></tr></thead><tbody>{dashboard.applications.slice(0, 8).map((app) => <tr key={app.id}><td><strong>{app.companyName}</strong></td><td>{app.driveTitle} · {app.packageLpa} LPA</td><td>{app.currentRoundName || '—'}</td><td><StatusPill value={app.stage} /></td></tr>)}</tbody></table></div> : <EmptyState title="No applications yet" description="Explore open placement drives and apply to the ones that match your profile." />}
      </section>
    </>;
  }

  return <>
    <PageHeader eyebrow={`${activeUser.userType.toLowerCase()} workspace`} title={`Welcome, ${activeUser.fullName.split(' ')[0]}`} description="A live view of placement activity, drives and outcomes." actions={activeUser.userType === 'RECRUITER' ? <Link className="btn" to="/drives/new">＋ Create drive</Link> : <Link className="btn" to="/approvals">Review approvals</Link>} />
    <div className="stat-grid">
      <StatCard label="Total students" value={report?.totalStudents ?? 0} icon={Users} />
      <StatCard label="Placed" value={report?.placedStudents ?? 0} hint={`${report?.placementPercent ?? 0}% placement`} icon={TicketCheck} accent="green" />
      <StatCard label="Highest package" value={`${report?.highestPackage ?? 0} LPA`} icon={IndianRupee} accent="blue" />
      <StatCard label="Active companies" value={report?.companies ?? 0} icon={BriefcaseBusiness} accent="purple" />
    </div>
    <section className="panel"><div className="panel-header"><div><h2>Placement drives</h2><p>Latest drives and their current approval status</p></div><Link to="/drives" className="panel-link">View all drives</Link></div>
      {drives.length ? <div className="data-table-wrap"><table className="data-table"><thead><tr><th>Company</th><th>Role</th><th>Package</th><th>Deadline</th><th>Applicants</th><th>Status</th><th /></tr></thead><tbody>{drives.slice(0, 8).map((drive) => <tr key={drive.id}><td><strong>{drive.company.name}</strong></td><td>{drive.title}</td><td>{drive.packageLpa} LPA</td><td>{drive.deadline}</td><td>{drive.applicantCount}</td><td><StatusPill value={drive.status} /></td><td><Link className="panel-link" to={`/drives/${drive.id}/pipeline`}>Pipeline</Link></td></tr>)}</tbody></table></div> : <EmptyState />}
    </section>
  </>;
}
