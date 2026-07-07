import { NavLink, Outlet } from 'react-router-dom';
import { isDemoMode, setDemoMode } from '../api.js';

export default function Layout() {
  const demo = isDemoMode();

  function toggleDemo() {
    setDemoMode(!demo);
    // Reload so every page refetches against the other dataset.
    window.location.reload();
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          Job<span>Search</span> Companion
        </div>
        <nav>
          <NavLink to="/" end>Dashboard</NavLink>
          <NavLink to="/applications">Applications</NavLink>
          <NavLink to="/resume">Resume Studio</NavLink>
          <NavLink to="/network">Network</NavLink>
          <NavLink to="/interview">Interview Prep</NavLink>
        </nav>
        <div className="demo-toggle" onClick={toggleDemo} title="Show seeded demo data instead of your real pipeline">
          <div className={'switch' + (demo ? ' on' : '')} />
          <span>Demo Mode {demo ? 'on' : 'off'}</span>
        </div>
      </aside>
      <div className="main">
        {demo && <div className="demo-banner">Demo Mode — showing sample data, your real pipeline is hidden</div>}
        <div className="content">
          <Outlet />
        </div>
      </div>
    </div>
  );
}
