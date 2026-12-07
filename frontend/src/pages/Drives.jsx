import { useEffect, useMemo, useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { Search, MapPin, CalendarDays, Users, IndianRupee, Plus, ArrowUpRight } from 'lucide-react';
import { differenceInHours, format } from 'date-fns';
import toast from 'react-hot-toast';
import api, { errorMessage } from '../api/client';
import { useActiveUser } from '../context/ActiveUserContext';
import { EmptyState, Loading, PageHeader, StatusPill } from '../components/common/Ui';

export default function Drives() {
  const { activeUser } = useActiveUser();
  const [drives, setDrives] = useState([]);
  const [search, setSearch] = useState('');
  const [category, setCategory] = useState('ALL');
  const [packageFilter, setPackageFilter] = useState('ALL');
  const [onlyEligible, setOnlyEligible] = useState(false);
  const [loading, setLoading] = useState(true);
  const [applying, setApplying] = useState(null);
  const navigate = useNavigate();

  const load = () => {
    setLoading(true);
    api.get('/drives', { params: activeUser?.userType === 'STUDENT' ? { eligibleFor: activeUser.id } : {} })
      .then(({ data }) => setDrives(data))
      .catch((e) => toast.error(errorMessage(e)))
      .finally(() => setLoading(false));
  };
  useEffect(() => { if (activeUser) load(); }, [activeUser]);

  const visible = useMemo(() => drives.filter((d) => {
    const searchMatch = `${d.company.name} ${d.title}`.toLowerCase().includes(search.toLowerCase());
    const categoryMatch = category === 'ALL' || d.company.category === category;
    const packageMatch = packageFilter === 'ALL' || (packageFilter === 'UNDER_5' && d.packageLpa < 5)
      || (packageFilter === '5_TO_10' && d.packageLpa >= 5 && d.packageLpa <= 10)
      || (packageFilter === 'OVER_10' && d.packageLpa > 10);
    const eligibleMatch = !onlyEligible || d.eligible === true;
    const statusMatch = activeUser?.userType !== 'STUDENT' || ['APPROVED', 'ONGOING'].includes(d.status);
    return searchMatch && categoryMatch && packageMatch && eligibleMatch && statusMatch;
  }), [drives, search, category, packageFilter, onlyEligible, activeUser]);

  async function apply(drive) {
    setApplying(drive.id);
    try {
      await api.post('/applications', { driveId: drive.id, studentId: activeUser.id });
      toast.success(`Application submitted to ${drive.company.name}`);
      load();
    } catch (e) { toast.error(errorMessage(e)); }
    finally { setApplying(null); }
  }

  const isStudent = activeUser?.userType === 'STUDENT';
  return <>
    <PageHeader eyebrow="Placement opportunities" title={isStudent ? 'Drives' : 'Placement drives'} description={isStudent ? 'Discover opportunities and understand your eligibility before applying.' : 'Manage placement drives, review applicants and open the recruitment pipeline.'} actions={!isStudent && <Link to="/drives/new" className="btn"><Plus size={15} /> Create drive</Link>} />
    <div className="toolbar">
      <div style={{ position: 'relative', flex: '1 1 220px', maxWidth: 340 }}><Search size={15} style={{ position: 'absolute', top: 10, left: 10, color: '#9AA4B2' }} /><input className="filter-input" style={{ paddingLeft: 32, width: '100%' }} placeholder="Search company or role" value={search} onChange={(e) => setSearch(e.target.value)} /></div>
      <select className="toolbar-control" value={packageFilter} onChange={(e) => setPackageFilter(e.target.value)}><option value="ALL">Any package</option><option value="UNDER_5">Below 5 LPA</option><option value="5_TO_10">5–10 LPA</option><option value="OVER_10">Above 10 LPA</option></select>
      <select className="toolbar-control" value={category} onChange={(e) => setCategory(e.target.value)}><option value="ALL">All categories</option><option value="DREAM">Dream</option><option value="SUPER">Super</option><option value="NORMAL">Normal</option></select>
      {isStudent && <label className="chip" style={{ cursor: 'pointer', gap: 7 }}><input type="checkbox" checked={onlyEligible} onChange={(e) => setOnlyEligible(e.target.checked)} /> Eligible only</label>}
    </div>
    {loading ? <Loading label="Loading placement drives" /> : visible.length ? <div className="drives-grid">{visible.map((drive) => {
      const remaining = differenceInHours(new Date(`${drive.deadline}T23:59:00`), new Date());
      const canApply = isStudent && drive.eligible && ['APPROVED', 'ONGOING'].includes(drive.status) && remaining >= 0;
      return <article className="drive-card" key={drive.id}>
        <div className="drive-card-top"><div><span className="company-name">{drive.company.name} · {drive.company.sector}</span><h3>{drive.title}</h3></div><StatusPill value={drive.company.category} /></div>
        <div className="drive-meta"><span><IndianRupee size={13} /> {drive.packageLpa} LPA</span><span><MapPin size={13} /> {drive.location}</span></div>
        <div className="drive-meta"><span><CalendarDays size={13} /> Deadline {format(new Date(`${drive.deadline}T00:00:00`), 'dd MMM yyyy')}</span><span><Users size={13} /> {drive.applicantCount} applied</span><span className={`deadline-chip ${remaining < 3 ? 'critical' : remaining < 24 ? 'urgent' : ''}`}>{remaining < 0 ? 'Closed' : remaining < 3 ? 'Less than 3h' : remaining < 24 ? 'Less than 24h' : `${Math.ceil(remaining / 24)} days left`}</span></div>
        {isStudent ? <>
          <div className="rule-chips">{drive.rules.filter(r => r.required).map((rule) => <span key={rule.id} className={`rule-chip ${drive.eligibilityReasons?.some(reason => reason.toLowerCase().startsWith(rule.field.toLowerCase())) ? 'fail' : ''}`}>{rule.field === 'CGPA' ? `CGPA ${rule.operator} ${rule.value}` : rule.field === 'BRANCH' ? `Branch ${rule.value.replaceAll(',', '/')}` : rule.field === 'ACTIVE_BACKLOGS' ? `Backlogs ${rule.operator} ${rule.value}` : `${rule.field} ${rule.operator} ${rule.value}`}</span>)}</div>
          {drive.eligible === false && drive.eligibilityReasons?.length > 0 && <div className="eligibility-warning">{drive.eligibilityReasons.map((r, i) => <div key={i}>• {r}</div>)}</div>}
          <div className="drive-card-footer"><span className="muted">{drive.eligible ? 'You meet the listed criteria' : 'Eligibility requirements not met'}</span>{canApply ? <button className="btn btn-small" disabled={applying === drive.id} onClick={() => apply(drive)}>{applying === drive.id ? 'Applying...' : 'Apply now'}</button> : <button className="btn btn-secondary btn-small" disabled>{drive.status !== 'APPROVED' && drive.status !== 'ONGOING' ? drive.status : drive.eligible ? 'Deadline passed' : 'Not eligible'}</button>}</div>
        </> : <div className="drive-card-footer"><span className="muted">{drive.status} · {drive.applicantCount} applicants</span><Link className="btn btn-secondary btn-small" to={`/drives/${drive.id}/pipeline`}>Open pipeline <ArrowUpRight size={13} /></Link></div>}
      </article>;
    })}</div> : <EmptyState title="No matching drives" description="Try changing your search or filters. Approved drives will appear here." />}
  </>;
}
