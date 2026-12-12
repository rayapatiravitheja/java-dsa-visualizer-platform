import type {
  ErrorResponse,
  ExecutionJobResponse,
  ExecutionStatus,
  FieldErrorItem,
} from '@/types/api';

export class ApiClientError extends Error {
  readonly status: number;
  readonly code: string;
  readonly fieldErrors: FieldErrorItem[];
  readonly correlationId: string | null;

  constructor(
    status: number,
    code: string,
    message: string,
    fieldErrors: FieldErrorItem[] = [],
    correlationId: string | null = null,
  ) {
    super(message);
    this.name = 'ApiClientError';
    this.status = status;
    this.code = code;
    this.fieldErrors = fieldErrors;
    this.correlationId = correlationId;
  }
}

export interface AuthTokenProvider {
  getAccessToken: () => string | null;
  refreshAccessToken: () => Promise<string | null>;
  onAuthFailure: () => void;
}

let tokenProvider: AuthTokenProvider = {
  getAccessToken: () => null,
  refreshAccessToken: async () => null,
  onAuthFailure: () => {},
};

let inflightRefresh: Promise<string | null> | null = null;

export function configureAuthTokenProvider(provider: AuthTokenProvider): void {
  tokenProvider = provider;
}

async function performSingleFlightRefresh(): Promise<string | null> {
  if (!inflightRefresh) {
    inflightRefresh = tokenProvider.refreshAccessToken().finally(() => {
      inflightRefresh = null;
    });
  }
  return inflightRefresh;
}

export interface ApiRequestOptions extends RequestInit {
  skipAuth?: boolean;
  skipRefresh?: boolean;
}

async function parseErrorResponse(res: Response): Promise<ApiClientError> {
  try {
    const body = (await res.json()) as Partial<ErrorResponse>;
    return new ApiClientError(
      res.status,
      body.code ?? 'HTTP_ERROR',
      body.message ?? `Request failed with status ${res.status}`,
      body.fieldErrors ?? [],
      body.correlationId ?? null,
    );
  } catch {
    return new ApiClientError(res.status, 'HTTP_ERROR', `Request failed with status ${res.status}`);
  }
}

export async function apiRequest<T>(path: string, options: ApiRequestOptions = {}): Promise<T> {
  const { skipAuth = false, skipRefresh = false, headers: rawHeaders, ...rest } = options;

  const buildHeaders = (token: string | null): Headers => {
    const h = new Headers(rawHeaders);
    if (!h.has('Content-Type') && rest.body !== undefined && !(rest.body instanceof FormData)) {
      h.set('Content-Type', 'application/json');
    }
    if (!skipAuth && token) {
      h.set('Authorization', `Bearer ${token}`);
    }
    return h;
  };

  let res = await fetch(path, { ...rest, headers: buildHeaders(tokenProvider.getAccessToken()) });

  if (res.status === 401 && !skipAuth && !skipRefresh) {
    const freshToken = await performSingleFlightRefresh();
    if (freshToken) {
      res = await fetch(path, { ...rest, headers: buildHeaders(freshToken) });
    } else {
      tokenProvider.onAuthFailure();
      throw await parseErrorResponse(res);
    }
  }

  if (!res.ok) {
    throw await parseErrorResponse(res);
  }

  if (res.status === 204) {
    return undefined as T;
  }

  const text = await res.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

const TERMINAL_STATUSES = new Set<ExecutionStatus>([
  'COMPLETED',
  'COMPILE_ERROR',
  'WRONG_ANSWER',
  'RUNTIME_ERROR',
  'TIMEOUT',
  'SECURITY_VIOLATION',
]);

export function isTerminalExecutionStatus(status: ExecutionStatus): boolean {
  return TERMINAL_STATUSES.has(status);
}

export async function watchExecutionJob(
  jobId: string,
  onSnapshot: (job: ExecutionJobResponse) => void,
  signal?: AbortSignal,
): Promise<ExecutionJobResponse> {
  const token = tokenProvider.getAccessToken();
  try {
    const res = await fetch(`/api/v1/executions/${jobId}/events`, {
      headers: {
        Accept: 'text/event-stream',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      signal,
    });

    if (res.ok && res.body) {
      const reader = res.body.getReader();
      const decoder = new TextDecoder();
      let buffer = '';
      let lastSnapshot: ExecutionJobResponse | null = null;

      while (!signal?.aborted) {
        const { done, value } = await reader.read();
        if (done) {
          break;
        }
        buffer += decoder.decode(value, { stream: true });
        const events = buffer.split('\n\n');
        buffer = events.pop() ?? '';
        for (const chunk of events) {
          const dataLines = chunk
            .split('\n')
            .filter((line) => line.startsWith('data:'))
            .map((line) => line.slice(5).trim());
          if (dataLines.length > 0) {
            const payload = JSON.parse(dataLines.join('\n')) as ExecutionJobResponse;
            lastSnapshot = payload;
            onSnapshot(payload);
            if (isTerminalExecutionStatus(payload.status)) {
              return payload;
            }
          }
        }
      }
      if (lastSnapshot && isTerminalExecutionStatus(lastSnapshot.status)) {
        return lastSnapshot;
      }
    }
  } catch (err) {
    if (signal?.aborted) {
      throw err;
    }
    // Fall back seamlessly to HTTP polling below
  }

  while (!signal?.aborted) {
    const job = await apiRequest<ExecutionJobResponse>(`/api/v1/executions/${jobId}`, { signal });
    onSnapshot(job);
    if (isTerminalExecutionStatus(job.status)) {
      return job;
    }
    await new Promise<void>((resolve, reject) => {
      const timer = setTimeout(resolve, 650);
      signal?.addEventListener(
        'abort',
        () => {
          clearTimeout(timer);
          reject(new DOMException('Aborted', 'AbortError'));
        },
        { once: true },
      );
    });
  }

  throw new DOMException('Aborted', 'AbortError');
}
