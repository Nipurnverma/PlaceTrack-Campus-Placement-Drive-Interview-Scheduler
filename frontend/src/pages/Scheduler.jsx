import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, CalendarDays, Clock3, Plus, RefreshCw, UserRoundCheck } from 'lucide-react';
import toast from 'react-hot-toast';
import api, { errorMessage } from '../api/client';
import { useActiveUser } from '../context/ActiveUserContext';
import { EmptyState, Loading, PageHeader, StatusPill } from '../components/common/Ui';

const now = new Date();
const dateValue = (d) => d.toISOString().slice(0, 10);
const dateTimeValue = (date, time) => `${date}T${time}:00`;

export default function Scheduler() {
  const { id } = useParams();
  const { activeUser, users } = useActiveUser();
  const [drive, setDrive] = useState(null);
  const [roundId, setRoundId] = useState('');
  const [availability, setAvailability] = useState([]);
  const [slots, setSlots] = useState([]);
  const [unscheduled, setUnscheduled] = useState([]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [panelistId, setPanelistId] = useState('');
  const [availabilityDate, setAvailabilityDate] = useState(dateValue(new Date(Date.now() + 2 * 86400000)));
  const [fromTime, setFromTime] = useState('10:00');
  const [toTime, setToTime] = useState('13:00');
  const [scheduleStart, setScheduleStart] = useState(dateValue(new Date(Date.now() + 1 * 86400000)));
  const [scheduleEnd, setScheduleEnd] = useState(dateValue(new Date(Date.now() + 7 * 86400000)));
  const [startTime, setStartTime] = useState('09:00');
  const [endTime, setEndTime] = useState('17:00');
  const [room, setRoom] = useState('Room 204');

  const loadDrive = useCallback(async () => {
    try {
      const { data } = await api.get(`/drives/${id}`);
      setDrive(data);
      if (!roundId && data.rounds?.length) setRoundId(String(data.rounds[0].id));
    } catch (e) { toast.error(errorMessage(e)); }
  }, [id]);

  const loadRoundData = useCallback(async () => {
    if (!roundId) return;
    setLoading(true);
    try {
      const [a, s] = await Promise.all([api.get(`/rounds/${roundId}/availability`), api.get('/slots', { params: { roundId } })]);
      setAvailability(a.data); setSlots(s.data); setUnscheduled([]);
    } catch (e) { toast.error(errorMessage(e)); }
    finally { setLoading(false); }
  }, [roundId]);

  useEffect(() => { loadDrive(); }, [loadDrive]);
  useEffect(() => { loadRoundData(); }, [loadRoundData]);

  const panelists = useMemo(() => {
    const byId = new Map();
    availability.forEach((a) => byId.set(a.panelistId, { id: a.panelistId, name: a.panelistName }));
    users.filter((u) => u.userType !== 'STUDENT').forEach((u) => { if (!byId.has(u.id)) byId.set(u.id, { id: u.id, name: u.fullName }); });
    return [...byId.values()];
  }, [availability, users]);
  const panels = useMemo(() => panelists.map((panel) => ({ ...panel, slots: slots.filter((s) => s.panelistId === panel.id).sort((a, b) => a.startAt.localeCompare(b.startAt)) })), [panelists, slots]);

  async function addAvailability(e) {
    e.preventDefault();
    if (!panelistId) { toast.error('Select a panelist.'); return; }
    setBusy(true);
    try {
      await api.post(`/rounds/${roundId}/availability`, { panelistId: Number(panelistId), availableFrom: dateTimeValue(availabilityDate, fromTime), availableTo: dateTimeValue(availabilityDate, toTime) });
      toast.success('Panel availability added.'); await loadRoundData();
    } catch (err) { toast.error(errorMessage(err)); }
    finally { setBusy(false); }
  }

  async function autoSchedule() {
    if (!roundId) return;
    setBusy(true);
    try {
      const { data } = await api.post(`/rounds/${roundId}/schedule`, { startDate: scheduleStart, endDate: scheduleEnd, startTime, endTime, room });
      setUnscheduled(data.unscheduled || []);
      toast.success(`${data.scheduled} interview(s) scheduled; ${data.unscheduled.length} could not be scheduled.`);
      await loadRoundData();
    } catch (err) { toast.error(errorMessage(err)); }
    finally { setBusy(false); }
  }

  async function reschedule(slot, newPanelistId = slot.panelistId) {
    const value = window.prompt(`Enter the new start time for ${slot.studentName} (YYYY-MM-DDTHH:mm):`, slot.startAt.slice(0, 16));
    if (!value) return;
    const startAt = `${value}:00`;
    const durationMs = new Date(slot.endAt) - new Date(slot.startAt);
    const [datePart, timePart] = startAt.split('T');
    const [year, month, day] = datePart.split('-').map(Number);
    const [hour, minute, second] = timePart.split(':').map(Number);
    const endDate = new Date(year, month - 1, day, hour, minute, second + Math.round(durationMs / 1000));
    const pad = (part) => String(part).padStart(2, '0');
    const endAt = `${endDate.getFullYear()}-${pad(endDate.getMonth() + 1)}-${pad(endDate.getDate())}T${pad(endDate.getHours())}:${pad(endDate.getMinutes())}:${pad(endDate.getSeconds())}`;
    try { await api.put(`/slots/${slot.id}`, { startAt, endAt, panelistId: Number(newPanelistId), room: slot.room }); toast.success('Interview rescheduled.'); await loadRoundData(); }
    catch (err) { toast.error(errorMessage(err)); }
  }

  async function recordFeedback(slot) {
    const score = window.prompt('Interview score (0–10):', '8');
    if (score === null) return;
    const feedback = window.prompt('Feedback notes:', '');
    try { await api.put(`/slots/${slot.id}/feedback`, { score: Number(score), feedback }); toast.success('Feedback saved.'); await loadRoundData(); }
    catch (err) { toast.error(errorMessage(err)); }
  }

  if (!drive) return <Loading label="Loading interview scheduler" />;
  if (loading) return <Loading label="Loading panel calendar" />;
  const currentRound = drive.rounds.find((r) => String(r.id) === roundId);
  return <>
    <PageHeader eyebrow="Interview scheduling" title={`${currentRound?.name || 'Scheduler'} · ${drive.company.name}`} description={`Set panel availability and assign ${currentRound?.durationMin || 20}-minute interview slots without overlap.`} actions={<Link className="btn btn-secondary" to={`/drives/${id}/pipeline`}><ArrowLeft size={14} /> Pipeline</Link>} />
    <div className="toolbar"><select className="toolbar-control" value={roundId} onChange={(e) => { setUnscheduled([]); setRoundId(e.target.value); }}>{drive.rounds.map((r) => <option key={r.id} value={r.id}>{r.roundNo}. {r.name}</option>)}</select><span className="chip">{currentRound?.durationMin} min per interview</span><span className="chip">{slots.length} scheduled</span></div>
    <div className="two-col">
      <section className="panel"><div className="panel-header"><div><h2>Add panel availability</h2><p>Panelists can have more than one availability window</p></div><UserRoundCheck size={17} color="#E8792B" /></div><div className="panel-body"><form onSubmit={addAvailability} className="form-grid">
        <div className="form-field full"><label>Panelist</label><select value={panelistId} onChange={(e) => setPanelistId(e.target.value)}><option value="">Select panelist</option>{users.filter((u) => u.userType !== 'STUDENT').map((u) => <option key={u.id} value={u.id}>{u.fullName} · {u.userType}</option>)}</select></div>
        <div className="form-field full"><label>Availability date</label><input type="date" value={availabilityDate} onChange={(e) => setAvailabilityDate(e.target.value)} /></div>
        <div className="form-field"><label>From</label><input type="time" value={fromTime} onChange={(e) => setFromTime(e.target.value)} /></div><div className="form-field"><label>To</label><input type="time" value={toTime} onChange={(e) => setToTime(e.target.value)} /></div>
        <div className="form-field full"><button className="btn" disabled={busy}><Plus size={14} /> Add availability window</button></div>
      </form></div>
        <div className="panel-header"><div><h2>Availability windows</h2><p>Configured for this round</p></div></div><div className="panel-body">{availability.length ? availability.map((a) => <div className="availability-row" key={a.id}><strong>{a.panelistName}</strong><span>{a.availableFrom.replace('T', ' ')} – {a.availableTo.slice(11, 16)}</span></div>) : <EmptyState title="No availability configured" description="Add one or more panelist windows before running the scheduler." />}</div>
      </section>
      <section className="panel"><div className="panel-header"><div><h2>Auto-schedule interviews</h2><p>Greedy earliest-fit scheduling with cross-drive conflict checks</p></div><CalendarDays size={17} color="#E8792B" /></div><div className="panel-body"><div className="form-grid">
        <div className="form-field"><label>Start date</label><input type="date" value={scheduleStart} onChange={(e) => setScheduleStart(e.target.value)} /></div><div className="form-field"><label>End date</label><input type="date" value={scheduleEnd} onChange={(e) => setScheduleEnd(e.target.value)} /></div>
        <div className="form-field"><label>Daily start</label><input type="time" value={startTime} onChange={(e) => setStartTime(e.target.value)} /></div><div className="form-field"><label>Daily end</label><input type="time" value={endTime} onChange={(e) => setEndTime(e.target.value)} /></div>
        <div className="form-field full"><label>Room / location</label><input value={room} onChange={(e) => setRoom(e.target.value)} /></div>
        <div className="form-field full"><button className="btn" onClick={autoSchedule} disabled={busy || !availability.length}><RefreshCw size={14} /> {busy ? 'Working...' : 'Auto-schedule shortlisted applicants'}</button></div>
      </div><p className="form-help" style={{ marginTop: 10 }}>Only applicants assigned to this round in the pipeline are scheduled. Existing bookings are preserved.</p></div>
      </section>
    </div>
    {unscheduled.length > 0 && <section className="panel" style={{ marginTop: 16 }}><div className="panel-header"><div><h2>Applicants not scheduled</h2><p>These applicants need additional panel availability or a conflict-free window</p></div><span className="chip">{unscheduled.length} pending</span></div><div className="data-table-wrap"><table className="data-table"><thead><tr><th>Applicant</th><th>Application ID</th><th>Reason</th></tr></thead><tbody>{unscheduled.map((item) => <tr key={item.applicationId}><td><strong>{item.studentName}</strong></td><td>{item.applicationId}</td><td>{item.reason}</td></tr>)}</tbody></table></div></section>}
    <section className="panel" style={{ marginTop: 16 }}><div className="panel-header"><div><h2>Interview calendar</h2><p>One column per panelist · conflicts cannot be saved</p></div><span className="chip">{slots.length} scheduled</span></div>
      {panels.length ? <div className="panel-body"><div className="schedule-grid" style={{ gridTemplateColumns: `repeat(${Math.max(1, panels.length)}, minmax(190px,1fr))` }}>{panels.map((panel) => <div className="schedule-panel" key={panel.id}><h3>{panel.name}</h3>{panel.slots.length ? panel.slots.map((slot) => <div key={slot.id} className="schedule-slot"><strong>{slot.studentName}</strong><span>{new Date(slot.startAt).toLocaleString([], { weekday: 'short', day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' })}</span><div style={{ marginTop: 5 }}><StatusPill value={slot.status} /></div><div className="slot-actions"><button className="link-button" onClick={() => reschedule(slot)}>Reschedule</button><select className="inline-field" aria-label={`Reassign ${slot.studentName} to another panelist`} defaultValue="" onChange={(e) => { if (e.target.value) reschedule(slot, Number(e.target.value)); }}><option value="">Change panelist…</option>{users.filter((u) => u.userType !== 'STUDENT' && u.id !== slot.panelistId).map((u) => <option key={u.id} value={u.id}>{u.fullName}</option>)}</select>{slot.status === 'SCHEDULED' && <button className="link-button" onClick={() => recordFeedback(slot)}>Feedback</button>}</div></div>) : <div className="schedule-slot free">No assigned interviews</div>}</div>)}</div></div> : <EmptyState title="No panelists yet" description="Add panel availability to display the calendar." />}
    </section>
  </>;
}
