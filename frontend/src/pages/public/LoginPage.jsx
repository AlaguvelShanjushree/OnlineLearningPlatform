import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { LogIn } from 'lucide-react';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import { extractApiError } from '../../utils/formatters';

export default function LoginPage() {
  const { login } = useAuth();
  const { success, error } = useToast();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [formError, setFormError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setFormError('');
    if (!email.trim() || !password) {
      setFormError('Email and password are required.');
      return;
    }
    setSubmitting(true);
    try {
      const user = await login(email.trim(), password);
      success(`Welcome back, ${user.fullName || user.email}!`);
      if (user.role === 'ADMIN') navigate('/admin');
      else if (user.role === 'INSTRUCTOR') navigate('/instructor');
      else navigate('/learner');
    } catch (err) {
      const msg = extractApiError(err, 'Login failed');
      setFormError(msg);
      error(msg);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="container" style={{ paddingTop: 54, paddingBottom: 40, display: 'flex', justifyContent: 'center' }}>
      <div className="card" style={{ width: '100%', maxWidth: 440, padding: 30 }}>
        <div style={{ textAlign: 'center', marginBottom: 22 }}>
          <h1 style={{ margin: '0 0 6px', fontSize: '1.65rem', color: 'var(--navy)' }}>Sign In to EduVerse Pro</h1>
          <p style={{ margin: 0, color: 'var(--muted)', fontSize: '0.92rem' }}>
            Access your Learner, Instructor, or Admin dashboard
          </p>
        </div>

        {formError && (
          <div style={{ background: 'var(--danger-bg)', color: 'var(--danger)', padding: '10px 14px', borderRadius: 10, fontSize: '0.88rem', marginBottom: 16 }}>
            {formError}
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label">Email Address</label>
            <input
              type="email"
              className="form-control"
              placeholder="you@example.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
            />
          </div>
          <div className="form-group">
            <label className="form-label">Password</label>
            <input
              type="password"
              className="form-control"
              placeholder="Enter your password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
            />
          </div>
          <button type="submit" className="btn btn-primary" style={{ width: '100%', marginTop: 6 }} disabled={submitting}>
            <LogIn size={17} /> {submitting ? 'Signing In...' : 'Sign In'}
          </button>
        </form>

        <p style={{ textAlign: 'center', marginTop: 18, fontSize: '0.9rem', color: 'var(--muted)' }}>
          New student? <Link to="/register" style={{ color: 'var(--primary)', fontWeight: 600 }}>Create a Learner account</Link>
        </p>
      </div>
    </div>
  );
}
