import { useEffect } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { useCrmStore } from './store/useCrmStore.js';
import Layout from './components/Layout.jsx';
import LoginPage from './pages/LoginPage.jsx';
import DashboardPage from './pages/DashboardPage.jsx';
import InquiriesPage from './pages/InquiriesPage.jsx';
import OrdersPage from './pages/OrdersPage.jsx';
import AccessoriesPage from './pages/AccessoriesPage.jsx';

function ProtectedRoute({ children }) {
  const user = useCrmStore((s) => s.user);
  const authLoading = useCrmStore((s) => s.authLoading);

  if (authLoading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-50 text-sm font-medium text-slate-500">
        Loading Apt Aura Studio CRM...
      </div>
    );
  }

  if (!user) {
    return <Navigate to="/login" replace />;
  }

  return children;
}

export default function App() {
  const initAuth = useCrmStore((s) => s.initAuth);
  const user = useCrmStore((s) => s.user);

  useEffect(() => {
    const cleanup = initAuth();
    return cleanup;
  }, [initAuth]);

  return (
    <BrowserRouter>
      <Routes>
        <Route
          path="/login"
          element={user ? <Navigate to="/" replace /> : <LoginPage />}
        />
        <Route
          path="/"
          element={
            <ProtectedRoute>
              <Layout />
            </ProtectedRoute>
          }
        >
          <Route index element={<DashboardPage />} />
          <Route path="inquiries" element={<InquiriesPage />} />
          <Route path="orders" element={<OrdersPage />} />
          <Route path="accessories" element={<AccessoriesPage />} />
        </Route>
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  );
}
