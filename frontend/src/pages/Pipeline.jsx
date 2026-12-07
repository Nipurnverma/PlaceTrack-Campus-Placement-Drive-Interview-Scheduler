import { useCallback, useEffect, useMemo, useState } from 'react';
import { DragDropContext, Draggable, Droppable } from '@hello-pangea/dnd';
import { useParams, Link } from 'react-router-dom';
import { ArrowLeft, CalendarDays, Upload, Send, RefreshCw } from 'lucide-react';
import toast from 'react-hot-toast';
import api, { errorMessage } from '../api/client';
import { useActiveUser } from '../context/ActiveUserContext';
import { EmptyState, Loading, PageHeader, StatusPill } from '../components/common/Ui';

export default function Pipeline() {
  const { id } = useParams();
  const { activeUser } = useActiveUser();
  const [drive, setDrive] = useState(null);
  const [apps, setApps] = useState([]);
  const [loading, setLoading] = useState(true);
  const [selectedRound, setSelectedRound] = useState('');
  const [cutoff, setCutoff] = useState('50');
  const [scoreFile, setScoreFile] = useState(null);
  const [busy, setBusy] = useState(false);
  const [uploadResult, setUploadResult] = useState(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [d, a] = await Promise.all([api.get(`/drives/${id}`), api.get('/applications', { params: { driveId: id } })]);
      setDrive(d.data); setApps(a.data);
      if (!selectedRound && d.data.rounds?.length) setSelectedRound(String(d.data.rounds[0].id));
    } catch (e) { toast.error(errorMessage(e)); }
    finally { setLoading(false); }
  }, [id]);
  useEffect(() => { load(); }, [load]);

  const columns = useMemo(() => {
    if (!drive) return [];
    const cols = [{ id: 'applied', label: 'APPLIED' }, ...drive.rounds.map((r) => ({ id: `round-${r.id}`, label: r.name, round: r })), { id: 'selected', label: 'SELECTED' }, { id: 'rejected', label: 'REJECTED' }];
    return cols.map((col) => ({ ...col, items: apps.filter((a) => {
      // Recruiters see pending decisions in their target column; student-facing stage remains unchanged until publish.
      const visibleStage = a.draftDecision || a.stage;
      const visibleRoundId = a.draftRoundId || a.currentRoundId;
      if (col.id === 'applied') return visibleStage === 'APPLIED';
      if (col.id === 'selected') return ['SELECTED', 'OFFER_ACCEPTED'].includes(visibleStage);
      if (col.id === 'rejected') return visibleStage === 'REJECTED';
      return ['IN_ROUND', 'SHORTLISTED'].includes(visibleStage) && visibleRoundId === col.round.id;
    }) }));
  }, [drive, apps]);

  async function onDragEnd(result) {
    if (!result.destination || result.source.droppableId === result.destination.droppableId) return;
    const app = apps.find((a) => String(a.id) === result.draggableId);
    const target = columns.find((c) => c.id === result.destination.droppableId);
    if (!app || !target) return;
    let body = {};
    if (target.id === 'applied') {
      const note = window.prompt('Add a note explaining why this applicant is being moved back to Applied:');
      if (!note?.trim()) return;
      body = { stage: 'APPLIED', remarks: note.trim() };
    } else if (target.id === 'selected') {
      const value = window.prompt('Enter the offered package in LPA:', String(app.packageLpa || '6.0'));
      if (!value || Number(value) <= 0) return;
      body = { stage: 'SELECTED', offeredPackage: Number(value) };
    } else if (target.id === 'rejected') body = { stage: 'REJECTED' };
    else {
      const previousRoundNo = app.currentRoundNo || 0;
      const nextRoundNo = target.round.roundNo;
      body = { stage: 'IN_ROUND', roundId: target.round.id };
      if (nextRoundNo < previousRoundNo) body.remarks = 'Moved back to a previous round by recruiter.';
    }
    setApps((previous) => previous.map((item) => item.id === app.id ? { ...item, stage: body.stage, currentRoundId: body.roundId ?? null, currentRoundName: target.round?.name || null, currentRoundNo: target.round?.roundNo || null } : item));
    try { await api.put(`/applications/${app.id}/move`, body); toast.success(`Draft decision saved for ${app.studentName}. Publish results to make it visible to students.`); await load(); }
    catch (e) { toast.error(errorMessage(e)); await load(); }
  }

  async function uploadScores() {
    if (!scoreFile || !selectedRound) { toast.error('Select a round and CSV file first.'); return; }
    const form = new FormData(); form.append('file', scoreFile);
    setBusy(true); setUploadResult(null);
    try {
      const { data } = await api.post(`/drives/${id}/scores`, form, { params: { roundId: selectedRound, cutoff }, headers: { 'Content-Type': 'multipart/form-data' } });
      setUploadResult(data); toast.success(`${data.accepted} shortlisted and ${data.rejected} below cutoff. Results are still drafts.`);
    } catch (e) { toast.error(errorMessage(e)); }
    finally { setBusy(false); }
  }

  async function publish() {
    if (!selectedRound) return;
    if (!window.confirm('Publish this round’s draft results? Students will receive the result notification.')) return;
    setBusy(true);
    try { const { data } = await api.post(`/drives/${id}/results/publish`, null, { params: { roundId: selectedRound } }); toast.success(`${data.published} results published.`); await load(); }
    catch (e) { toast.error(errorMessage(e)); }
    finally { setBusy(false); }
  }

  if (loading) return <Loading label="Loading recruitment pipeline" />;
  if (!drive) return <EmptyState title="Drive not found" description="Return to the drives list and open a valid drive." />;
  return <>
    <PageHeader eyebrow="Recruiter workspace" title={`${drive.company.name} · ${drive.title}`} description="Move applicants through the hiring rounds. Score uploads remain private until you publish results." actions={<><Link className="btn btn-secondary" to="/drives"><ArrowLeft size={14} /> Drives</Link><Link className="btn btn-secondary" to={`/drives/${id}/schedule`}><CalendarDays size={14} /> Scheduler</Link></>} />
    <div className="pipeline-toolbar"><div className="muted">{apps.length} total applicants · drag a card to update the pipeline</div><div className="page-actions"><select className="toolbar-control" value={selectedRound} onChange={(e) => setSelectedRound(e.target.value)}>{drive.rounds.map((r) => <option key={r.id} value={r.id}>{r.name}</option>)}</select><label className="btn btn-secondary btn-small" style={{ cursor: 'pointer' }}><Upload size={13} /> Choose scores CSV<input type="file" accept=".csv,text/csv" hidden onChange={(e) => setScoreFile(e.target.files?.[0] || null)} /></label><input className="toolbar-control" style={{ minWidth: 90, width: 90 }} type="number" value={cutoff} min="0" max="100" onChange={(e) => setCutoff(e.target.value)} title="Cut-off score" /><button className="btn btn-secondary btn-small" onClick={uploadScores} disabled={busy || !scoreFile}>Upload scores</button><button className="btn btn-small" onClick={publish} disabled={busy}><Send size={13} /> Publish results</button></div></div>
    {scoreFile && <div className="chip" style={{ marginBottom: 10 }}>Selected file: {scoreFile.name}</div>}
    {uploadResult && <div className="score-result"><strong>Score upload summary</strong><span>{uploadResult.processed} rows processed</span><span>{uploadResult.accepted} above cutoff</span><span>{uploadResult.rejected} below cutoff</span>{uploadResult.errors?.length > 0 && <details><summary>{uploadResult.errors.length} row errors</summary>{uploadResult.errors.map((e, i) => <p key={i}>{e}</p>)}</details>}</div>}
    <DragDropContext onDragEnd={onDragEnd}><div className="pipeline-board">{columns.map((column) => <div className="pipeline-column" key={column.id}><header><span>{column.label.toUpperCase()}</span><span className="column-count">{column.items.length}</span></header><Droppable droppableId={column.id}>{(provided, snapshot) => <div className="pipeline-drop" ref={provided.innerRef} {...provided.droppableProps} style={{ background: snapshot.isDraggingOver ? '#D9E5F4' : 'transparent' }}>{column.items.map((app, index) => <Draggable draggableId={String(app.id)} index={index} key={app.id}>{(drag, state) => <article ref={drag.innerRef} {...drag.draggableProps} {...drag.dragHandleProps} className="applicant-card" style={{ ...drag.draggableProps.style, borderLeftColor: column.id === 'selected' ? '#1A9B67' : column.id === 'rejected' ? '#D84F56' : column.id === 'applied' ? '#F47B20' : '#3E76D9', opacity: state.isDragging ? .85 : 1 }}><strong>{app.studentName}</strong><small>{app.branch} · CGPA {app.cgpa} · {app.rollNo}</small>{app.latestScore != null && <small>Latest score: {app.latestScore}</small>}{app.draftDecision && <small className="draft-decision">Draft: {app.draftDecision.replaceAll('_', ' ')}{app.draftOfferedPackage ? ` · ${app.draftOfferedPackage} LPA` : ''}</small>}{app.nextInterviewAt && <small>▣ {new Date(app.nextInterviewAt).toLocaleString()} · {app.panelistName}</small>}<div style={{ marginTop: 7 }}><StatusPill value={app.stage} /></div></article>}</Draggable>)}{provided.placeholder}{column.items.length === 0 && <div className="column-empty">Drop applicants here</div>}</div>}</Droppable></div>)}</div></DragDropContext>
    <p className="muted" style={{ marginTop: 8 }}>Keyboard users can focus a card and use the drag-and-drop keyboard controls. Draft round scores are not returned by student endpoints.</p>
  </>;
}
