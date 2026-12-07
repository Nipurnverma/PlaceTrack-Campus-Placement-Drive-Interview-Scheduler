import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { Save, GraduationCap } from 'lucide-react';
import toast from 'react-hot-toast';
import api, { errorMessage } from '../api/client';
import { useActiveUser } from '../context/ActiveUserContext';
import { Loading, PageHeader, StatusPill } from '../components/common/Ui';

export default function Profile() {
  const { activeUser } = useActiveUser(); const [loading, setLoading] = useState(true); const [saving, setSaving] = useState(false);
  const { register, handleSubmit, reset } = useForm();
  useEffect(() => { api.get(`/students/${activeUser.id}`).then(({ data }) => reset({ ...data, skills: (data.skills || []).join(', ') })).catch((e) => toast.error(errorMessage(e))).finally(() => setLoading(false)); }, [activeUser, reset]);
  async function save(values) {
    setSaving(true);
    try { await api.put(`/students/${activeUser.id}`, { ...values, cgpa: Number(values.cgpa), activeBacklogs: Number(values.activeBacklogs), graduationYear: Number(values.graduationYear), skills: (values.skills || '').split(',').map((s) => s.trim()).filter(Boolean) }); toast.success('Profile updated.'); }
    catch (e) { toast.error(errorMessage(e)); }
    finally { setSaving(false); }
  }
  if (loading) return <Loading />;
  return <><PageHeader eyebrow="Student workspace" title="My profile" description="Keep your academic details and skills accurate so the eligibility engine can evaluate you correctly." />
    <div className="two-col"><section className="panel"><div className="panel-header"><div><h2>Academic profile</h2><p>Changes are stored in the PlaceTrack database</p></div><GraduationCap size={18} color="#E8792B" /></div><div className="panel-body"><form className="form-grid" onSubmit={handleSubmit(save)}>
      <div className="form-field"><label>Full name</label><input value={activeUser.fullName} disabled /></div><div className="form-field"><label>Email</label><input value={activeUser.email} disabled /></div>
      <div className="form-field"><label>Roll number</label><input {...register('rollNo', { required: true })} /></div><div className="form-field"><label>Branch</label><select {...register('branch')}><option>CSE</option><option>IT</option><option>ECE</option><option>MECH</option><option>EEE</option><option>CIVIL</option></select></div>
      <div className="form-field"><label>CGPA</label><input type="number" step="0.01" min="0" max="10" {...register('cgpa', { required: true })} /></div><div className="form-field"><label>Active backlogs</label><input type="number" min="0" {...register('activeBacklogs', { required: true })} /></div>
      <div className="form-field"><label>Graduation year</label><input type="number" min="2020" max="2100" {...register('graduationYear', { required: true })} /></div><div className="form-field"><label>Skills (comma separated)</label><input placeholder="Java, SQL, React" {...register('skills')} /></div>
      <div className="form-field full"><button className="btn" disabled={saving}><Save size={14} /> {saving ? 'Saving...' : 'Save profile'}</button></div>
    </form></div></section>
      <section className="panel"><div className="panel-header"><h2>Placement status</h2></div><div className="panel-body"><div style={{ marginBottom: 13 }}><StatusPill value={activeUser.userType} /></div><p className="muted">The placement status and highest package are updated automatically when a recruiter publishes a final selection.</p><div className="profile-info"><span>Active user ID</span><strong>{activeUser.id}</strong></div><div className="profile-info"><span>Demo identity</span><strong>{activeUser.fullName}</strong></div><div className="profile-info"><span>Role</span><strong>{activeUser.userType}</strong></div></div></section>
    </div>
  </>;
}
