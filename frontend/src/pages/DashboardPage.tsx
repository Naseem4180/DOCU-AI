import { useQuery } from '@tanstack/react-query';
import { FileText, MessageSquare, CheckCircle, Clock, AlertCircle, Upload, ArrowRight } from 'lucide-react';
import { Link } from 'react-router-dom';
import { documentApi, chatApi } from '../api/client';
import { useAuthStore } from '../store/authStore';
import type { Document, ChatSession, PageResponse } from '../types';

function StatCard({ icon: Icon, label, value, color }: { icon: any; label: string; value: number | string; color: string }) {
  return (
    <div className="card" style={{display:'flex',alignItems:'center',gap:'1rem'}}>
      <div style={{width:44,height:44,borderRadius:10,background:`${color}18`,display:'flex',alignItems:'center',justifyContent:'center',color,flexShrink:0}}>
        <Icon size={20}/>
      </div>
      <div>
        <div style={{fontSize:'1.5rem',fontWeight:800}}>{value}</div>
        <div style={{fontSize:'.8rem',color:'var(--muted)',marginTop:'.1rem'}}>{label}</div>
      </div>
    </div>
  );
}

function statusBadge(status: string) {
  const map: Record<string,string> = {READY:'badge-green',PROCESSING:'badge-amber',UPLOADING:'badge-blue',FAILED:'badge-red'};
  return <span className={`badge ${map[status]||'badge-purple'}`}>{status}</span>;
}

function formatBytes(b: number) {
  if (b < 1024) return `${b} B`;
  if (b < 1024*1024) return `${(b/1024).toFixed(1)} KB`;
  return `${(b/1024/1024).toFixed(1)} MB`;
}

export default function DashboardPage() {
  const user = useAuthStore(s => s.user);

  const { data: docsData } = useQuery({
    queryKey: ['documents', 0],
    queryFn: () => documentApi.list(0, 5).then(r => r.data.data as PageResponse<Document>),
  });

  const { data: sessionsData } = useQuery({
    queryKey: ['sessions', 0],
    queryFn: () => chatApi.listSessions(0, 5).then(r => r.data.data as PageResponse<ChatSession>),
  });

  const docs = docsData?.content ?? [];
  const sessions = sessionsData?.content ?? [];
  const ready = docs.filter(d => d.status === 'READY').length;
  const processing = docs.filter(d => d.status === 'PROCESSING' || d.status === 'UPLOADING').length;

  return (
    <div className="page">
      <div className="page-header">
        <h1>Good to see you, {user?.username} 👋</h1>
        <p>Here's what's happening with your documents.</p>
      </div>

      <div style={{display:'grid',gridTemplateColumns:'repeat(auto-fit,minmax(200px,1fr))',gap:'1rem',marginBottom:'2rem'}}>
        <StatCard icon={FileText}    label="Total Documents"      value={docsData?.totalElements ?? 0} color="var(--blue)"/>
        <StatCard icon={CheckCircle} label="Ready"                value={ready}                        color="var(--green)"/>
        <StatCard icon={Clock}       label="Processing"           value={processing}                    color="var(--amber)"/>
        <StatCard icon={MessageSquare} label="Chat Sessions"      value={sessionsData?.totalElements ?? 0} color="var(--accent-h)"/>
      </div>

      <div style={{display:'grid',gridTemplateColumns:'1fr 1fr',gap:'1.5rem'}}>
        {/* Recent Documents */}
        <div className="card">
          <div style={{display:'flex',alignItems:'center',justifyContent:'space-between',marginBottom:'1.25rem'}}>
            <h2 style={{fontSize:'1rem',fontWeight:700}}>Recent Documents</h2>
            <Link to="/documents" className="btn btn-ghost btn-sm" style={{display:'flex',alignItems:'center',gap:'.3rem'}}>
              View all <ArrowRight size={14}/>
            </Link>
          </div>
          {docs.length === 0 ? (
            <div style={{textAlign:'center',padding:'2rem 0',color:'var(--muted)'}}>
              <Upload size={32} style={{marginBottom:'.75rem',opacity:.4}}/>
              <p style={{fontSize:'.875rem'}}>No documents yet</p>
              <Link to="/documents" className="btn btn-primary btn-sm" style={{marginTop:'1rem',display:'inline-flex'}}>Upload now</Link>
            </div>
          ) : (
            <div style={{display:'flex',flexDirection:'column',gap:'.75rem'}}>
              {docs.map(doc => (
                <div key={doc.id} style={{display:'flex',alignItems:'center',gap:'.75rem',padding:'.75rem',background:'var(--surface)',borderRadius:8}}>
                  <FileText size={16} color="var(--blue)" style={{flexShrink:0}}/>
                  <div style={{flex:1,minWidth:0}}>
                    <div style={{fontSize:'.85rem',fontWeight:600,whiteSpace:'nowrap',overflow:'hidden',textOverflow:'ellipsis'}}>{doc.originalFileName}</div>
                    <div style={{fontSize:'.75rem',color:'var(--muted)'}}>{formatBytes(doc.fileSize)}</div>
                  </div>
                  {statusBadge(doc.status)}
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Recent Sessions */}
        <div className="card">
          <div style={{display:'flex',alignItems:'center',justifyContent:'space-between',marginBottom:'1.25rem'}}>
            <h2 style={{fontSize:'1rem',fontWeight:700}}>Recent Chats</h2>
            <Link to="/chat" className="btn btn-ghost btn-sm" style={{display:'flex',alignItems:'center',gap:'.3rem'}}>
              View all <ArrowRight size={14}/>
            </Link>
          </div>
          {sessions.length === 0 ? (
            <div style={{textAlign:'center',padding:'2rem 0',color:'var(--muted)'}}>
              <MessageSquare size={32} style={{marginBottom:'.75rem',opacity:.4}}/>
              <p style={{fontSize:'.875rem'}}>No chats yet</p>
              <Link to="/chat" className="btn btn-primary btn-sm" style={{marginTop:'1rem',display:'inline-flex'}}>Start chatting</Link>
            </div>
          ) : (
            <div style={{display:'flex',flexDirection:'column',gap:'.75rem'}}>
              {sessions.map(s => (
                <Link key={s.id} to={`/chat/${s.id}`} style={{textDecoration:'none',color:'inherit'}}>
                  <div style={{display:'flex',alignItems:'center',gap:'.75rem',padding:'.75rem',background:'var(--surface)',borderRadius:8,cursor:'pointer',transition:'background .15s'}}
                    onMouseEnter={e=>(e.currentTarget.style.background='rgba(124,92,191,.1)')}
                    onMouseLeave={e=>(e.currentTarget.style.background='var(--surface)')}>
                    <MessageSquare size={16} color="var(--accent-h)" style={{flexShrink:0}}/>
                    <div style={{flex:1,minWidth:0}}>
                      <div style={{fontSize:'.85rem',fontWeight:600,whiteSpace:'nowrap',overflow:'hidden',textOverflow:'ellipsis'}}>{s.title}</div>
                      <div style={{fontSize:'.75rem',color:'var(--muted)'}}>{s.documents.length} doc{s.documents.length!==1?'s':''}</div>
                    </div>
                    <ArrowRight size={14} color="var(--muted)"/>
                  </div>
                </Link>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
