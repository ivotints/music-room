import { useState } from 'react';
import { authApi, setTokens } from '../api';

interface AuthViewProps {
  onAuthenticated: () => void;
}

export function AuthView({ onAuthenticated }: AuthViewProps) {
  const [mode, setMode] = useState<'login' | 'register' | 'verify'>('login');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [displayName, setDisplayName] = useState('');
  const [token, setToken] = useState('');
  const [error, setError] = useState('');
  const [info, setInfo] = useState('');
  const [loading, setLoading] = useState(false);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError('');
    setInfo('');
    setLoading(true);
    try {
      if (mode === 'login') {
        const res = await authApi.login(email.trim(), password);
        setTokens(res.accessToken, res.refreshToken);
        onAuthenticated();
      } else if (mode === 'register') {
        await authApi.register(email.trim(), password, displayName.trim());
        setInfo('Account created! Check Mailpit (port 8025) for your verification token.');
        setMode('verify');
      } else {
        await authApi.verifyEmail(token.trim());
        setInfo('Email verified! You can now sign in.');
        setMode('login');
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Request failed');
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center p-4 bg-slate-950">
      <div className="w-full max-w-md rounded-2xl bg-slate-900 border border-slate-800 p-6 shadow-xl space-y-5">
        <div>
          <h1 className="text-2xl font-bold text-white">Music Room</h1>
          <p className="text-sm text-slate-400">Collaborative music web client</p>
        </div>

        <div className="flex gap-2">
          {(['login', 'register', 'verify'] as const).map((tab) => (
            <button
              key={tab}
              type="button"
              onClick={() => {
                setMode(tab);
                setError('');
              }}
              className={`flex-1 py-2 rounded-lg text-sm font-medium capitalize transition ${
                mode === tab
                  ? 'bg-indigo-600 text-white'
                  : 'bg-slate-800 text-slate-300 hover:bg-slate-700'
              }`}
            >
              {tab}
            </button>
          ))}
        </div>

        {error && (
          <div className="rounded-lg bg-rose-950/70 border border-rose-700 px-3 py-2 text-sm text-rose-200">
            {error}
          </div>
        )}
        {info && (
          <div className="rounded-lg bg-emerald-950/70 border border-emerald-700 px-3 py-2 text-sm text-emerald-200">
            {info}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          {mode !== 'verify' && (
            <div>
              <label className="block text-xs text-slate-400 mb-1">Email</label>
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="w-full rounded-lg bg-slate-800 border border-slate-700 px-3 py-2 text-sm text-white focus:outline-none focus:border-indigo-500"
                placeholder="you@example.com"
              />
            </div>
          )}

          {mode === 'register' && (
            <div>
              <label className="block text-xs text-slate-400 mb-1">Display name</label>
              <input
                type="text"
                required
                minLength={2}
                value={displayName}
                onChange={(e) => setDisplayName(e.target.value)}
                className="w-full rounded-lg bg-slate-800 border border-slate-700 px-3 py-2 text-sm text-white focus:outline-none focus:border-indigo-500"
                placeholder="DJ Alex"
              />
            </div>
          )}

          {mode !== 'verify' && (
            <div>
              <label className="block text-xs text-slate-400 mb-1">Password</label>
              <input
                type="password"
                required
                minLength={8}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="w-full rounded-lg bg-slate-800 border border-slate-700 px-3 py-2 text-sm text-white focus:outline-none focus:border-indigo-500"
                placeholder="••••••••"
              />
            </div>
          )}

          {mode === 'verify' && (
            <div>
              <label className="block text-xs text-slate-400 mb-1">Verification Token</label>
              <input
                type="text"
                required
                value={token}
                onChange={(e) => setToken(e.target.value)}
                className="w-full rounded-lg bg-slate-800 border border-slate-700 px-3 py-2 text-sm text-white focus:outline-none focus:border-indigo-500"
                placeholder="Paste token from email"
              />
            </div>
          )}

          <button
            type="submit"
            disabled={loading}
            className="w-full py-2.5 rounded-lg bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-sm font-semibold text-white transition"
          >
            {loading
              ? 'Please wait...'
              : mode === 'login'
                ? 'Sign in'
                : mode === 'register'
                  ? 'Create account'
                  : 'Verify email'}
          </button>
        </form>
      </div>
    </div>
  );
}
