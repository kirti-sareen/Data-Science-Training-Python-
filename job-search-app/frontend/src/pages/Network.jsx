import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { ErrorBox, Empty, Modal, Bar, fmtDate } from '../components/ui.jsx';

const EMPTY_CONTACT = { name: '', company: '', role: '', email: '', linkedinUrl: '', relationship: '', notes: '' };
const EMPTY_TEMPLATE = { name: '', channel: 'EMAIL', subject: '', body: '' };

function renderTemplate(body, contact) {
  return (body || '')
    .replaceAll('{{name}}', contact?.name || '{{name}}')
    .replaceAll('{{company}}', contact?.company || '{{company}}')
    .replaceAll('{{role}}', contact?.role || '{{role}}');
}

export default function Network() {
  const [tab, setTab] = useState('contacts');
  const [contacts, setContacts] = useState([]);
  const [templates, setTemplates] = useState([]);
  const [log, setLog] = useState([]);
  const [metrics, setMetrics] = useState(null);
  const [applications, setApplications] = useState([]);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  const [editContact, setEditContact] = useState(null);
  const [editTemplate, setEditTemplate] = useState(null);
  const [compose, setCompose] = useState(null); // { contact, templateId, applicationId, notes }

  async function load() {
    try {
      const [c, t, o, m, a] = await Promise.all([
        api.get('/contacts'), api.get('/templates'), api.get('/outreach'),
        api.get('/outreach/metrics'), api.get('/applications'),
      ]);
      setContacts(c); setTemplates(t); setLog(o); setMetrics(m); setApplications(a);
    } catch (e) {
      setError(e);
    }
  }

  useEffect(() => { load(); }, []);

  async function saveContact(e) {
    e.preventDefault();
    setBusy(true); setError(null);
    try {
      if (editContact.id) await api.put(`/contacts/${editContact.id}`, editContact);
      else await api.post('/contacts', editContact);
      setEditContact(null);
      await load();
    } catch (err) { setError(err); } finally { setBusy(false); }
  }

  async function saveTemplate(e) {
    e.preventDefault();
    setBusy(true); setError(null);
    try {
      if (editTemplate.id) await api.put(`/templates/${editTemplate.id}`, editTemplate);
      else await api.post('/templates', editTemplate);
      setEditTemplate(null);
      await load();
    } catch (err) { setError(err); } finally { setBusy(false); }
  }

  async function submitOutreach(e) {
    e.preventDefault();
    setBusy(true); setError(null);
    try {
      await api.post('/outreach', {
        contactId: compose.contact.id,
        templateId: compose.templateId ? Number(compose.templateId) : null,
        applicationId: compose.applicationId ? Number(compose.applicationId) : null,
        channel: compose.channel || null,
        notes: compose.notes || null,
      });
      setCompose(null);
      await load();
      setTab('log');
    } catch (err) { setError(err); } finally { setBusy(false); }
  }

  async function markReplied(id) {
    try {
      await api.post(`/outreach/${id}/reply`);
      await load();
    } catch (e) { setError(e); }
  }

  async function removeContact(c) {
    if (!window.confirm(`Delete ${c.name} and their outreach history?`)) return;
    try { await api.del(`/contacts/${c.id}`); await load(); } catch (e) { setError(e); }
  }

  async function removeTemplate(t) {
    if (!window.confirm(`Delete template "${t.name}"? Past reply-rate history is kept.`)) return;
    try { await api.del(`/templates/${t.id}`); await load(); } catch (e) { setError(e); }
  }

  const selectedTemplate = compose?.templateId
    ? templates.find((t) => t.id === Number(compose.templateId))
    : null;

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Network</h1>
          <div className="sub">Contacts, reusable outreach templates, and which templates actually get replies.</div>
        </div>
        <div className="btn-row">
          <button className="secondary" onClick={() => setEditTemplate({ ...EMPTY_TEMPLATE })}>+ Template</button>
          <button onClick={() => setEditContact({ ...EMPTY_CONTACT })}>+ Contact</button>
        </div>
      </div>

      <ErrorBox error={error} />

      {metrics && (
        <div className="grid cols-3" style={{ marginBottom: 18 }}>
          <div className="card stat">
            <div className="value">{metrics.totalSent}</div>
            <div className="label">Messages sent</div>
          </div>
          <div className="card stat">
            <div className="value">{metrics.totalReplied}</div>
            <div className="label">Replies</div>
          </div>
          <div className="card stat">
            <div className="value">{metrics.replyRate}%</div>
            <div className="label">Overall reply rate</div>
          </div>
        </div>
      )}

      <div className="tabs">
        <button className={tab === 'contacts' ? 'active' : ''} onClick={() => setTab('contacts')}>Contacts ({contacts.length})</button>
        <button className={tab === 'templates' ? 'active' : ''} onClick={() => setTab('templates')}>Templates ({templates.length})</button>
        <button className={tab === 'log' ? 'active' : ''} onClick={() => setTab('log')}>Outreach log ({log.length})</button>
      </div>

      {tab === 'contacts' && (
        <div className="card">
          {contacts.length === 0 ? <Empty>No contacts yet.</Empty> : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr><th>Name</th><th>Company</th><th>Relationship</th><th>Outreach</th><th></th></tr>
                </thead>
                <tbody>
                  {contacts.map((c) => (
                    <tr key={c.id}>
                      <td>
                        <strong>{c.name}</strong>
                        <div className="small muted">{c.role || ''}{c.email ? ` · ${c.email}` : ''}</div>
                      </td>
                      <td>{c.company || '—'}</td>
                      <td>{c.relationship || '—'}</td>
                      <td className="small">
                        {c.outreachCount > 0 ? `${c.replyCount}/${c.outreachCount} replied` : '—'}
                      </td>
                      <td style={{ textAlign: 'right', whiteSpace: 'nowrap' }}>
                        <span className="btn-row" style={{ justifyContent: 'flex-end' }}>
                          <button className="small" onClick={() => setCompose({ contact: c, templateId: '', applicationId: '', channel: 'EMAIL', notes: '' })}>Log outreach</button>
                          <button className="secondary small" onClick={() => setEditContact({ ...c })}>Edit</button>
                          <button className="danger small" onClick={() => removeContact(c)}>Delete</button>
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {tab === 'templates' && (
        <>
          {metrics && metrics.byTemplate.length > 0 && (
            <div className="card">
              <h3>Reply rate by template</h3>
              {metrics.byTemplate.map((t) => (
                <Bar key={t.templateName} label={t.templateName} value={t.replyRate} max={100}
                     display={`${t.replyRate}% (${t.replied}/${t.sent})`} />
              ))}
            </div>
          )}
          <div className="card">
            {templates.length === 0 ? <Empty>No templates yet. Create one to track which messaging works.</Empty> : (
              templates.map((t) => (
                <div key={t.id} className="suggestion-card">
                  <div className="btn-row" style={{ justifyContent: 'space-between' }}>
                    <div>
                      <strong>{t.name}</strong> <span className="pill">{t.channel}</span>
                      {t.subject && <div className="small muted">Subject: {t.subject}</div>}
                    </div>
                    <span className="btn-row">
                      <button className="secondary small" onClick={() => setEditTemplate({ ...t })}>Edit</button>
                      <button className="danger small" onClick={() => removeTemplate(t)}>Delete</button>
                    </span>
                  </div>
                  <div className="small" style={{ whiteSpace: 'pre-wrap', marginTop: 8 }}>{t.body}</div>
                </div>
              ))
            )}
          </div>
        </>
      )}

      {tab === 'log' && (
        <div className="card">
          {log.length === 0 ? <Empty>No outreach logged yet.</Empty> : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr><th>Contact</th><th>Template</th><th>Channel</th><th>Sent</th><th>Reply</th><th></th></tr>
                </thead>
                <tbody>
                  {log.map((o) => (
                    <tr key={o.id}>
                      <td><strong>{o.contactName}</strong>{o.contactCompany && <span className="muted small"> · {o.contactCompany}</span>}</td>
                      <td>{o.templateName || '—'}</td>
                      <td><span className="pill">{o.channel}</span></td>
                      <td>{fmtDate(o.sentAt)}</td>
                      <td>
                        {o.repliedAt
                          ? <span className="pill ok">Replied {fmtDate(o.repliedAt)}</span>
                          : <span className="pill warn">Waiting</span>}
                      </td>
                      <td style={{ textAlign: 'right' }}>
                        {!o.repliedAt && (
                          <button className="secondary small" onClick={() => markReplied(o.id)}>Mark replied</button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {editContact && (
        <Modal title={editContact.id ? 'Edit contact' : 'New contact'} onClose={() => setEditContact(null)}>
          <form onSubmit={saveContact}>
            <div className="form-row">
              <label className="field">Name *
                <input required value={editContact.name} onChange={(e) => setEditContact({ ...editContact, name: e.target.value })} />
              </label>
              <label className="field">Company
                <input value={editContact.company || ''} onChange={(e) => setEditContact({ ...editContact, company: e.target.value })} />
              </label>
            </div>
            <div className="form-row">
              <label className="field">Role
                <input value={editContact.role || ''} onChange={(e) => setEditContact({ ...editContact, role: e.target.value })} />
              </label>
              <label className="field">Relationship
                <input placeholder="Recruiter, alum, referral…" value={editContact.relationship || ''} onChange={(e) => setEditContact({ ...editContact, relationship: e.target.value })} />
              </label>
            </div>
            <div className="form-row">
              <label className="field">Email
                <input type="email" value={editContact.email || ''} onChange={(e) => setEditContact({ ...editContact, email: e.target.value })} />
              </label>
              <label className="field">LinkedIn URL
                <input value={editContact.linkedinUrl || ''} onChange={(e) => setEditContact({ ...editContact, linkedinUrl: e.target.value })} />
              </label>
            </div>
            <label className="field">Notes
              <textarea rows={2} value={editContact.notes || ''} onChange={(e) => setEditContact({ ...editContact, notes: e.target.value })} />
            </label>
            <div className="btn-row">
              <button type="submit" disabled={busy}>Save</button>
              <button type="button" className="secondary" onClick={() => setEditContact(null)}>Cancel</button>
            </div>
          </form>
        </Modal>
      )}

      {editTemplate && (
        <Modal title={editTemplate.id ? 'Edit template' : 'New template'} onClose={() => setEditTemplate(null)}>
          <form onSubmit={saveTemplate}>
            <div className="form-row">
              <label className="field">Name *
                <input required value={editTemplate.name} onChange={(e) => setEditTemplate({ ...editTemplate, name: e.target.value })} />
              </label>
              <label className="field">Channel
                <select value={editTemplate.channel} onChange={(e) => setEditTemplate({ ...editTemplate, channel: e.target.value })}>
                  <option value="EMAIL">Email</option>
                  <option value="LINKEDIN">LinkedIn</option>
                  <option value="OTHER">Other</option>
                </select>
              </label>
            </div>
            <label className="field">Subject <span className="muted">(email only)</span>
              <input value={editTemplate.subject || ''} onChange={(e) => setEditTemplate({ ...editTemplate, subject: e.target.value })} />
            </label>
            <label className="field">Body * <span className="muted">— placeholders: {'{{name}} {{company}} {{role}}'}</span>
              <textarea rows={8} required value={editTemplate.body} onChange={(e) => setEditTemplate({ ...editTemplate, body: e.target.value })} />
            </label>
            <div className="btn-row">
              <button type="submit" disabled={busy}>Save</button>
              <button type="button" className="secondary" onClick={() => setEditTemplate(null)}>Cancel</button>
            </div>
          </form>
        </Modal>
      )}

      {compose && (
        <Modal title={`Log outreach to ${compose.contact.name}`} onClose={() => setCompose(null)}>
          <form onSubmit={submitOutreach}>
            <div className="form-row">
              <label className="field">Template
                <select value={compose.templateId} onChange={(e) => setCompose({ ...compose, templateId: e.target.value })}>
                  <option value="">No template</option>
                  {templates.map((t) => <option key={t.id} value={t.id}>{t.name}</option>)}
                </select>
              </label>
              <label className="field">Related application
                <select value={compose.applicationId} onChange={(e) => setCompose({ ...compose, applicationId: e.target.value })}>
                  <option value="">None</option>
                  {applications.map((a) => <option key={a.id} value={a.id}>{a.company} — {a.role}</option>)}
                </select>
              </label>
            </div>
            {!compose.templateId && (
              <label className="field">Channel
                <select value={compose.channel} onChange={(e) => setCompose({ ...compose, channel: e.target.value })}>
                  <option value="EMAIL">Email</option>
                  <option value="LINKEDIN">LinkedIn</option>
                  <option value="OTHER">Other</option>
                </select>
              </label>
            )}
            {selectedTemplate && (
              <div className="card" style={{ background: '#fafbff' }}>
                <div className="small muted" style={{ marginBottom: 6 }}>Message preview (placeholders filled) — copy &amp; send from your email/LinkedIn:</div>
                {selectedTemplate.subject && <div className="small"><strong>Subject:</strong> {renderTemplate(selectedTemplate.subject, compose.contact)}</div>}
                <div className="small" style={{ whiteSpace: 'pre-wrap', marginTop: 6 }}>
                  {renderTemplate(selectedTemplate.body, compose.contact)}
                </div>
                <div className="btn-row" style={{ marginTop: 8 }}>
                  <button type="button" className="secondary small"
                          onClick={() => navigator.clipboard.writeText(renderTemplate(selectedTemplate.body, compose.contact))}>
                    Copy message
                  </button>
                </div>
              </div>
            )}
            <label className="field">Notes
              <textarea rows={2} value={compose.notes} onChange={(e) => setCompose({ ...compose, notes: e.target.value })} />
            </label>
            <div className="btn-row">
              <button type="submit" disabled={busy}>Log as sent</button>
              <button type="button" className="secondary" onClick={() => setCompose(null)}>Cancel</button>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}
