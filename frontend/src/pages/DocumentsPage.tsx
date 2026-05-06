import { useState, useCallback } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { useDropzone } from 'react-dropzone';
import { FileText, Music, Video, Trash2, Eye, Upload, Loader2, RefreshCw, ChevronDown, ChevronUp, X } from 'lucide-react';
import { documentApi } from '../api/client';
import toast from 'react-hot-toast';
import type { Document, DocumentDetail, PageResponse } from '../types';

const FILE_ICON = { PDF: FileText, AUDIO: Music, VIDEO: Video } as const;
const STATUS_BADGE: Record<string, string> = { READY:'badge-green', PROCESSING:'badge-amber', UPLOADING:'badge-blue', FAILED:'badge-red' };

function formatBytes(b: number) { return b<1048576 ? `${(b/1024).toFixed(1)} KB` : `${(b/1048576).toFixed(1)} MB`; }
function formatDuration(s?: number) { if (!s) return null; const m=Math.floor(s/60); const sec=Math.floor(s%60); return `${m}:${sec.toString().padStart(2,'0')}`; }

function UploadZone({ onUploaded }: { onUploaded: () => void }) {
  const [progress, setProgress] = useState(0);
  const [uploading, setUploading] = useState(false);

  const onDrop = useCallback(async (accepted: File[]) => {
    for (const file of accepted) {
      setUploading(true); setProgress(0);
      try {
        await documentApi.upload(file, setProgress);
        toast.success(`${file.name} uploaded!`);
        onUploaded();
      } catch (e: any) {
        toast.error(e.response?.data?.message || `Failed to upload ${file.name}`);
      } finally { setUploading(false); setProgress(0); }
    }
  }, [onUploaded]);

  const { getRootProps, getInputProps, isDragActive } = useDropzone({
    onDrop, disabled: uploading,
    accept: { 'application/pdf':['.pdf'], 'audio/*':['.mp3','.wav','.m4a','.ogg','.flac'], 'video/*':['.mp4','.avi','.mov','.mkv','.webm'] },
  });

  return (
    <div {...getRootProps()} style={{
      border: `2px dashed ${isDragActive ? 'var(--accent)' : 'var(--border)'}`,
      borderRadius: 12, padding: '2.5rem', textAlign: 'center', cursor: uploading ? 'not-allowed' : 'pointer',
      background: isDragActive ? 'rgba(124,92,191,.08)' : 'transparent', transition: 'all .2s',
    }}>
      <input {...getInputProps()} />
      {uploading ? (
        <div>
          <Loader2 size={32} className="spinning" color="var(--accent)" style={{margin:'0 auto .75rem'}}/>
          <p style={{fontWeight:600,marginBottom:'.5rem'}}>Uploading… {progress}%</p>
          <div style={{height:4,background:'var(--border)',borderRadius:2,overflow:'hidden',maxWidth:200,margin:'0 auto'}}>
            <div style={{height:'100%',width:`${progress}%`,background:'var(--accent)',transition:'width .2s'}}/>
          </div>
        </div>
      ) : (
        <>
          <Upload size={32} color={isDragActive ? 'var(--accent)' : 'var(--muted)'} style={{margin:'0 auto .75rem'}}/>
          <p style={{fontWeight:600,marginBottom:'.35rem'}}>{isDragActive ? 'Drop to upload' : 'Drag & drop files here'}</p>
          <p style={{fontSize:'.8rem',color:'var(--muted)'}}>PDF, MP3, WAV, MP4, MOV, AVI · Max 500MB</p>
          <button className="btn btn-ghost btn-sm" style={{marginTop:'1rem'}} type="button">Browse files</button>
        </>
      )}
    </div>
  );
}

function DocRow({ doc, onDelete }: { doc: Document; onDelete: () => void }) {
  const [expanded, setExpanded] = useState(false);
  const [detail, setDetail] = useState<DocumentDetail | null>(null);
  const [loadingDetail, setLoadingDetail] = useState(false);
  const Icon = FILE_ICON[doc.fileType] || FileText;

  const loadDetail = async () => {
    if (detail) { setExpanded(!expanded); return; }
    setLoadingDetail(true);
    try {
      const res = await documentApi.get(doc.id);
      setDetail(res.data.data);
      setExpanded(true);
    } catch { toast.error('Failed to load details'); }
    finally { setLoadingDetail(false); }
  };

  return (
    <>
      <tr style={{borderBottom:'1px solid var(--border)'}}>
        <td style={{padding:'.875rem 1rem'}}>
          <div style={{display:'flex',alignItems:'center',gap:'.625rem'}}>
            <Icon size={16} color="var(--blue)"/>
            <span style={{fontSize:'.875rem',fontWeight:500,maxWidth:260,overflow:'hidden',textOverflow:'ellipsis',whiteSpace:'nowrap'}}>{doc.originalFileName}</span>
          </div>
        </td>
        <td style={{padding:'.875rem 1rem'}}><span className={`badge ${STATUS_BADGE[doc.status]||'badge-purple'}`}>{doc.status}</span></td>
        <td style={{padding:'.875rem 1rem',color:'var(--muted)',fontSize:'.8rem'}}><span className="badge badge-purple">{doc.fileType}</span></td>
        <td style={{padding:'.875rem 1rem',color:'var(--muted)',fontSize:'.8rem'}}>{formatBytes(doc.fileSize)}</td>
        <td style={{padding:'.875rem 1rem',color:'var(--muted)',fontSize:'.8rem'}}>
          {doc.durationSeconds ? formatDuration(doc.durationSeconds) : '—'}
        </td>
        <td style={{padding:'.875rem 1rem'}}>
          <div style={{display:'flex',gap:'.5rem',justifyContent:'flex-end'}}>
            {doc.status === 'READY' && (
              <button className="btn btn-ghost btn-icon btn-sm" title="View details" onClick={loadDetail} disabled={loadingDetail}>
                {loadingDetail ? <Loader2 size={14} className="spinning"/> : expanded ? <ChevronUp size={14}/> : <Eye size={14}/>}
              </button>
            )}
            <button className="btn btn-danger btn-icon btn-sm" title="Delete" onClick={onDelete}>
              <Trash2 size={14}/>
            </button>
          </div>
        </td>
      </tr>
      {expanded && detail && (
        <tr>
          <td colSpan={6} style={{padding:'0 1rem 1rem',background:'var(--surface)'}}>
            <div style={{borderRadius:8,padding:'1rem',fontSize:'.8rem',border:'1px solid var(--border)'}}>
              {detail.summary && (
                <div style={{marginBottom:'1rem'}}>
                  <div style={{fontWeight:700,marginBottom:'.5rem',color:'var(--accent-h)'}}>📝 Summary</div>
                  <p style={{color:'var(--text)',lineHeight:1.7,whiteSpace:'pre-wrap'}}>{detail.summary}</p>
                </div>
              )}
              {detail.transcriptionSegments && detail.transcriptionSegments.length > 0 && (
                <div>
                  <div style={{fontWeight:700,marginBottom:'.5rem',color:'var(--accent-h)'}}>🎙 Transcript Segments</div>
                  <div style={{maxHeight:200,overflowY:'auto',display:'flex',flexDirection:'column',gap:'.35rem'}}>
                    {detail.transcriptionSegments.slice(0,20).map(seg => (
                      <div key={seg.id} style={{display:'flex',gap:'.75rem',padding:'.4rem .6rem',background:'var(--card)',borderRadius:6}}>
                        <span style={{color:'var(--accent)',fontFamily:'var(--font-mono)',flexShrink:0,fontSize:'.75rem'}}>{seg.startTime.toFixed(1)}s</span>
                        <span style={{color:'var(--text)'}}>{seg.segmentText}</span>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>
          </td>
        </tr>
      )}
    </>
  );
}

export default function DocumentsPage() {
  const qc = useQueryClient();
  const [page, setPage] = useState(0);

  const { data, isLoading, refetch } = useQuery<PageResponse<Document>>({
    queryKey: ['documents', page],
    queryFn: () => documentApi.list(page, 15).then(r => r.data.data as PageResponse<Document>),
    refetchInterval: (query) => {
      const latestData = (query as any)?.state?.data as PageResponse<Document> | undefined;
      return latestData?.content.some(d => d.status === 'PROCESSING' || d.status === 'UPLOADING') ? 3000 : false;
    },
  });

  const deleteMutation = useMutation({
    mutationFn: (id: number) => documentApi.delete(id),
    onSuccess: () => { toast.success('Document deleted'); qc.invalidateQueries({queryKey:['documents']}); },
    onError: () => toast.error('Failed to delete document'),
  });

  const docs = data?.content ?? [];

  return (
    <div className="page">
      <div className="page-header" style={{display:'flex',alignItems:'flex-start',justifyContent:'space-between'}}>
        <div>
          <h1>Documents</h1>
          <p>Upload and manage your PDFs, audio, and video files.</p>
        </div>
        <button className="btn btn-ghost btn-sm" onClick={() => refetch()} style={{display:'flex',alignItems:'center',gap:'.35rem'}}>
          <RefreshCw size={14}/> Refresh
        </button>
      </div>

      <div className="card" style={{marginBottom:'1.5rem'}}>
        <h2 style={{fontSize:'1rem',fontWeight:700,marginBottom:'1rem'}}>Upload Files</h2>
        <UploadZone onUploaded={() => qc.invalidateQueries({queryKey:['documents']})}/>
      </div>

      <div className="card">
        <div style={{display:'flex',alignItems:'center',justifyContent:'space-between',marginBottom:'1rem'}}>
          <h2 style={{fontSize:'1rem',fontWeight:700}}>Your Documents</h2>
          <span style={{fontSize:'.8rem',color:'var(--muted)'}}>{data?.totalElements ?? 0} total</span>
        </div>

        {isLoading ? (
          <div style={{textAlign:'center',padding:'3rem',color:'var(--muted)'}}><Loader2 size={28} className="spinning" style={{margin:'0 auto'}}/></div>
        ) : docs.length === 0 ? (
          <div style={{textAlign:'center',padding:'3rem',color:'var(--muted)'}}>
            <FileText size={40} style={{margin:'0 auto .75rem',opacity:.3}}/>
            <p>No documents yet. Upload your first file above.</p>
          </div>
        ) : (
          <>
            <div style={{overflowX:'auto'}}>
              <table style={{width:'100%',borderCollapse:'collapse'}}>
                <thead>
                  <tr style={{borderBottom:'1px solid var(--border)'}}>
                    {['File','Status','Type','Size','Duration',''].map(h => (
                      <th key={h} style={{padding:'.5rem 1rem',textAlign:h===''?'right':'left',fontSize:'.75rem',fontWeight:700,color:'var(--muted)',textTransform:'uppercase',letterSpacing:'.05em'}}>{h}</th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {docs.map(doc => (
                    <DocRow key={doc.id} doc={doc} onDelete={() => {
                      if (confirm(`Delete "${doc.originalFileName}"?`)) deleteMutation.mutate(doc.id);
                    }}/>
                  ))}
                </tbody>
              </table>
            </div>
            {data && data.totalPages > 1 && (
              <div style={{display:'flex',justifyContent:'center',gap:'.5rem',marginTop:'1.25rem'}}>
                <button className="btn btn-ghost btn-sm" onClick={() => setPage(p=>p-1)} disabled={page===0}>Prev</button>
                <span style={{padding:'.4rem .875rem',fontSize:'.8rem',color:'var(--muted)'}}>Page {page+1} of {data.totalPages}</span>
                <button className="btn btn-ghost btn-sm" onClick={() => setPage(p=>p+1)} disabled={data.last}>Next</button>
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
}
