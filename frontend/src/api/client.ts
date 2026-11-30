import type {
  ApiErrorPayload,
  ChatHistoryItem,
  ChatRequest,
  ChatResponse,
  DocumentItem,
  HealthStatus,
} from '../types/api';

const API_BASE = '/api';

export class ApiClientError extends Error {
  public readonly code: string;
  public readonly status: number;
  public readonly details?: Record<string, string>;

  constructor(message: string, code: string, status: number, details?: Record<string, string>) {
    super(message);
    this.name = 'ApiClientError';
    this.code = code;
    this.status = status;
    this.details = details;
  }
}

async function handleResponse<T>(response: Response): Promise<T> {
  if (response.status === 204) {
    return undefined as T;
  }

  let body: unknown = null;
  try {
    body = await response.json();
  } catch {
    body = null;
  }

  if (!response.ok) {
    const err = body as Partial<ApiErrorPayload> | null;
    throw new ApiClientError(
      err?.message ?? `Sunucu hatası oluştu (HTTP ${response.status}).`,
      err?.code ?? 'HTTP_ERROR',
      response.status,
      err?.details
    );
  }

  return body as T;
}

async function safeFetch(input: RequestInfo | URL, init?: RequestInit): Promise<Response> {
  try {
    return await fetch(input, init);
  } catch {
    throw new ApiClientError(
      'Backend sunucusuna ulaşılamıyor. Lütfen Spring Boot sunucusunun (port 8080) çalıştığından emin olun.',
      'NETWORK_ERROR',
      0
    );
  }
}

export async function getHealth(): Promise<HealthStatus> {
  const res = await safeFetch(`${API_BASE}/health`);
  return handleResponse<HealthStatus>(res);
}

export async function listDocuments(): Promise<DocumentItem[]> {
  const res = await safeFetch(`${API_BASE}/documents`);
  return handleResponse<DocumentItem[]>(res);
}

export async function uploadDocument(file: File): Promise<DocumentItem> {
  const formData = new FormData();
  formData.append('file', file);

  const res = await safeFetch(`${API_BASE}/documents/upload`, {
    method: 'POST',
    body: formData,
  });
  return handleResponse<DocumentItem>(res);
}

export async function deleteDocument(id: string): Promise<void> {
  const res = await safeFetch(`${API_BASE}/documents/${encodeURIComponent(id)}`, {
    method: 'DELETE',
  });
  return handleResponse<void>(res);
}

export async function askQuestion(request: ChatRequest): Promise<ChatResponse> {
  const res = await safeFetch(`${API_BASE}/chat/ask`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(request),
  });
  return handleResponse<ChatResponse>(res);
}

export async function getChatHistory(): Promise<ChatHistoryItem[]> {
  const res = await safeFetch(`${API_BASE}/chat/history`);
  return handleResponse<ChatHistoryItem[]>(res);
}

export async function clearChatHistory(): Promise<void> {
  const res = await safeFetch(`${API_BASE}/chat/history`, {
    method: 'DELETE',
  });
  return handleResponse<void>(res);
}
