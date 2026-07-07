import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api, downloadFile } from '../api.js';
import { ErrorBox, Empty, Modal } from '../components/ui.jsx';

export default function ResumeStudio() {
  const [params] = useSearchParams();
  const [resumes, setResumes] = useState([]);
  const [applications, setApplications] = useState([]);
  const [sessions, setSessions] = useState([]);
  const [session, setSession] = useState(null);
  const [preview, setPreview] = useState(null);
  const [error, setError] = useState(null);
  const [editing, setEditing] = useState(null); // resume being edited/created
  const [busy, setBusy] = useState(false);

  const [resumeId, setResumeId] = useState('');
  const [applicationId, setApplicationId] = useState(params.get('applicationId') || '');
  const [jobDescription, setJobDescription] = useState('');

  async function load() {
    try {
      const [r, a, s] = await Promise.all([
        api.get('/resumes'),
        api.get('/applications'),
        api.get('/tailoring'),
      ]);
      setResumes(r);
      setApplications(a);
      setSessions(s);
      if (r.length && !resumeId) setResumeId(String(r[0].id));
    } catch (e) {
      setError(e);
    }
  }

  useEffect(() => { load(); }, []);

  async function openSession(id) {
    try {
      const s = await api.get(`/tailoring/${id}`);
      setSession(s);
      setPreview(await api.get(`/tailoring/${id}/preview`));
    } catch (e) {
      setError(e);
    }
  }

  async function startSession(e) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const s = await api.post('/tailoring', {
        resumeId: Number(resumeId),
        applicationId: applicationId ? Number(applicationId) : null,
        jobDescription: jobDescription || null,
      });
      setJobDescription('');
      await load();
      setSession(s);
      setPreview(await api.get(`/tailoring/${s.id}/preview`));
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  }

  async function decide(suggestionId, action) {
    try {
      const s = await api.post(`/tailoring/${session.id}/suggestions/${suggestionId}/${action}`);
      setSession(s);
      setPreview(await api.get(`/tailoring/${s.id}/preview`));
    } catch (e) {
      setError(e);
    }
  }

  async function saveResume(e) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      if (editing.id) {
        await api.put(`/resumes/${editing.id}`, { name: editing.name, content: editing.content });
      } else {
        await api.post('/resumes', { name: editing.name, content: editing.content });
      }
      setEditing(null);
      await load();
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Resume Studio</h1>
          <div className="sub">Tailor a base resume to a job description — review each AI suggestion, then export .docx.</div>
        </div>
        <button onClick={() => setEditing({ name: '', content: '' })}>+ New base resume</button>
      </div>

      <ErrorBox error={error} />

      <div className="grid cols-2">
        <div className="card">
          <h3>Base resumes</h3>
          {resumes.length === 0 ? (
            <Empty>Add your base resume to get started.</Empty>
          ) : (
            <table>
              <tbody>
                {resumes.map((r) => (
                  <tr key={r.id}>
                    <td><strong>{r.name}</strong></td>
                    <td className="muted small">{r.content.length.toLocaleString()} chars</td>
                    <td style={{ textAlign: 'right' }}>
                      <button className="secondary small" onClick={() => setEditing({ ...r })}>Edit</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>

        <div className="card">
          <h3>Start a tailoring session</h3>
          <form onSubmit={startSession}>
            <div className="form-row">
              <label className="field">Base resume
                <select value={resumeId} onChange={(e) => setResumeId(e.target.value)} required>
                  <option value="">Select…</option>
                  {resumes.map((r) => <option key={r.id} value={r.id}>{r.name}</option>)}
                </select>
              </label>
              <label className="field">Application <span className="muted">(optional)</span>
                <select value={applicationId} onChange={(e) => setApplicationId(e.target.value)}>
                  <option value="">None — paste a JD</option>
                  {applications.map((a) => (
                    <option key={a.id} value={a.id}>{a.company} — {a.role}</option>
                  ))}
                </select>
              </label>
            </div>
            <label className="field">Job description <span className="muted">(defaults to the application's saved JD)</span>
              <textarea rows={4} value={jobDescription} onChange={(e) => setJobDescription(e.target.value)} />
            </label>
            <button disabled={busy || !resumeId}>{busy ? 'Generating suggestions…' : 'Generate suggestions'}</button>
          </form>

          {sessions.length > 0 && (
            <>
              <h3 style={{ marginTop: 20 }}>Past sessions</h3>
              <table>
                <tbody>
                  {sessions.map((s) => (
                    <tr key={s.id} className="clickable" onClick={() => openSession(s.id)}>
                      <td>
                        <strong>{s.applicationLabel || s.resumeName}</strong>
                        <div className="small muted">
                          {new Date(s.createdAt).toLocaleString()} · {s.suggestions.length} suggestions · {s.engine === 'ANTHROPIC' ? 'AI engine' : 'offline engine'}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </>
          )}
        </div>
      </div>

      {session && (
        <div className="card">
          <div className="page-head" style={{ marginBottom: 10 }}>
            <div>
              <h3 style={{ margin: 0 }}>
                Session: {session.applicationLabel || session.resumeName}
                {' '}<span className="pill">{session.engine === 'ANTHROPIC' ? 'AI engine' : 'offline engine'}</span>
              </h3>
              {preview && (
                <div className="sub">
                  {preview.accepted} accepted · {preview.rejected} rejected · {preview.pending} pending
                </div>
              )}
            </div>
            <div className="btn-row">
              <button
                className="success"
                onClick={() => downloadFile(`/tailoring/${session.id}/export.docx`, 'tailored_resume.docx')}
              >
                Export .docx
              </button>
              <button className="secondary" onClick={() => { setSession(null); setPreview(null); }}>Close</button>
            </div>
          </div>

          {session.suggestions.length === 0 && (
            <Empty>No suggestions were generated — the resume may already match this JD well.</Empty>
          )}

          {session.suggestions.map((s) => (
            <div key={s.id} className={'suggestion-card ' + s.status.toLowerCase()}>
              <div className="btn-row" style={{ justifyContent: 'space-between', marginBottom: 10 }}>
                <div>
                  <span className="pill">{s.section || 'Edit'}</span>{' '}
                  {s.status === 'ACCEPTED' && <span className="pill ok">Accepted</span>}
                  {s.status === 'REJECTED' && <span className="pill bad">Rejected</span>}
                </div>
                <div className="btn-row">
                  <button className="success small" disabled={s.status === 'ACCEPTED'} onClick={() => decide(s.id, 'accept')}>
                    Accept
                  </button>
                  <button className="danger small" disabled={s.status === 'REJECTED'} onClick={() => decide(s.id, 'reject')}>
                    Reject
                  </button>
                </div>
              </div>
              <div className="diff-grid">
                <div className="diff-pane original">
                  <div className="pane-label">Original</div>
                  {s.originalText}
                </div>
                <div className="diff-pane suggested">
                  <div className="pane-label">Suggested</div>
                  {s.suggestedText}
                </div>
              </div>
              {s.rationale && <div className="small muted" style={{ marginTop: 8 }}>{s.rationale}</div>}
            </div>
          ))}

          {preview && (
            <div className="card" style={{ marginTop: 6 }}>
              <h3>Tailored preview</h3>
              <div className="small" style={{ whiteSpace: 'pre-wrap', maxHeight: 380, overflowY: 'auto' }}>
                {preview.content}
              </div>
            </div>
          )}
        </div>
      )}

      {editing && (
        <Modal title={editing.id ? 'Edit resume' : 'New base resume'} onClose={() => setEditing(null)}>
          <form onSubmit={saveResume}>
            <label className="field">Name *
              <input required value={editing.name} onChange={(e) => setEditing({ ...editing, name: e.target.value })} />
            </label>
            <label className="field">Content * <span className="muted">(plain text; ALL-CAPS lines become section headings, "-" lines become bullets in the .docx)</span>
              <textarea
                rows={16}
                required
                value={editing.content}
                onChange={(e) => setEditing({ ...editing, content: e.target.value })}
                style={{ fontFamily: 'ui-monospace, monospace', fontSize: 12.5 }}
              />
            </label>
            <div className="btn-row">
              <button type="submit" disabled={busy}>{busy ? 'Saving…' : 'Save'}</button>
              <button type="button" className="secondary" onClick={() => setEditing(null)}>Cancel</button>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}
