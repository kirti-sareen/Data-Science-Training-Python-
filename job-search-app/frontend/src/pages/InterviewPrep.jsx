import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { ErrorBox, Empty, Modal, ConfidenceDots, fmtDate } from '../components/ui.jsx';

const CATEGORIES = ['BEHAVIORAL', 'TECHNICAL', 'SYSTEM_DESIGN', 'COMPANY', 'OTHER'];
const EMPTY_Q = { category: 'BEHAVIORAL', question: '', answerNotes: '', applicationId: '', tags: '' };

export default function InterviewPrep() {
  const [queue, setQueue] = useState([]);
  const [all, setAll] = useState([]);
  const [stats, setStats] = useState(null);
  const [applications, setApplications] = useState([]);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const [filter, setFilter] = useState('ALL');

  const [editing, setEditing] = useState(null);
  const [practicing, setPracticing] = useState(null); // question being practiced
  const [showAnswer, setShowAnswer] = useState(false);
  const [rating, setRating] = useState(0);
  const [reflection, setReflection] = useState('');
  const [detail, setDetail] = useState(null); // question with reflections

  async function load() {
    try {
      const [q, a, s, apps] = await Promise.all([
        api.get('/questions/queue?limit=5'),
        api.get('/questions'),
        api.get('/questions/stats'),
        api.get('/applications'),
      ]);
      setQueue(q); setAll(a); setStats(s); setApplications(apps);
    } catch (e) {
      setError(e);
    }
  }

  useEffect(() => { load(); }, []);

  function startPractice(q) {
    setPracticing(q);
    setShowAnswer(false);
    setRating(0);
    setReflection('');
  }

  async function submitPractice(e) {
    e.preventDefault();
    if (!rating) return;
    setBusy(true); setError(null);
    try {
      await api.post(`/questions/${practicing.id}/practice`, { selfRating: rating, reflection: reflection || null });
      setPracticing(null);
      await load();
    } catch (err) { setError(err); } finally { setBusy(false); }
  }

  async function saveQuestion(e) {
    e.preventDefault();
    setBusy(true); setError(null);
    try {
      const body = { ...editing, applicationId: editing.applicationId ? Number(editing.applicationId) : null };
      if (editing.id) await api.put(`/questions/${editing.id}`, body);
      else await api.post('/questions', body);
      setEditing(null);
      await load();
    } catch (err) { setError(err); } finally { setBusy(false); }
  }

  async function removeQuestion(q) {
    if (!window.confirm('Delete this question and its practice history?')) return;
    try { await api.del(`/questions/${q.id}`); await load(); } catch (e) { setError(e); }
  }

  async function openDetail(q) {
    try { setDetail(await api.get(`/questions/${q.id}`)); } catch (e) { setError(e); }
  }

  const visible = filter === 'ALL' ? all : all.filter((q) => q.category === filter);
  const appLabel = (id) => {
    const a = applications.find((x) => x.id === id);
    return a ? `${a.company} — ${a.role}` : null;
  };

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Interview Prep</h1>
          <div className="sub">A question bank with a practice queue — weakest and stalest answers come up first.</div>
        </div>
        <button onClick={() => setEditing({ ...EMPTY_Q })}>+ Add question</button>
      </div>

      <ErrorBox error={error} />

      {stats && (
        <div className="grid cols-4" style={{ marginBottom: 18 }}>
          <div className="card stat">
            <div className="value">{stats.totalQuestions}</div>
            <div className="label">Questions</div>
          </div>
          <div className="card stat">
            <div className="value">{stats.neverPracticed}</div>
            <div className="label">Never practiced</div>
          </div>
          <div className="card stat">
            <div className="value">{stats.avgConfidence ?? '—'}</div>
            <div className="label">Avg confidence</div>
          </div>
          <div className="card stat">
            <div className="value">{stats.sessionsLast7Days}</div>
            <div className="label">Practice runs, last 7 days</div>
          </div>
        </div>
      )}

      <div className="card">
        <h3>Practice queue</h3>
        {queue.length === 0 ? <Empty>Add questions to build your queue.</Empty> : (
          <div className="table-wrap">
            <table>
              <tbody>
                {queue.map((q) => (
                  <tr key={q.id}>
                    <td style={{ width: 110 }}><span className="pill">{q.category.replaceAll('_', ' ')}</span></td>
                    <td>
                      <strong>{q.question}</strong>
                      <div className="small muted">
                        {q.timesPracticed > 0
                          ? `practiced ${q.timesPracticed}× · last ${fmtDate(q.lastPracticedAt)}`
                          : 'never practiced'}
                      </div>
                    </td>
                    <td style={{ width: 90 }}><ConfidenceDots value={q.confidence} /></td>
                    <td style={{ width: 130, textAlign: 'right' }}>
                      <button className="small" onClick={() => startPractice(q)}>Practice now</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <div className="card">
        <div className="btn-row" style={{ marginBottom: 12, justifyContent: 'space-between' }}>
          <h3 style={{ margin: 0 }}>Question bank</h3>
          <select style={{ width: 200, marginTop: 0 }} value={filter} onChange={(e) => setFilter(e.target.value)}>
            <option value="ALL">All categories</option>
            {CATEGORIES.map((c) => <option key={c} value={c}>{c.replaceAll('_', ' ')}</option>)}
          </select>
        </div>
        {visible.length === 0 ? <Empty>No questions in this category.</Empty> : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Question</th><th>Category</th><th>Confidence</th><th>Practiced</th><th></th></tr>
              </thead>
              <tbody>
                {visible.map((q) => (
                  <tr key={q.id}>
                    <td>
                      <a href="#" onClick={(e) => { e.preventDefault(); openDetail(q); }}><strong>{q.question}</strong></a>
                      {q.applicationId && appLabel(q.applicationId) && (
                        <div className="small muted">for {appLabel(q.applicationId)}</div>
                      )}
                      {q.tags && <div className="small muted">{q.tags}</div>}
                    </td>
                    <td><span className="pill">{q.category.replaceAll('_', ' ')}</span></td>
                    <td><ConfidenceDots value={q.confidence} /></td>
                    <td className="small">{q.timesPracticed > 0 ? `${q.timesPracticed}× · ${fmtDate(q.lastPracticedAt)}` : '—'}</td>
                    <td style={{ textAlign: 'right', whiteSpace: 'nowrap' }}>
                      <span className="btn-row" style={{ justifyContent: 'flex-end' }}>
                        <button className="small" onClick={() => startPractice(q)}>Practice</button>
                        <button className="secondary small" onClick={() => setEditing({ ...q, applicationId: q.applicationId || '' })}>Edit</button>
                        <button className="danger small" onClick={() => removeQuestion(q)}>Delete</button>
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {practicing && (
        <Modal title="Practice session" onClose={() => setPracticing(null)}>
          <p><span className="pill">{practicing.category.replaceAll('_', ' ')}</span></p>
          <p style={{ fontSize: 16, fontWeight: 600 }}>{practicing.question}</p>
          <p className="muted small">Answer out loud (or in writing) before revealing your prepared notes.</p>
          {!showAnswer ? (
            <button className="secondary" onClick={() => setShowAnswer(true)}>Reveal my notes</button>
          ) : (
            <div className="card" style={{ background: '#fafbff' }}>
              <div className="small" style={{ whiteSpace: 'pre-wrap' }}>
                {practicing.answerNotes || <span className="muted">No prepared notes yet — add some when you finish.</span>}
              </div>
            </div>
          )}
          <form onSubmit={submitPractice} style={{ marginTop: 16 }}>
            <label className="field">How did it go? (1 = rough, 5 = nailed it)
              <div className="btn-row" style={{ marginTop: 6 }}>
                {[1, 2, 3, 4, 5].map((n) => (
                  <button type="button" key={n}
                          className={rating === n ? '' : 'secondary'}
                          onClick={() => setRating(n)}>{n}</button>
                ))}
              </div>
            </label>
            <label className="field">Reflection <span className="muted">(what to improve next time)</span>
              <textarea rows={3} value={reflection} onChange={(e) => setReflection(e.target.value)} />
            </label>
            <div className="btn-row">
              <button type="submit" disabled={!rating || busy}>Save practice run</button>
              <button type="button" className="secondary" onClick={() => setPracticing(null)}>Cancel</button>
            </div>
          </form>
        </Modal>
      )}

      {editing && (
        <Modal title={editing.id ? 'Edit question' : 'Add question'} onClose={() => setEditing(null)}>
          <form onSubmit={saveQuestion}>
            <div className="form-row">
              <label className="field">Category
                <select value={editing.category} onChange={(e) => setEditing({ ...editing, category: e.target.value })}>
                  {CATEGORIES.map((c) => <option key={c} value={c}>{c.replaceAll('_', ' ')}</option>)}
                </select>
              </label>
              <label className="field">Related application
                <select value={editing.applicationId} onChange={(e) => setEditing({ ...editing, applicationId: e.target.value })}>
                  <option value="">None</option>
                  {applications.map((a) => <option key={a.id} value={a.id}>{a.company} — {a.role}</option>)}
                </select>
              </label>
            </div>
            <label className="field">Question *
              <textarea rows={2} required value={editing.question} onChange={(e) => setEditing({ ...editing, question: e.target.value })} />
            </label>
            <label className="field">Answer notes <span className="muted">(STAR: Situation, Task, Action, Result)</span>
              <textarea rows={6} value={editing.answerNotes || ''} onChange={(e) => setEditing({ ...editing, answerNotes: e.target.value })} />
            </label>
            <label className="field">Tags
              <input placeholder="leadership, conflict, java…" value={editing.tags || ''} onChange={(e) => setEditing({ ...editing, tags: e.target.value })} />
            </label>
            <div className="btn-row">
              <button type="submit" disabled={busy}>Save</button>
              <button type="button" className="secondary" onClick={() => setEditing(null)}>Cancel</button>
            </div>
          </form>
        </Modal>
      )}

      {detail && (
        <Modal title="Question detail" onClose={() => setDetail(null)}>
          <p><span className="pill">{detail.category.replaceAll('_', ' ')}</span> <ConfidenceDots value={detail.confidence} /></p>
          <p style={{ fontSize: 15.5, fontWeight: 600 }}>{detail.question}</p>
          {detail.answerNotes && (
            <div className="card" style={{ background: '#fafbff' }}>
              <div className="small" style={{ whiteSpace: 'pre-wrap' }}>{detail.answerNotes}</div>
            </div>
          )}
          <h3>Reflections ({detail.practiceLogs.length})</h3>
          {detail.practiceLogs.length === 0 ? (
            <p className="muted small">No practice runs yet.</p>
          ) : (
            <ul className="timeline">
              {detail.practiceLogs.map((l) => (
                <li key={l.id}>
                  <div><ConfidenceDots value={l.selfRating} /> <span className="small muted">{new Date(l.practicedAt).toLocaleString()}</span></div>
                  {l.reflection && <div className="small">{l.reflection}</div>}
                </li>
              ))}
            </ul>
          )}
        </Modal>
      )}
    </>
  );
}
