import { useEffect, useState } from 'react';
import { Check, X, UploadCloud, ClipboardCheck, Eye } from 'lucide-react';
import toast from 'react-hot-toast';
import api, { errorMessage } from '../api/client';
import { useActiveUser } from '../context/ActiveUserContext';
import { EmptyState, Loading, PageHeader, StatusPill } from '../components/common/Ui';

export default function Approvals() {
  const { activeUser } = useActiveUser();
  const [drives, setDrives] = useState([]); const [selected, setSelected] = useState(null);
  const [eligibility, setEligibility] = useState(null); const [loading, setLoading] = useState(true);
  const [studentFile, setStudentFile] = useState(null); const [busy, setBusy] = useState(false);
  const load = () => { setLoading(true); api.get('/drives', { params: { status: 'DRAFT' } }).then(({ data }) => setDrives(data)).catch((e) => toast.error(errorMessage(e))).finally(() => setLoading(false)); };
  useEffect(() => { load(); }, []);
  async function inspect(drive) {
    setSelected(drive); setEligibility(null);
    try { const { data } = await api.get(`/drives/${drive.id}/eligibility`); setEligibility(data); }
    catch (e) { toast.error(errorMessage(e)); }
  }
  async function decide(approved) {
    if (!selected) return;
    setBusy(true);
    try { await api.put(`/drives/${selected.id}/approve`, { approved, note: approved ? 'Approved by placement officer' : 'Rejected by placement officer' }); toast.success(approved ? 'Drive approved.' : 'Drive rejected.'); setSelected(null); setEligibility(null); load(); }
    catch (e) { toast.error(errorMessage(e)); }
    finally { setBusy(false); }
  }
  async function override(candidate) {
    const note = window.prompt(`Why should ${candidate.fullName} receive an eligibility override?`, 'Approved by placement officer');
    if (!note) return;
    try { await api.post(`/drives/${selected.id}/overrides`, { studentId: candidate.studentId, note }); toast.success('Eligibility override recorded.'); await inspect(selected); }
    catch (e) { toast.error(errorMessage(e)); }
  }
  async function importStudents(e) {
    e.preventDefault(); if (!studentFile) { toast.error('Choose a student CSV file first.'); return; }
    const form = new FormData(); form.append('file', studentFile);
    setBusy(true);
    try { const { data } = await api.post('/students/import', form, { headers: { 'Content-Type': 'multipart/form-data' } }); toast.success(`${data.imported} student records imported.`); if (data.errors?.length) toast.error(`${data.errors.length} CSV row(s) need correction.`); setStudentFile(null); }
    catch (err) { toast.error(errorMessage(err)); }
    finally { setBusy(false); }
  }
  if (loading) return <Loading />;
  return <><PageHeader eyebrow="Placement officer" title="Drive approvals" description="Review eligibility previews, record manual overrides and approve placement drives." />
    <section className="panel"><div className="panel-header"><div><h2>Pending approval</h2><p>{drives.length} draft drives waiting for review</p></div><StatusPill value="DRAFT" /></div>
      {drives.length ? <div className="data-table-wrap"><table className="data-table"><thead><tr><th>Company</th><th>Position</th><th>Package</th><th>Deadline</th><th>Rules</th><th>Action</th></tr></thead><tbody>{drives.map((d) => <tr key={d.id}><td><strong>{d.company.name}</strong></td><td>{d.title}</td><td>{d.packageLpa} LPA</td><td>{d.deadline}</td><td>{d.rules.length}</td><td><button className="btn btn-secondary btn-small" onClick={() => inspect(d)}><Eye size={13} /> Review</button></td></tr>)}</tbody></table></div> : <EmptyState title="No pending approvals" description="New recruiter-created draft drives will appear here." />}
    </section>
    {selected && <section className="panel" style={{ marginTop: 15 }}><div className="panel-header"><div><h2>Review · {selected.company.name} — {selected.title}</h2><p>Eligibility results are calculated using the current student profiles</p></div><button className="link-button" onClick={() => { setSelected(null); setEligibility(null); }}>Close</button></div>
      {!eligibility ? <Loading label="Calculating eligibility preview" /> : <><div className="panel-body"><div className="preview-card"><strong>{eligibility.eligibleCount} <small style={{ display: 'inline' }}>of {eligibility.totalStudents} eligible students</small></strong><div className="progress-track"><span style={{ width: `${eligibility.totalStudents ? eligibility.eligibleCount / eligibility.totalStudents * 100 : 0}%` }} /></div></div><div className="rule-chips" style={{ marginTop: 12 }}>{selected.rules.map((r) => <span className="rule-chip" key={r.id}>{r.field} {r.operator} {r.value}</span>)}</div></div>
        <div className="data-table-wrap"><table className="data-table"><thead><tr><th>Student</th><th>Roll no</th><th>Branch</th><th>CGPA</th><th>Eligibility / reasons</th><th>Override</th></tr></thead><tbody>{eligibility.candidates.map((c) => <tr key={c.studentId}><td><strong>{c.fullName}</strong></td><td>{c.rollNo}</td><td>{c.branch}</td><td>{c.cgpa}</td><td>{c.eligible ? <span className="text-success">Eligible</span> : c.reasons.join('; ')}</td><td>{c.eligible ? c.overridden ? 'Overridden' : '—' : <button className="link-button" onClick={() => override(c)}>Grant override</button>}</td></tr>)}</tbody></table></div>
        <div className="panel-body approval-actions"><button className="btn btn-danger" disabled={busy} onClick={() => decide(false)}><X size={14} /> Reject drive</button><button className="btn" disabled={busy} onClick={() => decide(true)}><Check size={14} /> Approve drive</button></div>
      </>}
    </section>}
    <section className="panel" style={{ marginTop: 15 }}><div className="panel-header"><div><h2>Bulk student import</h2><p>Upload student profiles from a CSV file</p></div><UploadCloud size={18} color="#E8792B" /></div><div className="panel-body"><form className="import-row" onSubmit={importStudents}><input type="file" accept=".csv,text/csv" onChange={(e) => setStudentFile(e.target.files?.[0] || null)} /><button className="btn btn-secondary" disabled={busy}><UploadCloud size={14} /> Import students</button></form><p className="form-help">Required CSV headers: rollNo, fullName, email, branch, cgpa, activeBacklogs, graduationYear. Optional: skills. Skills should be comma-separated in a single cell.</p></div></section>
  </>;
}
