import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api } from '../api.js';
import { StagePill, ErrorBox, fmtDate } from '../components/ui.jsx';

const STAGES = [
  'SAVED', 'APPLIED', 'CALLBACK', 'PHONE_SCREEN', 'TECHNICAL',
  'ONSITE', 'OFFER', 'ACCEPTED', 'REJECTED', 'GHOSTED', 'WITHDRAWN',
];

export default function ApplicationDetail() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [app, setApp] = useState(null);
  const [error, setError] = useState(null);
  const [nextStage, setNextStage] = useState('');
  const [stageNote, setStageNote] = useState('');
  const [notes, setNotes] = useState('');
  const [busy, setBusy] = useState(false);

  async function load() {
    try {
      const a = await api.get(`/applications/${id}`);
      setApp(a);
      setNotes(a.notes || '');
    } catch (e) {
      setError(e);
    }
  }

  useEffect(() => { load(); }, [id]);

  async function moveStage(e) {
    e.preventDefault();
    if (!nextStage) return;
    setBusy(true);
    setError(null);
    try {
      await api.post(`/applications/${id}/stage`, { stage: nextStage, note: stageNote || null });
      setNextStage('');
      setStageNote('');
      await load();
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  }

  async function saveNotes() {
    setBusy(true);
    try {
      await api.put(`/applications/${id}`, { ...app, notes });
      await load();
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  }

  async function remove() {
    if (!window.confirm('Delete this application and its history?')) return;
    try {
      await api.del(`/applications/${id}`);
      navigate('/applications');
    } catch (err) {
      setError(err);
    }
  }

  if (!app) return <ErrorBox error={error} />;

  return (
    <>
      <div className="page-head">
        <div>
          <div className="small"><Link to="/applications">← Applications</Link></div>
          <h1>{app.company} — {app.role}</h1>
          <div className="sub">
            <StagePill stage={app.stage} />{' '}
            {app.source && <>via {app.source} · </>}
            applied {fmtDate(app.appliedDate)}
            {app.firstCallbackAt && <> · first callback {fmtDate(app.firstCallbackAt)}</>}
          </div>
        </div>
        <div className="btn-row">
          <Link className="btn" to={`/resume?applicationId=${app.id}`}>Tailor resume</Link>
          <button className="danger" onClick={remove}>Delete</button>
        </div>
      </div>

      <ErrorBox error={error} />

      <div className="grid cols-2">
        <div>
          <div className="card">
            <h3>Details</h3>
            <table>
              <tbody>
                <tr><td className="muted">Location</td><td>{app.location || '—'}</td></tr>
                <tr><td className="muted">Salary range</td><td>{app.salaryRange || '—'}</td></tr>
                <tr>
                  <td className="muted">Job URL</td>
                  <td>{app.jobUrl ? <a href={app.jobUrl} target="_blank" rel="noreferrer">{app.jobUrl}</a> : '—'}</td>
                </tr>
                <tr><td className="muted">Created</td><td>{fmtDate(app.createdAt)}</td></tr>
              </tbody>
            </table>
          </div>

          <div className="card">
            <h3>Move stage</h3>
            <form onSubmit={moveStage}>
              <div className="form-row">
                <label className="field">New stage
                  <select value={nextStage} onChange={(e) => setNextStage(e.target.value)}>
                    <option value="">Select…</option>
                    {STAGES.filter((s) => s !== app.stage).map((s) => (
                      <option key={s} value={s}>{s.replaceAll('_', ' ')}</option>
                    ))}
                  </select>
                </label>
                <label className="field">Note
                  <input placeholder="e.g. recruiter emailed" value={stageNote} onChange={(e) => setStageNote(e.target.value)} />
                </label>
              </div>
              <button disabled={!nextStage || busy}>Update stage</button>
            </form>
          </div>

          <div className="card">
            <h3>Notes</h3>
            <textarea rows={5} value={notes} onChange={(e) => setNotes(e.target.value)} />
            <div className="btn-row" style={{ marginTop: 10 }}>
              <button className="secondary" onClick={saveNotes} disabled={busy}>Save notes</button>
            </div>
          </div>
        </div>

        <div>
          <div className="card">
            <h3>Stage history</h3>
            {app.stageEvents.length === 0 ? (
              <div className="muted">No history yet.</div>
            ) : (
              <ul className="timeline">
                {[...app.stageEvents].reverse().map((e) => (
                  <li key={e.id}>
                    <div>
                      {e.fromStage ? <><StagePill stage={e.fromStage} /> → </> : null}
                      <StagePill stage={e.toStage} />
                    </div>
                    <div className="small muted">{new Date(e.occurredAt).toLocaleString()}</div>
                    {e.note && <div className="small">{e.note}</div>}
                  </li>
                ))}
              </ul>
            )}
          </div>

          {app.jobDescription && (
            <div className="card">
              <h3>Job description</h3>
              <div className="small" style={{ whiteSpace: 'pre-wrap', maxHeight: 320, overflowY: 'auto' }}>
                {app.jobDescription}
              </div>
            </div>
          )}
        </div>
      </div>
    </>
  );
}
