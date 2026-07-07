/** Small shared UI helpers used across pages. */

export function StagePill({ stage }) {
  return <span className={'pill stage-' + stage}>{stage.replaceAll('_', ' ')}</span>;
}

export function ErrorBox({ error }) {
  if (!error) return null;
  return <div className="error-box">{String(error.message || error)}</div>;
}

export function Empty({ children }) {
  return <div className="empty">{children}</div>;
}

export function ConfidenceDots({ value }) {
  return (
    <span className="confidence-dots">
      {[1, 2, 3, 4, 5].map((i) => (
        <span key={i} className={i <= value ? 'on' : ''} />
      ))}
    </span>
  );
}

export function Bar({ label, value, max, display }) {
  const pct = max > 0 ? Math.round((value / max) * 100) : 0;
  return (
    <div className="bar-row">
      <div className="bar-label">{label}</div>
      <div className="bar-track">
        <div className="bar-fill" style={{ width: pct + '%' }} />
      </div>
      <div className="bar-value">{display ?? value}</div>
    </div>
  );
}

export function Modal({ title, onClose, children }) {
  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" onClick={(e) => e.stopPropagation()}>
        <h2>{title}</h2>
        {children}
      </div>
    </div>
  );
}

export function fmtDate(value) {
  if (!value) return '—';
  const d = new Date(value);
  return d.toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' });
}
