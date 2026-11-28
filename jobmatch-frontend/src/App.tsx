import Dashboard from './components/dashboard/Dashboard';
import JobMatchPage from './jobmatch/JobMatchPage';

export default function App() {
  const path = window.location.pathname.replace(/\/+$/, '') || '/';
  if (path === '/jobmatch') {
    return <JobMatchPage />;
  }

  return <Dashboard />;
}
