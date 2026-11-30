export interface DocumentItem {
  id: string;
  fileName: string;
  fileSizeBytes: number;
  pageCount: number;
  chunkCount: number;
  uploadedAt: string;
  message?: string | null;
}

export interface SourceReference {
  documentId: string;
  fileName: string;
  pageNumber: number;
  snippet: string;
  score: number | null;
}

export type Language = 'tr' | 'en';
export type Theme = 'light' | 'dark';

export interface ChatRequest {
  question: string;
  documentId?: string | null;
  language?: Language;
}

export interface ChatResponse {
  answer: string;
  grounded: boolean;
  sources: SourceReference[];
  timestamp: string;
}

export interface ChatHistoryItem {
  id: string;
  role: 'user' | 'assistant';
  content: string;
  grounded: boolean | null;
  sources: SourceReference[];
  createdAt: string;
}

export interface ApiErrorPayload {
  code: string;
  message: string;
  details?: Record<string, string>;
  timestamp?: string;
}

export interface HealthStatus {
  status: string;
  timestamp: string;
  ai: {
    provider: string;
    baseUrl: string;
    chatModel: string;
    embeddingModel: string;
  };
  rag: {
    similarityThreshold: number;
    topK: number;
    maxFileSizeMb: number;
  };
}
