import { useState, useRef, useEffect } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { useParams, useNavigate } from 'react-router-dom';
import { Send, Plus, Loader2, MessageSquare, Bot, User as UserIcon, Play, Pause, Clock, Trash2, FileText } from 'lucide-react';
import { chatApi, documentApi } from '../api/client';
import toast from 'react-hot-toast';
import type { ChatSession, SessionDetail, ChatMessage, Document, PageResponse } from '../types';

// ── New Session Modal ──────────────────────────────────────────────────────
function NewSessionModal({ onClose, onCreate }: { onClose: () => void; onCreate: (id: number) => void }) {
  const [title, setTitle] = useState('');
  const [selected, setSelected] = useState<number[]>([]);
  const [loading, setLoading] = useState(false);

  const { data } = useQuery({
    queryKey: ['documents-ready'],
    queryFn: () => documentApi.list(0, 50).then(r => {
      const page = r.data.data as PageResponse<Document>;
      return page.content.filter(d => d.status === 'READY');
    }),
  });

  const toggle = (id: number) => setSelected(s => s.includes(id) ? s.filter(x=>x!==id) : [...s, id]);

  const submit = async () => {
    if (!selected.length) return toast.error('Select at least one document');
    setLoading(true);
    try {
      const res = await chatApi.createSession({ documentIds: selected, title: title||undefined });
      const session = res.data.data as ChatSession;
      toast.success('Chat session created!');
      onCreate(session.id);
      onClose();
    } catch (e: any) { toast.error(e.response?.data?.message || 'Failed to create session'); }
    finally { setLoading(false); }
  };

  return (
    <div style={{position:'fixed',inset:0,background:'rgba(0,0,0,.7)',display:'flex',alignItems:'center',justifyContent:'center',zIndex:200,padding:'1rem'}}>
      <div style={{width:'100%',maxWidth:480,background:'var(--card)',border:'1px solid var(--border)',borderRadius:16,padding:'1.75rem'}} className="fade-in">
        <h2 style={{fontWeight:800,marginBottom:'1.25rem'}}>New Chat Session</h2>
        <div style={{marginBottom:'1rem'}}>
          <label style={{fontSize:'.8rem',fontWeight:600,color:'var(--muted)',textTransform:'uppercase',letterSpacing:'.05em',display:'block',marginBottom:'.4rem'}}>Title (optional)</label>
          <input className="input" placeholder="e.g. Q4 Report Analysis" value={title} onChange={e=>setTitle(e.target.value)}/>
        </div>
        <div style={{marginBottom:'1.25rem'}}>
          <label style={{fontSize:'.8rem',fontWeight:600,color:'var(--muted)',textTransform:'uppercase',letterSpacing:'.05em',display:'block',marginBottom:'.6rem'}}>Select Documents</label>
          <div style={{maxHeight:220,overflowY:'auto',display:'flex',flexDirection:'column',gap:'.4rem'}}>
            {!data?.length ? (
              <p style={{color:'var(--muted)',fontSize:'.875rem',textAlign:'center',padding:'1rem'}}>No ready documents. Upload and process files first.</p>
            ) : data.map(d => (
              <div key={d.id} onClick={() => toggle(d.id)} style={{
                display:'flex',alignItems:'center',gap:'.75rem',padding:'.65rem .875rem',
                borderRadius:8,cursor:'pointer',border:`1px solid ${selected.includes(d.id)?'var(--accent)':'var(--border)'}`,
                background:selected.includes(d.id)?'rgba(124,92,191,.1)':'var(--surface)',transition:'all .15s',
              }}>
                <div style={{width:18,height:18,borderRadius:4,border:`2px solid ${selected.includes(d.id)?'var(--accent)':'var(--border)'}`,
                  background:selected.includes(d.id)?'var(--accent)':'transparent',display:'flex',alignItems:'center',justifyContent:'center',flexShrink:0}}>
                  {selected.includes(d.id) && <span style={{color:'#fff',fontSize:11}}>✓</span>}
                </div>
                <FileText size={14} color="var(--blue)"/>
                <span style={{fontSize:'.875rem',flex:1,overflow:'hidden',textOverflow:'ellipsis',whiteSpace:'nowrap'}}>{d.originalFileName}</span>
                <span className={`badge badge-purple`} style={{fontSize:'.65rem'}}>{d.fileType}</span>
              </div>
            ))}
          </div>
        </div>
        <div style={{display:'flex',gap:'.75rem',justifyContent:'flex-end'}}>
          <button className="btn btn-ghost" onClick={onClose}>Cancel</button>
          <button className="btn btn-primary" onClick={submit} disabled={loading||!selected.length}>
            {loading && <Loader2 size={14} className="spinning"/>}
            Start Chat
          </button>
        </div>
      </div>
    </div>
  );
}

// ── Media Player ──────────────────────────────────────────────────────────
function TimestampPlayer({ documentId, timestamp, documentName }: { documentId: number; timestamp: number; documentName?: string }) {
  const [playing, setPlaying] = useState(false);
  const audioRef = useRef<HTMLAudioElement>(null);

  const streamUrl = documentApi.getStreamUrl(documentId);

  const toggle = () => {
    const el = audioRef.current;
    if (!el) return;
    if (playing) { el.pause(); setPlaying(false); }
    else {
      el.currentTime = timestamp;
      el.play().then(() => setPlaying(true)).catch(() => toast.error('Cannot play media'));
    }
  };

  const fmt = (s: number) => { const m=Math.floor(s/60); return `${m}:${Math.floor(s%60).toString().padStart(2,'0')}`; };

  return (
    <div style={{display:'flex',alignItems:'center',gap:'.625rem',marginTop:'.625rem',padding:'.5rem .75rem',
      background:'rgba(124,92,191,.1)',borderRadius:8,border:'1px solid rgba(124,92,191,.2)',width:'fit-content'}}>
      <audio ref={audioRef} src={streamUrl} onEnded={() => setPlaying(false)} style={{display:'none'}}/>
      <button className="btn btn-primary btn-sm btn-icon" onClick={toggle} title={playing?'Pause':'Play at timestamp'}>
        {playing ? <Pause size={12}/> : <Play size={12}/>}
      </button>
      <Clock size={12} color="var(--accent-h)"/>
      <span style={{fontSize:'.75rem',color:'var(--accent-h)',fontFamily:'var(--font-mono)'}}>{fmt(timestamp)}</span>
      {documentName && <span style={{fontSize:'.7rem',color:'var(--muted)'}}>in {documentName}</span>}
    </div>
  );
}

// ── Message Bubble ────────────────────────────────────────────────────────
function MessageBubble({ msg }: { msg: ChatMessage }) {
  const isUser = msg.role === 'USER';
  return (
    <div style={{display:'flex',flexDirection:'column',alignItems:isUser?'flex-end':'flex-start',marginBottom:'1rem'}}>
      <div style={{display:'flex',alignItems:'flex-start',gap:'.625rem',maxWidth:'82%',flexDirection:isUser?'row-reverse':'row'}}>
        <div style={{width:32,height:32,borderRadius:10,background:isUser?'rgba(124,92,191,.2)':'rgba(96,165,250,.15)',
          display:'flex',alignItems:'center',justifyContent:'center',flexShrink:0}}>
          {isUser ? <UserIcon size={15} color="var(--accent-h)"/> : <Bot size={15} color="var(--blue)"/>}
        </div>
        <div>
          <div style={{
            padding:'.875rem 1.1rem',borderRadius:isUser?'16px 4px 16px 16px':'4px 16px 16px 16px',
            background:isUser?'var(--accent)':'var(--card)',border:isUser?'none':'1px solid var(--border)',
            fontSize:'.875rem',lineHeight:1.7,whiteSpace:'pre-wrap',wordBreak:'break-word',
          }}>{msg.content}</div>
          {msg.timestampReference != null && msg.documentId && (
            <TimestampPlayer documentId={msg.documentId} timestamp={msg.timestampReference} documentName={msg.documentName}/>
          )}
          <div style={{fontSize:'.7rem',color:'var(--muted)',marginTop:'.3rem',textAlign:isUser?'right':'left'}}>
            {new Date(msg.createdAt).toLocaleTimeString([], {hour:'2-digit',minute:'2-digit'})}
            {msg.tokensUsed ? ` · ${msg.tokensUsed} tokens` : ''}
          </div>
        </div>
      </div>
    </div>
  );
}

// ── Main ChatPage ─────────────────────────────────────────────────────────
export default function ChatPage() {
  const { sessionId } = useParams<{ sessionId: string }>();
  const navigate = useNavigate();
  const qc = useQueryClient();
  const messagesEndRef = useRef<HTMLDivElement>(null);
  const [input, setInput] = useState('');
  const [showModal, setShowModal] = useState(false);
  const [sending, setSending] = useState(false);

  const { data: sessionsData } = useQuery({
    queryKey: ['sessions'],
    queryFn: () => chatApi.listSessions(0, 30).then(r => r.data.data as PageResponse<ChatSession>),
  });

  const { data: sessionDetail, refetch: refetchSession } = useQuery({
    queryKey: ['session', sessionId],
    queryFn: () => sessionId ? chatApi.getSession(Number(sessionId)).then(r => r.data.data as SessionDetail) : null,
    enabled: !!sessionId,
  });

  const deleteMutation = useMutation({
    mutationFn: (id: number) => chatApi.deleteSession(id),
    onSuccess: () => { qc.invalidateQueries({queryKey:['sessions']}); navigate('/chat'); toast.success('Session deleted'); },
  });

  useEffect(() => { messagesEndRef.current?.scrollIntoView({behavior:'smooth'}); }, [sessionDetail?.messages]);

  const send = async () => {
    if (!input.trim() || !sessionId || sending) return;
    const content = input.trim();
    setInput('');
    setSending(true);
    try {
      await chatApi.sendMessage(Number(sessionId), content);
      refetchSession();
    } catch (e: any) { toast.error(e.response?.data?.message || 'Failed to send message'); setInput(content); }
    finally { setSending(false); }
  };

  const handleKey = (e: React.KeyboardEvent) => { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); send(); } };

  const sessions = sessionsData?.content ?? [];

  return (
    <div style={{display:'flex',height:'100vh',overflow:'hidden'}}>
      {showModal && <NewSessionModal onClose={() => setShowModal(false)} onCreate={id => navigate(`/chat/${id}`)}/>}

      {/* Sessions Sidebar */}
      <div style={{width:260,background:'var(--surface)',borderRight:'1px solid var(--border)',display:'flex',flexDirection:'column',flexShrink:0}}>
        <div style={{padding:'1.25rem 1rem',borderBottom:'1px solid var(--border)',display:'flex',alignItems:'center',justifyContent:'space-between'}}>
          <span style={{fontWeight:700,fontSize:'.9rem'}}>Chat Sessions</span>
          <button className="btn btn-primary btn-icon btn-sm" onClick={() => setShowModal(true)} title="New session"><Plus size={15}/></button>
        </div>
        <div style={{flex:1,overflowY:'auto',padding:'.5rem'}}>
          {sessions.length === 0 ? (
            <div style={{textAlign:'center',padding:'2rem 1rem',color:'var(--muted)',fontSize:'.8rem'}}>
              <MessageSquare size={24} style={{margin:'0 auto .5rem',opacity:.4}}/><p>No sessions yet</p>
            </div>
          ) : sessions.map(s => (
            <div key={s.id} onClick={() => navigate(`/chat/${s.id}`)} style={{
              display:'flex',alignItems:'center',gap:'.5rem',padding:'.65rem .75rem',borderRadius:8,cursor:'pointer',
              background:String(s.id)===sessionId?'rgba(124,92,191,.15)':'transparent',transition:'background .15s',marginBottom:'.2rem',
            }} onMouseEnter={e=>{ if(String(s.id)!==sessionId) e.currentTarget.style.background='rgba(255,255,255,.04)'; }}
               onMouseLeave={e=>{ if(String(s.id)!==sessionId) e.currentTarget.style.background='transparent'; }}>
              <MessageSquare size={14} color={String(s.id)===sessionId?'var(--accent-h)':'var(--muted)'} style={{flexShrink:0}}/>
              <div style={{flex:1,minWidth:0}}>
                <div style={{fontSize:'.8rem',fontWeight:600,whiteSpace:'nowrap',overflow:'hidden',textOverflow:'ellipsis',color:String(s.id)===sessionId?'var(--text)':'var(--muted)'}}>{s.title}</div>
                <div style={{fontSize:'.7rem',color:'var(--muted)'}}>{s.documents.length} doc{s.documents.length!==1?'s':''}</div>
              </div>
              <button className="btn btn-icon" style={{padding:'2px',color:'var(--muted)',background:'none',border:'none',flexShrink:0}}
                onClick={e=>{ e.stopPropagation(); if(confirm('Delete session?')) deleteMutation.mutate(s.id); }}>
                <Trash2 size={12}/>
              </button>
            </div>
          ))}
        </div>
      </div>

      {/* Chat Area */}
      <div style={{flex:1,display:'flex',flexDirection:'column',overflow:'hidden'}}>
        {!sessionId ? (
          <div style={{flex:1,display:'flex',flexDirection:'column',alignItems:'center',justifyContent:'center',color:'var(--muted)',gap:'1rem'}}>
            <MessageSquare size={48} style={{opacity:.2}}/>
            <div style={{textAlign:'center'}}>
              <p style={{fontWeight:600,fontSize:'1.1rem',color:'var(--text)'}}>Select or start a session</p>
              <p style={{fontSize:'.875rem',marginTop:'.35rem'}}>Ask questions about your uploaded documents</p>
            </div>
            <button className="btn btn-primary" onClick={() => setShowModal(true)}>
              <Plus size={16}/> New Session
            </button>
          </div>
        ) : (
          <>
            {/* Header */}
            <div style={{padding:'1rem 1.5rem',borderBottom:'1px solid var(--border)',background:'var(--surface)',display:'flex',alignItems:'center',gap:'1rem'}}>
              <div style={{flex:1,minWidth:0}}>
                <div style={{fontWeight:700,fontSize:'.95rem'}}>{sessionDetail?.title || 'Loading…'}</div>
                {sessionDetail && (
                  <div style={{fontSize:'.75rem',color:'var(--muted)',display:'flex',gap:'.5rem',flexWrap:'wrap',marginTop:'.2rem'}}>
                    {sessionDetail.documents.map(d => (
                      <span key={d.id} style={{display:'flex',alignItems:'center',gap:'.25rem'}}>
                        <FileText size={11}/>{d.originalFileName}
                      </span>
                    ))}
                  </div>
                )}
              </div>
            </div>

            {/* Messages */}
            <div style={{flex:1,overflowY:'auto',padding:'1.5rem'}}>
              {!sessionDetail ? (
                <div style={{textAlign:'center',paddingTop:'3rem'}}><Loader2 size={24} className="spinning" color="var(--accent)"/></div>
              ) : sessionDetail.messages.length === 0 ? (
                <div style={{textAlign:'center',paddingTop:'3rem',color:'var(--muted)'}}>
                  <Bot size={36} style={{margin:'0 auto .75rem',opacity:.3}}/>
                  <p style={{fontWeight:600,color:'var(--text)'}}>Ask anything about your documents</p>
                  <p style={{fontSize:'.85rem',marginTop:'.35rem'}}>I can answer questions, summarise, and find timestamps in audio/video.</p>
                </div>
              ) : sessionDetail.messages.map(msg => (
                <MessageBubble key={msg.id} msg={msg}/>
              ))}
              {sending && (
                <div style={{display:'flex',alignItems:'center',gap:'.75rem',marginBottom:'1rem'}}>
                  <div style={{width:32,height:32,borderRadius:10,background:'rgba(96,165,250,.15)',display:'flex',alignItems:'center',justifyContent:'center'}}>
                    <Bot size={15} color="var(--blue)"/>
                  </div>
                  <div style={{padding:'.875rem 1.1rem',borderRadius:'4px 16px 16px 16px',background:'var(--card)',border:'1px solid var(--border)'}}>
                    <div style={{display:'flex',gap:4}}>
                      {[0,1,2].map(i=>(
                        <div key={i} className="pulsing" style={{width:6,height:6,borderRadius:'50%',background:'var(--muted)',animationDelay:`${i*0.2}s`}}/>
                      ))}
                    </div>
                  </div>
                </div>
              )}
              <div ref={messagesEndRef}/>
            </div>

            {/* Input */}
            <div style={{padding:'1rem 1.5rem',borderTop:'1px solid var(--border)',background:'var(--surface)',display:'flex',gap:'.75rem',alignItems:'flex-end'}}>
              <textarea
                className="input"
                style={{flex:1,resize:'none',maxHeight:140,minHeight:44,lineHeight:1.5,padding:'.65rem 1rem'}}
                placeholder="Ask a question about your documents… (Enter to send, Shift+Enter for newline)"
                value={input}
                onChange={e => setInput(e.target.value)}
                onKeyDown={handleKey}
                rows={1}
              />
              <button className="btn btn-primary btn-icon" onClick={send} disabled={!input.trim() || sending} title="Send">
                {sending ? <Loader2 size={16} className="spinning"/> : <Send size={16}/>}
              </button>
            </div>
          </>
        )}
      </div>
    </div>
  );
}
