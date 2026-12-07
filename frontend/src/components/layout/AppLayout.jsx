import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { Activity, Bell, BookOpenCheck, BriefcaseBusiness, CalendarDays, ChartNoAxesCombined, CheckCircle2, ChevronDown, ClipboardList, FilePlus2, GraduationCap, LayoutDashboard, Menu, Users, X } from 'lucide-react';
import { useEffect, useMemo, useState } from 'react';
import { useActiveUser } from '../../context/ActiveUserContext';
import useLiveEvents from '../../hooks/useLiveEvents';
import { Loading } from '../common/Ui';

const studentNav = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/drives', label: 'Drives', icon: BriefcaseBusiness },
  { to: '/applications', label: 'My Applications', icon: ClipboardList },
  { to: '/interviews', label: 'My Interviews', icon: CalendarDays },
  { to: '/profile', label: 'Profile', icon: GraduationCap },
];
const recruiterNav = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/drives', label: 'My Drives', icon: BriefcaseBusiness },
  { to: '/drives/new', label: 'Create Drive', icon: FilePlus2 },
  { to: '/scheduler', label: 'Scheduler', icon: CalendarDays },
  { to: '/reports', label: 'Reports', icon: ChartNoAxesCombined },
];
const officerNav = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/approvals', label: 'Approvals', icon: CheckCircle2 },
  { to: '/drives', label: 'Drives', icon: BriefcaseBusiness },
  { to: '/reports', label: 'Reports', icon: ChartNoAxesCombined },
  { to: '/activity', label: 'Activity log', icon: Activity },
];

export default function AppLayout() {
  const { users, activeUser, setActiveUser, loading } = useActiveUser();
  const [mobileOpen, setMobileOpen] = useState(false);
  const location = useLocation();
  const navigate = useNavigate();
  useLiveEvents(activeUser?.id);
  const navItems = useMemo(() => activeUser?.userType === 'STUDENT' ? studentNav : activeUser?.userType === 'OFFICER' ? officerNav : recruiterNav, [activeUser]);

  useEffect(() => setMobileOpen(false), [location.pathname]);
  if (loading) return <div className="full-loader"><Loading label="Loading PlaceTrack" /></div>;
  if (!activeUser) return <div className="full-loader"><div className="empty-state"><strong>PlaceTrack API is unavailable</strong><p>Start the backend and refresh this page.</p></div></div>;

  const switcher = <select aria-label="Active user" value={activeUser.id} onChange={(e) => { setActiveUser(e.target.value); navigate('/dashboard'); }}>
    {users.map((user) => <option key={user.id} value={user.id}>{user.fullName} ({user.userType.toLowerCase()})</option>)}
  </select>;

  return <div className="app-shell">
    {mobileOpen && <button className="mobile-scrim" aria-label="Close navigation" onClick={() => setMobileOpen(false)} />}
    <aside className={`sidebar ${mobileOpen ? 'sidebar-open' : ''}`}>
      <div className="brand-lockup"><div className="brand-mark"><GraduationCap size={22} /></div><div><strong>PlaceTrack</strong><small>PLACEMENT MANAGEMENT</small></div><button className="icon-button mobile-close" onClick={() => setMobileOpen(false)} aria-label="Close menu"><X size={18} /></button></div>
      <div className="sidebar-caption">WORKSPACE</div>
      <nav className="sidebar-nav">{navItems.map(({ to, label, icon: Icon }) => <NavLink key={to} to={to} end={to === '/drives'} className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}><Icon size={18} /><span>{label}</span></NavLink>)}</nav>
      <div className="sidebar-bottom"><div className="sidebar-help"><div className="help-icon"><BookOpenCheck size={17} /></div><div><strong>Placement workspace</strong><small>Demo mode · No login</small></div></div><div className="sidebar-footer">PlaceTrack · PRD v1.0</div></div>
    </aside>
    <div className="main-shell">
      <header className="topbar">
        <div className="topbar-left"><button className="icon-button menu-toggle" onClick={() => setMobileOpen(true)} aria-label="Open menu"><Menu size={20} /></button><span className="breadcrumb">Workspace <span>/</span> {location.pathname === '/' ? 'Dashboard' : location.pathname.split('/').filter(Boolean).at(-1)?.replaceAll('-', ' ')}</span></div>
        <div className="topbar-right"><div className="active-user-control"><span className="user-role-dot" /><div className="user-switcher">{switcher}<ChevronDown size={14} /></div></div><div className="topbar-separator" /><button className="notification-button" title="Live notifications"><Bell size={18} /><i /></button><div className="avatar">{activeUser.fullName.split(' ').map((v) => v[0]).slice(0, 2).join('').toUpperCase()}</div></div>
      </header>
      <main className="page-content"><Outlet /></main>
      {activeUser.userType === 'STUDENT' && <nav className="mobile-bottom-nav">{studentNav.slice(0, 4).map(({ to, label, icon: Icon }) => <NavLink key={to} to={to} className={({ isActive }) => `bottom-nav-link ${isActive ? 'active' : ''}`}><Icon size={18} /><span>{label.replace('My ', '')}</span></NavLink>)}</nav>}
      <footer className="app-footer"><span>© 2026 PlaceTrack</span><span>Campus Placement Drive & Interview Scheduler</span></footer>
    </div>
  </div>;
}
