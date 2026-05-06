import { useCallback, useState } from 'react';
import { useDropzone } from 'react-dropzone';
import { Upload, X, FileText, Music, Video, CheckCircle, AlertCircle, Loader } from 'lucide-react';
import { documentApi } from '../../api/client';
import toast from 'react-hot-toast';

interface UploadFile {
  file: File;
  id: string;
  progress: number;
  status: 'pending' | 'uploading' | 'done' | 'error';
  error?: string;
}

const ACCEPT = {
  'application/pdf': ['.pdf'],
  'audio/mpeg': ['.mp3'], 'audio/wav': ['.wav'], 'audio/x-m4a': ['.m4a'],
  'audio/ogg': ['.ogg'], 'audio/flac': ['.flac'],
  'video/mp4': ['.mp4'], 'video/quicktime': ['.mov'], 'video/avi': ['.avi'],
  'video/webm': ['.webm'], 'video/x-matroska': ['.mkv'],
};

const fileIcon = (type: string) => {
  if (type === 'application/pdf') return <FileText size={20} />;
  if (type.startsWith('audio/'))  return <Music size={20} />;
  return <Video size={20} />;
};

const formatSize = (bytes: number) => {
  if (bytes < 1024)       return `${bytes} B`;
  if (bytes < 1024**2)    return `${(bytes/1024).toFixed(1)} KB`;
  return `${(bytes/1024**2).toFixed(1)} MB`;
};

interface Props { onUploaded: () => void; }

export default function UploadDropzone({ onUploaded }: Props) {
  const [files, setFiles] = useState<UploadFile[]>([]);

  const onDrop = useCallback((accepted: File[]) => {
    const newFiles: UploadFile[] = accepted.map(f => ({
      file: f, id: Math.random().toString(36).slice(2),
      progress: 0, status: 'pending',
    }));
    setFiles(prev => [...prev, ...newFiles]);
    newFiles.forEach(uploadFile);
  }, []);

  const uploadFile = async (uf: UploadFile) => {
    setFiles(prev => prev.map(f => f.id === uf.id ? { ...f, status: 'uploading' } : f));
    try {
      await documentApi.upload(uf.file, (pct) => {
        setFiles(prev => prev.map(f => f.id === uf.id ? { ...f, progress: pct } : f));
      });
      setFiles(prev => prev.map(f => f.id === uf.id ? { ...f, status: 'done', progress: 100 } : f));
      toast.success(`${uf.file.name} uploaded! Processing started.`);
      onUploaded();
    } catch (err: any) {
      const msg = err?.response?.data?.message || 'Upload failed';
      setFiles(prev => prev.map(f => f.id === uf.id ? { ...f, status: 'error', error: msg } : f));
      toast.error(`Failed to upload ${uf.file.name}`);
    }
  };

  const remove = (id: string) => setFiles(prev => prev.filter(f => f.id !== id));

  const { getRootProps, getInputProps, isDragActive } = useDropzone({
    onDrop, accept: ACCEPT, maxSize: 500 * 1024 * 1024,
  });

  return (
    <div>
      <div {...getRootProps()} style={{
        border: `2px dashed ${isDragActive ? 'var(--accent)' : 'var(--border)'}`,
        borderRadius: 12, padding: '2.5rem 1.5rem', textAlign: 'center',
        background: isDragActive ? 'rgba(124,92,191,.06)' : 'var(--surface)',
        cursor: 'pointer', transition: 'all .2s',
      }}>
        <input {...getInputProps()} />
        <Upload size={36} style={{ margin:'0 auto .75rem', display:'block', color: isDragActive ? 'var(--accent)' : 'var(--muted)' }} />
        <p style={{ fontWeight:700, marginBottom:'.25rem' }}>
          {isDragActive ? 'Drop to upload' : 'Drag & drop files here'}
        </p>
        <p style={{ fontSize:'.8rem', color:'var(--muted)' }}>
          or <span style={{ color:'var(--accent-h)', fontWeight:600 }}>browse files</span>
        </p>
        <p style={{ fontSize:'.72rem', color:'var(--muted)', marginTop:'.75rem' }}>
          PDF, MP3, WAV, M4A, OGG, FLAC, MP4, MOV, AVI, WebM, MKV · Max 500 MB
        </p>
      </div>

      {files.length > 0 && (
        <div style={{ marginTop:'1rem', display:'flex', flexDirection:'column', gap:'.625rem' }}>
          {files.map(uf => (
            <div key={uf.id} style={{ background:'var(--surface)', border:'1px solid var(--border)', borderRadius:10, padding:'.875rem 1rem' }}>
              <div style={{ display:'flex', alignItems:'center', gap:'.75rem' }}>
                <div style={{ color: uf.status === 'error' ? 'var(--red)' : 'var(--accent-h)' }}>
                  {fileIcon(uf.file.type)}
                </div>
                <div style={{ flex:1, overflow:'hidden' }}>
                  <div style={{ fontSize:'.85rem', fontWeight:600, whiteSpace:'nowrap', overflow:'hidden', textOverflow:'ellipsis' }}>
                    {uf.file.name}
                  </div>
                  <div style={{ fontSize:'.72rem', color:'var(--muted)' }}>{formatSize(uf.file.size)}</div>
                </div>
                <div style={{ display:'flex', alignItems:'center', gap:'.5rem' }}>
                  {uf.status === 'uploading' && <Loader size={16} className="spinning" color="var(--accent)" />}
                  {uf.status === 'done'      && <CheckCircle size={16} color="var(--green)" />}
                  {uf.status === 'error'     && <AlertCircle size={16} color="var(--red)" />}
                  {uf.status !== 'uploading' && (
                    <button onClick={() => remove(uf.id)} style={{ background:'none', border:'none', color:'var(--muted)', cursor:'pointer', display:'flex', alignItems:'center' }}>
                      <X size={15} />
                    </button>
                  )}
                </div>
              </div>
              {uf.status === 'uploading' && (
                <div style={{ marginTop:'.625rem', background:'var(--border)', borderRadius:99, height:4, overflow:'hidden' }}>
                  <div style={{ width:`${uf.progress}%`, height:'100%', background:'var(--accent)', borderRadius:99, transition:'width .2s' }} />
                </div>
              )}
              {uf.status === 'error' && (
                <p style={{ fontSize:'.75rem', color:'var(--red)', marginTop:'.4rem' }}>{uf.error}</p>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
