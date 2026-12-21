import { useState } from 'react';
import { Aperture, Eye, EyeOff, Lock } from 'lucide-react';
import { useCrmStore } from '../store/useCrmStore.js';
import { isFirebaseConfigured } from '../firebase.js';

export default function LoginPage() {
  const login = useCrmStore((s) => s.login);
  const authError = useCrmStore((s) => s.authError);

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    await login(email, password);
    setSubmitting(false);
  };

  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-slate-50 px-4 py-8">
      <div className="w-full max-w-sm">
        <div className="mb-6 text-center">
          <div className="mx-auto mb-3 flex h-14 w-14 items-center justify-center rounded-2xl bg-brand-600 text-white shadow-md">
            <Aperture className="h-7 w-7" />
          </div>
          <h1 className="text-2xl font-bold text-slate-900">Apt Aura Studio</h1>
          <p className="mt-1 text-sm text-slate-500">
            Sign in to manage inquiries, orders & expenses
          </p>
        </div>

        {!isFirebaseConfigured && (
          <div className="mb-4 rounded-2xl border border-amber-200 bg-amber-50 p-4 text-xs text-amber-800">
            Firebase credentials are not configured yet. Add your{' '}
            <code className="font-mono font-semibold">VITE_FIREBASE_*</code> variables to{' '}
            <code className="font-mono font-semibold">.env</code> and restart the dev server.
          </div>
        )}

        <form onSubmit={handleSubmit} className="card space-y-4 p-5">
          <div>
            <label htmlFor="email" className="mb-1.5 block text-sm font-medium text-slate-700">
              Email
            </label>
            <input
              id="email"
              type="email"
              autoComplete="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="owner@aptaurastudio.com"
              className="input-field"
            />
          </div>

          <div>
            <label
              htmlFor="password"
              className="mb-1.5 block text-sm font-medium text-slate-700"
            >
              Password
            </label>
            <div className="relative">
              <input
                id="password"
                type={showPassword ? 'text' : 'password'}
                autoComplete="current-password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Enter your password"
                className="input-field pr-12"
              />
              <button
                type="button"
                onClick={() => setShowPassword((v) => !v)}
                aria-label={showPassword ? 'Hide password' : 'Show password'}
                className="absolute right-1 top-1/2 flex h-10 w-10 -translate-y-1/2 items-center justify-center rounded-lg text-slate-500 active:bg-slate-100"
              >
                {showPassword ? <EyeOff className="h-5 w-5" /> : <Eye className="h-5 w-5" />}
              </button>
            </div>
          </div>

          {authError && (
            <div className="rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-sm text-red-700">
              {authError}
            </div>
          )}

          <button
            type="submit"
            disabled={submitting || !isFirebaseConfigured}
            className="btn-primary w-full text-base"
          >
            <Lock className="h-4 w-4" />
            {submitting ? 'Signing in...' : 'Sign In'}
          </button>
        </form>
      </div>
    </div>
  );
}
