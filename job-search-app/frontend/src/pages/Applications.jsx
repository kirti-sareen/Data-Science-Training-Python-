import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import { StagePill, ErrorBox, Empty, Modal, fmtDate } from '../components/ui.jsx';

const STAGES = [
  'SAVED', 'APPLIED', 'CALLBACK', 'PHONE_SCREEN', 'TECHNICAL',
  'ONSITE', 'OFFER', 'ACCEPTED', 'REJECTED', 'GHOSTED', 'WITHDRAWN',
];

const EMPTY_FORM = {
  company: '', role: '', jobUrl: '', location: '', salaryRange: '',
  source: '', stage: 'SAVED', appliedDate: '', notes: '', jobDescription: '',
};

export default function Applications() {
  const [apps, setApps] = useState([]);
  const [metrics, setMetrics] = useState(null);
  const [error, setError] = useState(null);
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState(EMPTY_FORM);
  const [filter, setFilter] = useState('ALL');
  const [saving, setSaving] = useState(false);
  const navigate = useNavigate();

  async function load() {
    try {
      const [a, m] = await Promise.all([api.get('/applications'), api.get('/applications/metrics')]);
      setApps(a);
      setMetrics(m);
    } catch (e) {
      setError(e);
    }
  }

  useEffect(() => { load(); }, []);

  const visible = useMemo(
    () => (filter === 'ALL' ? apps : apps.filter((a) => a.stage === filter)),
    [apps, filter],
  );

  function set(k, v) {
    setForm((f) => ({ ...f, [k]: v }));
  }

  async function submit(e) {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await api.post('/applications', { ...form, appliedDate: form.appliedDate || null });
      setShowForm(false);
      setForm(EMPTY_FORM);
      await load();
    } catch (err) {
      setError(err);
    } finally {
      setSaving(false);
    }
  }

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Applications</h1>
          <div className="sub">Track every application through the pipeline, with full stage history.</div>
        </div>
        <button onClick={() => setShowForm(true)}>+ Add application</button>
      </div>

      <ErrorBox error={error} />

      {metrics && (
        <div className="grid cols-4" style={{ marginBottom: 18 }}>
          <div className="card stat">
            <div className="value">{metrics.applied}</div>
            <div className="label">Applications sent</div>
          </div>
          <div className="card stat">
            <div className="value">{metrics.callbackRate}%</div>
            <div className="label">Callback rate</div>
            <div className="hint">{metrics.callbacks} callbacks</div>
          </div>
          <div className="card stat">
            <div className="value">{metrics.avgDaysToCallback ?? '—'}</div>
            <div className="label">Avg days to callback</div>
          </div>
          <div className="card stat">
            <div className="value">{metrics.activePipeline}</div>
            <div className="label">Active in pipeline</div>
          </div>
        </div>
      )}

      <div className="card">
        <div className="btn-row" style={{ marginBottom: 12 }}>
          <select style={{ width: 200, marginTop: 0 }} value={filter} onChange={(e) => setFilter(e.target.value)}>
            <option value="ALL">All stages ({apps.length})</option>
            {STAGES.map((s) => (
              <option key={s} value={s}>{s.replaceAll('_', ' ')}</option>
            ))}
          </select>
        </div>
        {visible.length === 0 ? (
          <Empty>No applications yet. Add your first one to start tracking.</Empty>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Company</th><th>Role</th><th>Stage</th><th>Source</th>
                  <th>Applied</th><th>Location</th>
                </tr>
              </thead>
              <tbody>
                {visible.map((a) => (
                  <tr key={a.id} className="clickable" onClick={() => navigate(`/applications/${a.id}`)}>
                    <td><strong>{a.company}</strong></td>
                    <td>{a.role}</td>
                    <td><StagePill stage={a.stage} /></td>
                    <td>{a.source || '—'}</td>
                    <td>{fmtDate(a.appliedDate)}</td>
                    <td>{a.location || '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {showForm && (
        <Modal title="Add application" onClose={() => setShowForm(false)}>
          <form onSubmit={submit}>
            <div className="form-row">
              <label className="field">Company *
                <input required value={form.company} onChange={(e) => set('company', e.target.value)} />
              </label>
              <label className="field">Role *
                <input required value={form.role} onChange={(e) => set('role', e.target.value)} />
              </label>
            </div>
            <div className="form-row">
              <label className="field">Stage
                <select value={form.stage} onChange={(e) => set('stage', e.target.value)}>
                  {STAGES.map((s) => <option key={s} value={s}>{s.replaceAll('_', ' ')}</option>)}
                </select>
              </label>
              <label className="field">Applied date
                <input type="date" value={form.appliedDate} onChange={(e) => set('appliedDate', e.target.value)} />
              </label>
            </div>
            <div className="form-row-3">
              <label className="field">Source
                <input placeholder="LinkedIn, referral..." value={form.source} onChange={(e) => set('source', e.target.value)} />
              </label>
              <label className="field">Location
                <input value={form.location} onChange={(e) => set('location', e.target.value)} />
              </label>
              <label className="field">Salary range
                <input value={form.salaryRange} onChange={(e) => set('salaryRange', e.target.value)} />
              </label>
            </div>
            <label className="field">Job URL
              <input value={form.jobUrl} onChange={(e) => set('jobUrl', e.target.value)} />
            </label>
            <label className="field">Job description <span className="muted">(used later for AI resume tailoring)</span>
              <textarea rows={4} value={form.jobDescription} onChange={(e) => set('jobDescription', e.target.value)} />
            </label>
            <label className="field">Notes
              <textarea rows={2} value={form.notes} onChange={(e) => set('notes', e.target.value)} />
            </label>
            <div className="btn-row">
              <button type="submit" disabled={saving}>{saving ? 'Saving…' : 'Save'}</button>
              <button type="button" className="secondary" onClick={() => setShowForm(false)}>Cancel</button>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}
