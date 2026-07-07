import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { ErrorBox, Empty, StagePill, Bar, fmtDate } from '../components/ui.jsx';

const FUNNEL_ORDER = ['APPLIED', 'CALLBACK', 'PHONE_SCREEN', 'TECHNICAL', 'ONSITE', 'OFFER', 'ACCEPTED'];

export default function Dashboard() {
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    api.get('/dashboard').then(setData).catch(setError);
  }, []);

  if (error) return <ErrorBox error={error} />;
  if (!data) return <div className="empty">Loading…</div>;

  const { tracker, outreach, prep, weeklyApplications, upcomingInterviews, recentActivity } = data;
  const funnelMax = Math.max(1, ...FUNNEL_ORDER.map((s) => tracker.funnel[s] || 0), tracker.applied);
  const weekMax = Math.max(1, ...weeklyApplications.map((w) => w.count));

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Dashboard</h1>
          <div className="sub">Your whole search at a glance.</div>
        </div>
        <Link className="btn" to="/applications">Go to applications</Link>
      </div>

      <div className="grid cols-4" style={{ marginBottom: 18 }}>
        <div className="card stat">
          <div className="value">{tracker.applied}</div>
          <div className="label">Applications sent</div>
          <div className="hint">{tracker.activePipeline} active in pipeline</div>
        </div>
        <div className="card stat">
          <div className="value">{tracker.callbackRate}%</div>
          <div className="label">Callback rate</div>
          <div className="hint">
            {tracker.callbacks} callbacks{tracker.avgDaysToCallback != null && ` · ~${tracker.avgDaysToCallback} days to callback`}
          </div>
        </div>
        <div className="card stat">
          <div className="value">{outreach.replyRate}%</div>
          <div className="label">Outreach reply rate</div>
          <div className="hint">{outreach.totalReplied}/{outreach.totalSent} messages replied</div>
        </div>
        <div className="card stat">
          <div className="value">{tracker.offers}</div>
          <div className="label">Offers</div>
          <div className="hint">{tracker.rejections} rejections/ghosted</div>
        </div>
      </div>

      <div className="grid cols-2">
        <div className="card">
          <h3>Pipeline funnel</h3>
          {FUNNEL_ORDER.map((s) => (
            <Bar key={s} label={s.replaceAll('_', ' ')} value={tracker.funnel[s] || 0} max={funnelMax} />
          ))}
        </div>

        <div className="card">
          <h3>Applications per week</h3>
          {weeklyApplications.map((w) => (
            <Bar key={w.weekStart} label={fmtDate(w.weekStart)} value={w.count} max={weekMax} />
          ))}
        </div>

        <div className="card">
          <h3>Callback rate by source</h3>
          {tracker.bySource.length === 0 ? <Empty>No applications yet.</Empty> : (
            <div className="table-wrap">
              <table>
                <thead><tr><th>Source</th><th>Applied</th><th>Callbacks</th><th>Rate</th></tr></thead>
                <tbody>
                  {tracker.bySource.map((s) => (
                    <tr key={s.source}>
                      <td>{s.source}</td>
                      <td>{s.applied}</td>
                      <td>{s.callbacks}</td>
                      <td><span className={'pill ' + (s.callbackRate >= 30 ? 'ok' : s.callbackRate >= 10 ? 'warn' : 'bad')}>{s.callbackRate}%</span></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>

        <div className="card">
          <h3>Reply rate by template</h3>
          {outreach.byTemplate.length === 0 ? <Empty>No outreach logged yet.</Empty> : (
            outreach.byTemplate.map((t) => (
              <Bar key={t.templateName} label={t.templateName} value={t.replyRate} max={100}
                   display={`${t.replyRate}% (${t.replied}/${t.sent})`} />
            ))
          )}
          <div className="small muted" style={{ marginTop: 8 }}>
            <Link to="/network">Manage templates →</Link>
          </div>
        </div>

        <div className="card">
          <h3>In the interview loop</h3>
          {upcomingInterviews.length === 0 ? <Empty>Nothing in the loop right now.</Empty> : (
            <table>
              <tbody>
                {upcomingInterviews.map((p) => (
                  <tr key={p.applicationId}>
                    <td><Link to={`/applications/${p.applicationId}`}><strong>{p.company}</strong></Link>
                      <div className="small muted">{p.role}</div>
                    </td>
                    <td style={{ textAlign: 'right' }}><StagePill stage={p.stage} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          <div className="small muted" style={{ marginTop: 8 }}>
            Prep status: {prep.totalQuestions} questions · {prep.neverPracticed} never practiced
            {prep.avgConfidence != null && ` · avg confidence ${prep.avgConfidence}/5`}{' '}
            <Link to="/interview">Practice →</Link>
          </div>
        </div>

        <div className="card">
          <h3>Recent activity</h3>
          {recentActivity.length === 0 ? <Empty>No activity yet.</Empty> : (
            <ul className="timeline">
              {recentActivity.map((a, i) => (
                <li key={i}>
                  <div>
                    <Link to={`/applications/${a.applicationId}`}><strong>{a.company}</strong></Link>{' '}
                    {a.fromStage ? <><StagePill stage={a.fromStage} /> → </> : null}
                    <StagePill stage={a.toStage} />
                  </div>
                  <div className="small muted">{new Date(a.occurredAt).toLocaleString()}</div>
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>
    </>
  );
}
