import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Zap, Loader2 } from 'lucide-react';
import { authApi } from '../api/client';
import { useAuthStore } from '../store/authStore';
import toast from 'react-hot-toast';
import type { AuthResponse } from '../types';

export default function RegisterPage() {
  const navigate = useNavigate();
  const { setAuth } = useAuthStore();
  const [form, setForm] = useState({ username: '', email: '', password: '', confirm: '' });
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (form.password !== form.confirm) return toast.error('Passwords do not match');
    if (form.password.length < 8) return toast.error('Password must be at least 8 characters');
    setLoading(true);
    try {
      const res = await authApi.register({ username: form.username, email: form.email, password: form.password });
      const data: AuthResponse = res.data.data;
      setAuth(data.user, data.accessToken, data.refreshToken);
      toast.success('Account created!');
      navigate('/dashboard');
    } catch (err: any) {
      toast.error(err.response?.data?.message || 'Registration failed');
    } finally { setLoading(false); }
  };

  const field = (key: keyof typeof form, label: string, type = 'text', ph = '') => (
    <div style={S.field}>
      <label style={S.label}>{label}</label>
      <input className="input" type={type} placeholder={ph}
        value={form[key]} onChange={e => setForm(f => ({...f, [key]: e.target.value}))} required />
    </div>
  );

  return (
    <div style={S.page}>
      <div style={S.card} className="fade-in">
        <div style={S.logo}><Zap size={28} color="var(--accent)"/><span style={S.logoText}>DocuAI</span></div>
        <h1 style={S.title}>Create account</h1>
        <p style={S.sub}>Start analysing your documents with AI</p>
        <form onSubmit={handleSubmit} style={S.form}>
          {field('username','Username','text','johndoe')}
          {field('email','Email','email','john@example.com')}
          {field('password','Password','password','Min 8 characters')}
          {field('confirm','Confirm Password','password','Repeat password')}
          <button className="btn btn-primary" style={{width:'100%',justifyContent:'center'}} type="submit" disabled={loading}>
            {loading && <Loader2 size={16} className="spinning"/>}
            {loading ? 'Creating account…' : 'Create Account'}
          </button>
        </form>
        <p style={S.footer}>Already have an account? <Link to="/login" style={S.link}>Sign in</Link></p>
      </div>
    </div>
  );
}
const S: Record<string,React.CSSProperties> = {
  page:{minHeight:'100vh',display:'flex',alignItems:'center',justifyContent:'center',padding:'1rem',background:'var(--bg)'},
  card:{width:'100%',maxWidth:440,background:'var(--card)',border:'1px solid var(--border)',borderRadius:16,padding:'2.5rem'},
  logo:{display:'flex',alignItems:'center',gap:'.5rem',marginBottom:'1.75rem'},
  logoText:{fontSize:'1.3rem',fontWeight:800},
  title:{fontSize:'1.5rem',fontWeight:800,marginBottom:'.25rem'},
  sub:{color:'var(--muted)',fontSize:'.9rem',marginBottom:'1.75rem'},
  form:{display:'flex',flexDirection:'column',gap:'1rem'},
  field:{display:'flex',flexDirection:'column',gap:'.4rem'},
  label:{fontSize:'.8rem',fontWeight:600,color:'var(--muted)',textTransform:'uppercase',letterSpacing:'.06em'},
  footer:{marginTop:'1.5rem',textAlign:'center',fontSize:'.875rem',color:'var(--muted)'},
  link:{color:'var(--accent-h)',textDecoration:'none',fontWeight:600},
};
