import { Routes, Route } from 'react-router-dom';
import Layout from './components/Layout.jsx';
import Dashboard from './pages/Dashboard.jsx';
import Applications from './pages/Applications.jsx';
import ApplicationDetail from './pages/ApplicationDetail.jsx';
import ResumeStudio from './pages/ResumeStudio.jsx';
import Network from './pages/Network.jsx';
import InterviewPrep from './pages/InterviewPrep.jsx';

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route path="/" element={<Dashboard />} />
        <Route path="/applications" element={<Applications />} />
        <Route path="/applications/:id" element={<ApplicationDetail />} />
        <Route path="/resume" element={<ResumeStudio />} />
        <Route path="/network" element={<Network />} />
        <Route path="/interview" element={<InterviewPrep />} />
      </Route>
    </Routes>
  );
}
