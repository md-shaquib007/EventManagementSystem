import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { useAuth } from '../context/AuthContext';
import toast from 'react-hot-toast';
import './AuthPages.css';

interface LoginForm {
  email: string;
  password: string;
}

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [loading, setLoading] = useState(false);
  const { register, handleSubmit, setValue, formState: { errors } } = useForm<LoginForm>();

  const onSubmit = async (data: LoginForm) => {
    setLoading(true);
    try {
      await login(data.email, data.password);
      toast.success('Welcome back!');
      navigate('/dashboard');
    } catch (err: any) {
      if (err.code === 'ERR_NETWORK' || !err.response) {
        toast.error('Cannot connect to backend server. Please verify backend is running.');
      } else {
        toast.error(err.response?.data?.message || 'Invalid email or password');
      }
    } finally {
      setLoading(false);
    }
  };

  const quickDemoLogin = async (email: string, password: string) => {
    setValue('email', email);
    setValue('password', password);
    await onSubmit({ email, password });
  };

  return (
    <div className="auth-page">
      <div className="auth-card">
        <div className="auth-header">
          <h1>CEOMS</h1>
          <p>College Event & Operations Management System</p>
        </div>
        <form onSubmit={handleSubmit(onSubmit)}>
          <div className="form-group">
            <label>Email</label>
            <input type="email" {...register('email', { required: 'Email is required' })} placeholder="admin@ceoms.edu" />
            {errors.email && <span className="error">{errors.email.message}</span>}
          </div>
          <div className="form-group">
            <label>Password</label>
            <input type="password" {...register('password', { required: 'Password is required' })} placeholder="••••••••" />
            {errors.password && <span className="error">{errors.password.message}</span>}
          </div>
          <button type="submit" className="btn btn-primary auth-btn" disabled={loading}>
            {loading ? 'Signing in...' : 'Sign In'}
          </button>
        </form>
        <p className="auth-footer">
          Don't have an account? <Link to="/register">Register</Link>
        </p>
        <div className="demo-credentials">
          <p><strong>Quick Demo Sign-In:</strong></p>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginTop: 8, marginBottom: 8 }}>
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => quickDemoLogin('admin@ceoms.edu', 'Admin@123')}>
              Admin Demo
            </button>
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => quickDemoLogin('operator@ceoms.edu', 'Operator@123')}>
              Operator Demo
            </button>
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => quickDemoLogin('student@ceoms.edu', 'Student@123')}>
              Student Demo
            </button>
          </div>
          <p>Admin: admin@ceoms.edu / Admin@123</p>
          <p>Operator: operator@ceoms.edu / Operator@123</p>
          <p>Student: student@ceoms.edu / Student@123</p>
        </div>
      </div>
    </div>
  );
}
