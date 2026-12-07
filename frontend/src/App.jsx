import { Navigate, Route, Routes } from 'react-router-dom';
import AppLayout from './components/layout/AppLayout';
import Dashboard from './pages/Dashboard';
import Drives from './pages/Drives';
import CreateDrive from './pages/CreateDrive';
import Pipeline from './pages/Pipeline';
import Scheduler from './pages/Scheduler';
import Reports from './pages/Reports';
import Approvals from './pages/Approvals';
import Profile from './pages/Profile';
import MyApplications from './pages/MyApplications';
import MyInterviews from './pages/MyInterviews';
import ActivityLog from './pages/ActivityLog';
import MyDriveScheduler from './pages/MyDriveScheduler';
import { useActiveUser } from './context/ActiveUserContext';

function HomeRedirect() {
  const { activeUser } = useActiveUser();
  return <Navigate to={activeUser?.userType === 'STUDENT' ? '/dashboard' : '/dashboard'} replace />;
}

function NotFound() { return <div className="not-found"><strong>Page not found</strong><p>This PlaceTrack page does not exist.</p><a href="/dashboard">Back to dashboard</a></div>; }

export default function App() {
  return <Routes><Route element={<AppLayout />}>
    <Route path="/" element={<HomeRedirect />} />
    <Route path="/dashboard" element={<Dashboard />} />
    <Route path="/drives" element={<Drives />} />
    <Route path="/drives/new" element={<CreateDrive />} />
    <Route path="/drives/:id/pipeline" element={<Pipeline />} />
    <Route path="/drives/:id/schedule" element={<Scheduler />} />
    <Route path="/scheduler" element={<MyDriveScheduler />} />
    <Route path="/reports" element={<Reports />} />
    <Route path="/approvals" element={<Approvals />} />
    <Route path="/profile" element={<Profile />} />
    <Route path="/applications" element={<MyApplications />} />
    <Route path="/interviews" element={<MyInterviews />} />
    <Route path="/activity" element={<ActivityLog />} />
    <Route path="*" element={<NotFound />} />
  </Route></Routes>;
}
