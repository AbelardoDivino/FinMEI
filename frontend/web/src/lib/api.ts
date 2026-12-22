/**
 * Cliente HTTP da API REST.
 *
 * - Tokens ficam em cookies HttpOnly definidos pelo backend (nunca lidos aqui).
 * - CSRF: o cookie `csrf_token` é legível e enviado no header X-CSRF-Token.
 * - Nenhum segredo é exposto neste módulo.
 */

const SAFE_METHODS = new Set(["GET", "HEAD", "OPTIONS"]);

/**
 * A API deve estar no MESMO HOST da página (cookies são escopados por host, não por porta).
 * Assim funciona tanto em localhost:3000 quanto em 127.0.0.1:3000.
 */
function apiBase(): string {
  const configured = process.env.NEXT_PUBLIC_API_URL;
  if (configured) return configured;
  if (typeof window !== "undefined") {
    return `${window.location.protocol}//${window.location.hostname}:8081/api/v1`;
  }
  return "http://127.0.0.1:8081/api/v1";
}

export class ApiError extends Error {
  constructor(
    message: string,
    public readonly code: string,
    public readonly status: number,
  ) {
    super(message);
    this.name = "ApiError";
  }
}

function readCsrfCookie(): string | null {
  if (typeof document === "undefined") return null;
  const match = document.cookie.match(/(?:^|;\s*)csrf_token=([^;]*)/);
  return match ? decodeURIComponent(match[1]) : null;
}

/** Deve ser chamado ao iniciar a aplicação para obter o cookie CSRF. */
/** URL completa para links de download (ex.: anexos). */
export function apiUrl(path: string): string {
  return `${apiBase()}${path}`;
}

/** Origem da API sem o prefixo /api/v1 (para links OAuth do navegador). */
export function apiOrigin(): string {
  return apiBase().replace(/\/api\/v1$/, "");
}

export async function bootstrapCsrf(): Promise<void> {
  await fetch(`${apiBase()}/auth/csrf`, { credentials: "include" });
}

export async function apiFetch<T>(path: string, init: RequestInit = {}): Promise<T> {
  const method = (init.method ?? "GET").toUpperCase();
  const headers = new Headers(init.headers);

  if (init.body !== undefined && !(init.body instanceof FormData) && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }
  if (!SAFE_METHODS.has(method)) {
    const csrf = readCsrfCookie();
    if (csrf) headers.set("X-CSRF-Token", csrf);
  }

  let response: Response;
  try {
    response = await fetch(`${apiBase()}${path}`, {
      ...init,
      method,
      headers,
      credentials: "include",
    });
  } catch {
    throw new ApiError("Não foi possível conectar ao servidor", "NETWORK_ERROR", 0);
  }

  const payload = (await response.json().catch(() => null)) as {
    data?: T;
    message?: string;
    error?: { code: string; message: string };
  } | null;

  if (!response.ok) {
    throw new ApiError(
      payload?.error?.message ?? "Não foi possível concluir a operação",
      payload?.error?.code ?? "UNKNOWN",
      response.status,
    );
  }
  return payload?.data as T;
}
