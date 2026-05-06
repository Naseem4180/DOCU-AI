// Auth
export interface User {
  id: number;
  username: string;
  email: string;
  role: 'USER' | 'ADMIN';
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  user: User;
}

// Documents
export type FileType = 'PDF' | 'AUDIO' | 'VIDEO';
export type ProcessingStatus = 'UPLOADING' | 'PROCESSING' | 'READY' | 'FAILED';

export interface Document {
  id: number;
  fileName: string;
  originalFileName: string;
  fileType: FileType;
  fileSize: number;
  mimeType: string;
  status: ProcessingStatus;
  summary?: string;
  durationSeconds?: number;
  errorMessage?: string;
  createdAt: string;
  updatedAt: string;
}

export interface TranscriptionSegment {
  id: number;
  segmentText: string;
  startTime: number;
  endTime: number;
  speaker?: string;
  confidence?: number;
}

export interface DocumentDetail extends Document {
  extractedText?: string;
  transcriptionSegments?: TranscriptionSegment[];
}

export interface TimestampResult {
  topic: string;
  segments: TranscriptionSegment[];
  firstOccurrence?: number;
}

// Chat
export type MessageRole = 'USER' | 'ASSISTANT' | 'SYSTEM';

export interface ChatSession {
  id: number;
  title: string;
  documents: Document[];
  createdAt: string;
  updatedAt: string;
}

export interface ChatMessage {
  id: number;
  role: MessageRole;
  content: string;
  timestampReference?: number;
  documentId?: number;
  documentName?: string;
  tokensUsed?: number;
  createdAt: string;
}

export interface SessionDetail extends ChatSession {
  messages: ChatMessage[];
}

// API
export interface ApiResponse<T> {
  success: boolean;
  message?: string;
  data: T;
  timestamp: string;
}

export interface PageResponse<T> {
  content: T[];
  pageNumber: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}
