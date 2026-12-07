import { useEffect, useState } from 'react';
import { useFieldArray, useForm } from 'react-hook-form';
import { useNavigate } from 'react-router-dom';
import { Plus, Trash2, Eye, Save, Send, Users, ListChecks } from 'lucide-react';
import toast from 'react-hot-toast';
import api, { errorMessage } from '../api/client';
import { EmptyState, Loading, PageHeader } from '../components/common/Ui';

const initialRules = [
  { field: 'CGPA', operator: '>=', value: '7.0', required: true },
  { field: 'BRANCH', operator: 'IN', value: 'CSE,IT,ECE', required: true },
  { field: 'ACTIVE_BACKLOGS', operator: '<=', value: '0', required: true },
];
const initialRounds = [
  { roundNo: 1, name: 'Aptitude', type: 'APTITUDE', durationMin: 20 },
  { roundNo: 2, name: 'Technical', type: 'TECH', durationMin: 20 },
  { roundNo: 3, name: 'HR', type: 'HR', durationMin: 20 },
];

export default function CreateDrive() {
  const [companies, setCompanies] = useState([]);
  const [preview, setPreview] = useState(null);
  const [previewLoading, setPreviewLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const navigate = useNavigate();
  const { register, control, handleSubmit, getValues, formState: { errors } } = useForm({
    defaultValues: { companyId: '', title: '', packageLpa: '6.0', location: 'Indore', deadline: new Date(Date.now() + 30 * 86400000).toISOString().slice(0, 10), rounds: initialRounds, rules: initialRules },
  });
  const rounds = useFieldArray({ control, name: 'rounds' });
  const rules = useFieldArray({ control, name: 'rules' });
  useEffect(() => { api.get('/companies').then(({ data }) => setCompanies(data)).catch((e) => toast.error(errorMessage(e))); }, []);

  const buildPayload = () => {
    const values = getValues();
    return { ...values, companyId: Number(values.companyId), packageLpa: Number(values.packageLpa),
      rounds: values.rounds.map((r, i) => ({ ...r, roundNo: Number(r.roundNo || i + 1), durationMin: Number(r.durationMin) })),
      rules: values.rules.map((r) => ({ ...r, value: String(r.value), required: Boolean(r.required) })) };
  };

  async function runPreview() {
    if (!getValues('companyId') || !getValues('title') || !getValues('deadline')) {
      toast.error('Select a company and complete the drive title and deadline first.'); return;
    }
    setPreviewLoading(true);
    try { const { data } = await api.post('/drives/eligibility-preview', buildPayload()); setPreview(data); }
    catch (e) { toast.error(errorMessage(e)); }
    finally { setPreviewLoading(false); }
  }

  async function saveDrive(values, event) {
    if (!companies.length) { toast.error('Create or seed a company before creating a drive.'); return; }
    const submitForApproval = event?.nativeEvent?.submitter?.dataset?.mode === 'approval';
    setSaving(true);
    try {
      await api.post('/drives', buildPayload());
      toast.success(submitForApproval ? 'Drive submitted as a draft for officer approval.' : 'Drive saved as draft.');
      navigate('/drives');
    } catch (e) { toast.error(errorMessage(e)); }
    finally { setSaving(false); }
  }

  return <>
    <PageHeader eyebrow="Recruitment setup" title="Create drive" description="Set the company, hiring rounds and configurable student eligibility rules." actions={<button className="btn btn-secondary" type="button" onClick={() => navigate('/drives')}>Cancel</button>} />
    {!companies.length ? <EmptyState title="No companies available" description="The sample database should seed six companies. Restart the backend if you have an empty database." /> : <form onSubmit={handleSubmit(saveDrive)}>
      <div className="two-col">
        <section className="panel"><div className="panel-header"><div><h2>Drive details</h2><p>Basic information students will see</p></div></div><div className="panel-body">
          <div className="form-grid">
            <div className="form-field full"><label>Company</label><select {...register('companyId', { required: 'Select a company' })}><option value="">Select company</option>{companies.map((c) => <option key={c.id} value={c.id}>{c.name} · {c.category}</option>)}</select>{errors.companyId && <small className="form-error">{errors.companyId.message}</small>}</div>
            <div className="form-field full"><label>Job title</label><input placeholder="e.g. Software Engineer" {...register('title', { required: 'Job title is required' })} />{errors.title && <small className="form-error">{errors.title.message}</small>}</div>
            <div className="form-field"><label>Package (LPA)</label><input type="number" step="0.1" min="0.1" {...register('packageLpa', { required: true, min: 0.1 })} /></div>
            <div className="form-field"><label>Location</label><input placeholder="Pune / Remote" {...register('location', { required: true })} /></div>
            <div className="form-field"><label>Application deadline</label><input type="date" {...register('deadline', { required: true })} /></div>
          </div>
        </div>
          <div className="panel-header"><div><h2>Hiring rounds</h2><p>Order and duration of each placement round</p></div><button type="button" className="btn btn-secondary btn-small" onClick={() => rounds.append({ roundNo: rounds.fields.length + 1, name: '', type: 'TECH', durationMin: 20 })}><Plus size={13} /> Add round</button></div>
          <div className="panel-body">{rounds.fields.map((field, index) => <div className="round-row" key={field.id}><input className="inline-field" type="number" min="1" aria-label="Round number" {...register(`rounds.${index}.roundNo`)} /><input className="inline-field" placeholder="Round name" {...register(`rounds.${index}.name`, { required: true })} /><select className="inline-field" {...register(`rounds.${index}.type`)}><option value="APTITUDE">Aptitude</option><option value="TECH">Technical</option><option value="GD">Group discussion</option><option value="HR">HR</option></select><input className="inline-field" type="number" min="5" max="480" aria-label="Duration minutes" {...register(`rounds.${index}.durationMin`)} /><button type="button" className="icon-button" title="Remove round" onClick={() => rounds.remove(index)} disabled={rounds.fields.length <= 1}><Trash2 size={15} /></button></div>)}</div>
        </section>

        <section className="panel"><div className="panel-header"><div><h2>Eligibility rules</h2><p>All required rules must pass for a student to be eligible</p></div><ListChecks size={17} color="#E8792B" /></div>
          <div className="panel-body">{rules.fields.map((field, index) => <div className="rule-row" key={field.id}>
            <select className="inline-field" {...register(`rules.${index}.field`)}><option value="CGPA">CGPA</option><option value="BRANCH">Branch</option><option value="ACTIVE_BACKLOGS">Active backlogs</option><option value="GRADUATION_YEAR">Graduation year</option><option value="SKILL">Skill contains</option></select>
            <select className="inline-field" {...register(`rules.${index}.operator`)}><option value=">=">≥</option><option value="<=">≤</option><option value="=">=</option><option value="IN">IN</option><option value="CONTAINS">Contains</option></select>
            <input className="inline-field" placeholder="Value" {...register(`rules.${index}.value`, { required: true })} />
            <button type="button" className="icon-button" title="Remove rule" onClick={() => rules.remove(index)} disabled={rules.fields.length <= 1}><Trash2 size={15} /></button>
            <label className="form-help" style={{ gridColumn: '1 / -1', display: 'flex', gap: 6, alignItems: 'center' }}><input type="checkbox" {...register(`rules.${index}.required`)} /> Required rule</label>
          </div>)}
            <button type="button" className="btn btn-secondary btn-small" onClick={() => rules.append({ field: 'SKILL', operator: 'CONTAINS', value: '', required: false })}><Plus size={13} /> Add rule</button>
          </div>
          <div className="panel-header"><div><h2>Eligibility preview</h2><p>Evaluate the current student profiles before saving</p></div><button type="button" className="btn btn-secondary btn-small" onClick={runPreview} disabled={previewLoading}><Eye size={13} /> {previewLoading ? 'Checking...' : 'Preview'}</button></div>
          <div className="panel-body">{preview ? <><div className="preview-card"><strong>{preview.eligibleCount} <small style={{ display: 'inline', color: '#60967B' }}>of {preview.totalStudents} students eligible</small></strong><div className="progress-track"><span style={{ width: `${preview.totalStudents ? preview.eligibleCount / preview.totalStudents * 100 : 0}%` }} /></div><small>Eligibility is based on the profile data currently stored in MySQL.</small></div>
              {Object.keys(preview.exclusionReasons || {}).length > 0 && <div className="exclusion-list"><strong>Top exclusion categories</strong>{Object.entries(preview.exclusionReasons).map(([key, value]) => <span key={key}>{key}: {value}</span>)}</div>}
              <details className="preview-details"><summary>View student-by-student results</summary><div className="data-table-wrap"><table className="data-table"><thead><tr><th>Student</th><th>CGPA</th><th>Branch</th><th>Result</th><th>Reason</th></tr></thead><tbody>{preview.candidates.slice(0, 12).map((c) => <tr key={c.studentId}><td>{c.fullName}</td><td>{c.cgpa}</td><td>{c.branch}</td><td>{c.eligible ? 'Eligible' : 'Not eligible'}</td><td>{c.reasons.join('; ') || '—'}</td></tr>)}</tbody></table></div></details>
            </> : <EmptyState title="Preview not generated" description="Add your drive rules and select Preview to see eligible and excluded students." />}</div>
          <div className="panel-body" style={{ borderTop: '1px solid #EEF1F4', display: 'flex', gap: 9, justifyContent: 'flex-end', flexWrap: 'wrap' }}>
            <button type="submit" data-mode="draft" className="btn btn-secondary" disabled={saving}><Save size={14} /> Save draft</button>
            <button type="submit" data-mode="approval" className="btn" disabled={saving}><Send size={14} /> {saving ? 'Saving...' : 'Submit for approval'}</button>
          </div>
        </section>
      </div>
    </form>}
  </>;
}
