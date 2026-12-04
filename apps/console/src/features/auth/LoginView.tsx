import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { EnterpriseLogo } from '../../shared/ui/EnterpriseLogo';
import { fleetStore } from '../../shared/api/client';
import { clearAuthToken, loginAdminApi } from '../../shared/api/supabase';
import { useToast } from '../../shared/ui/Toast';

export const LoginView: React.FC = () => {
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [keepSignedIn, setKeepSignedIn] = useState(true);
  const [errorMessage, setErrorMessage] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [failCount, setFailCount] = useState(0);
  const [lockoutTime, setLockoutTime] = useState<number | null>(null);
  const [lockoutCountdown, setLockoutCountdown] = useState(0);

  // Lockout countdown timer
  useEffect(() => {
    if (!lockoutTime) return;

    const interval = setInterval(() => {
      const remaining = Math.max(0, Math.ceil((lockoutTime - Date.now()) / 1000));
      setLockoutCountdown(remaining);
      if (remaining <= 0) {
        setLockoutTime(null);
        setErrorMessage('');
      }
    }, 1000);

    return () => clearInterval(interval);
  }, [lockoutTime]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();

    if (lockoutTime && Date.now() < lockoutTime) {
      setErrorMessage(`Too many attempts. Access locked for ${lockoutCountdown}s.`);
      return;
    }

    setIsLoading(true);
    setErrorMessage('');

    const trimmedEmail = email.trim().toLowerCase();

    try {
      const response = await loginAdminApi(trimmedEmail, password);
      const backendRole = response.user.role;
      if (!['super_admin', 'dispatcher', 'admin'].includes(backendRole)) {
        clearAuthToken();
        throw new Error('This account is not authorized for the operations console.');
      }

      const isOwner = backendRole === 'super_admin';
      const role = isOwner ? 'super_admin' : 'dispatcher';
      const userName = response.user.name || trimmedEmail;
      fleetStore.login({
        email: response.user.email || trimmedEmail,
        name: userName,
        roleTitle: isOwner ? 'Super Admin' : 'Dispatcher',
        role,
        isOwner,
      });
      showToast(`Welcome, ${userName}`);
      navigate('/dashboard');
    } catch (authError) {
      const nextFail = failCount + 1;
      setFailCount(nextFail);
      setErrorMessage(authError instanceof Error ? authError.message : 'Sign-in failed.');
      if (nextFail >= 5) {
        setLockoutTime(Date.now() + 30000);
        setLockoutCountdown(30);
        setFailCount(0);
      }
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div
      style={{
        position: 'fixed',
        inset: 0,
        zIndex: 100,
        background: 'radial-gradient(ellipse at top, var(--surface-2) 0%, var(--bg) 100%)',
        display: 'grid',
        placeItems: 'center',
        padding: 20,
      }}
    >
      <div
        className="card"
        style={{
          width: 'min(440px, 94vw)',
          padding: '36px 32px',
          boxShadow: 'var(--shadow-lg)',
          borderRadius: 20,
          border: '1px solid var(--border)',
        }}
      >
        {/* Brand Header */}
        <div style={{ marginBottom: 28 }}>
          <EnterpriseLogo size={44} subtitle="Operations Command Console" />
        </div>

        <h2 style={{ fontSize: 22, fontWeight: 800, letterSpacing: '-0.02em', marginBottom: 4 }}>
          Administrator Sign In
        </h2>
        <p style={{ color: 'var(--muted)', fontSize: 13, marginBottom: 22 }}>
          Enter your authorized enterprise credentials to access the command hub
        </p>

        <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          <label className="fld">
            <span>Corporate Email Address</span>
            <input
              name="email"
              type="email"
              autoComplete="username"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="admin@truckconnect.in"
              data-testid="login:input_email"
              style={{ height: 44, fontSize: 14 }}
            />
          </label>

          <label className="fld">
            <span>Password</span>
            <input
              name="password"
              type="password"
              autoComplete="current-password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="••••••••••••"
              data-testid="login:input_password"
              style={{ height: 44, fontSize: 14 }}
            />
          </label>

          {errorMessage && (
            <div
              className="warnbox"
              style={{
                display: 'block',
                background: 'color-mix(in srgb, var(--crit) 12%, transparent)',
                color: 'var(--crit)',
                border: '1px solid color-mix(in srgb, var(--crit) 30%, transparent)',
                borderRadius: 10,
                padding: '10px 14px',
                fontSize: 13,
                fontWeight: 600,
              }}
              data-testid="login:banner_error"
            >
              {errorMessage}
            </div>
          )}

          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', fontSize: 12.5 }}>
            <label style={{ display: 'flex', alignItems: 'center', gap: 8, color: 'var(--text-2)', cursor: 'pointer' }}>
              <input
                type="checkbox"
                checked={keepSignedIn}
                onChange={(e) => setKeepSignedIn(e.target.checked)}
                style={{ accentColor: 'var(--accent)' }}
              />
              Keep me signed in
            </label>
          </div>

          <button
            type="submit"
            className="btn primary"
            style={{
              justifyContent: 'center',
              height: 44,
              fontSize: 14.5,
              fontWeight: 700,
              borderRadius: 12,
              marginTop: 4,
            }}
            disabled={!!lockoutTime || isLoading}
            data-testid="login:btn_submit"
          >
            {isLoading
              ? 'Authenticating...'
              : lockoutTime
              ? `Locked (${lockoutCountdown}s)`
              : 'Sign In to Console'}
          </button>
        </form>
      </div>
    </div>
  );
};
