import { useEffect, useState } from 'react';
import { CalendarDays, Clock3, MapPin, UserRound } from 'lucide-react';
import toast from 'react-hot-toast';
import api, { errorMessage } from '../api/client';
import { useActiveUser } from '../context/ActiveUserContext';
import { EmptyState, Loading, PageHeader, StatusPill } from '../components/common/Ui';

export default function MyInterviews() {
  const { activeUser } = useActiveUser(); const [slots, setSlots] = useState([]); const [loading, setLoading] = useState(true);
  useEffect(() => { if (!activeUser) return; api.get('/slots', { params: { studentId: activeUser.id } }).then(({ data }) => setSlots(data)).catch((e) => toast.error(errorMessage(e))).finally(() => setLoading(false)); }, [activeUser]);
  if (loading) return <Loading />;
  return <><PageHeader eyebrow="Student workspace" title="My interviews" description="Your assigned interview schedule and panelist details, including rescheduled slots." />
    <div className="interview-list">{slots.length ? slots.map((s) => <article className="panel interview-card" key={s.id}><div className="interview-date"><strong>{new Date(s.startAt).toLocaleDateString([], { day: '2-digit' })}</strong><span>{new Date(s.startAt).toLocaleDateString([], { month: 'short' })}</span></div><div className="interview-main"><strong>{s.driveTitle} · {s.roundName}</strong><p><Clock3 size={13} /> {new Date(s.startAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })} – {new Date(s.endAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}</p><p><UserRound size={13} /> {s.panelistName}</p><p><MapPin size={13} /> {s.room || 'Location to be confirmed'}</p></div><StatusPill value={s.status} /></article>) : <EmptyState title="No interviews scheduled" description="Interview assignments will appear here as soon as a recruiter schedules them." />}</div>
  </>;
}
