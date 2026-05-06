import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Zap, Eye, EyeOff, Loader2 } from 'lucide-react';
import { authApi } from '../api/client';
import { useAuthStore } from '../store/authStore';
import toast from 'react-hot-toast';
import type { AuthResponse } from '../types';

export default function LoginPage() {
  const navigate = useNavigate();
  const { setAuth } = useAuthStore();
  const [form, setForm] = useState({ usernameOrEmail: '', password: '' });
  const [showPwd, setShowPwd] = useState(false);
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    try {
      const res = await authApi.login(form);
      const data: AuthResponse = res.data.data;
      setAuth(data.user, data.accessToken, data.refreshToken);
      toast.success(`Welcome back, ${data.user.username}!`);
      navigate('/dashboard');
    } catch (err: any) {
      toast.error(err.response?.data?.message || 'Invalid credentials');
    } finally { setLoading(false); }
  };

  return (
    <div style={S.page}>
      <div style={S.card} className="fade-in">
        <div style={S.logo}><Zap size={28} color="var(--accent)" /><span style={S.logoText}>DocuAI</span></div>
        <h1 style={S.title}>Welcome back</h1>
        <p style={S.sub}>Sign in to your account</p>
        <form onSubmit={handleSubmit} style={S.form}>
          <div style={S.field}>
            <label style={S.label}>Username or Email</label>
            <input className="input" type="text" placeholder="john or john@example.com"
              value={form.usernameOrEmail} onChange={e => setForm(f => ({...f, usernameOrEmail: e.target.value}))} required autoFocus />
          </div>
          <div style={S.field}>
            <label style={S.label}>Password</label>
            <div style={{position:'relative'}}>
              <input className="input" type={showPwd ? 'text' : 'password'} placeholder="••••••••"
                value={form.password} onChange={e => setForm(f => ({...f, password: e.target.value}))}
                style={{paddingRight:'2.75rem'}} required />
              <button type="button" style={S.eye} onClick={() => setShowPwd(!showPwd)}>
                {showPwd ? <EyeOff size={16}/> : <Eye size={16}/>}
              </button>
            </div>
          </div>
          <button className="btn btn-primary" style={{width:'100%',justifyContent:'center'}} type="submit" disabled={loading}>
            {loading && <Loader2 size={16} className="spinning"/>}
            {loading ? 'Signing in…' : 'Sign In'}
          </button>
        </form>
        <p style={S.footer}>Don't have an account? <Link to="/register" style={S.link}>Create one</Link></p>
      </div>
    </div>
  );
}
const S: Record<string, React.CSSProperties> = {
  page: {minHeight:'100vh',display:'flex',alignItems:'center',justifyContent:'center',padding:'1rem',background:'var(--bg)'},
  card: {width:'100%',maxWidth:420,background:'var(--card)',border:'1px solid var(--border)',borderRadius:16,padding:'2.5rem'},
  logo: {display:'flex',alignItems:'center',gap:'.5rem',marginBottom:'1.75rem'},
  logoText: {fontSize:'1.3rem',fontWeight:800},
  title: {fontSize:'1.5rem',fontWeight:800,marginBottom:'.25rem'},
  sub: {color:'var(--muted)',fontSize:'.9rem',marginBottom:'1.75rem'},
  form: {display:'flex',flexDirection:'column',gap:'1.125rem'},
  field: {display:'flex',flexDirection:'column',gap:'.4rem'},
  label: {fontSize:'.8rem',fontWeight:600,color:'var(--muted)',textTransform:'uppercase',letterSpacing:'.06em'},
  eye: {position:'absolute',right:'.75rem',top:'50%',transform:'translateY(-50%)',background:'none',border:'none',color:'var(--muted)',cursor:'pointer'},
  footer: {marginTop:'1.5rem',textAlign:'center',fontSize:'.875rem',color:'var(--muted)'},
  link: {color:'var(--accent-h)',textDecoration:'none',fontWeight:600},
};
