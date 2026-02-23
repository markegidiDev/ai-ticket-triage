export interface AuthCredentials {
  username: string;
  password: string;
  role: "USER" | "ADMIN";
}

export class ApiError extends Error {
  status: number;
  payload: unknown;

  constructor(status: number, message: string, payload: unknown) {
    super(message);
    this.status = status;
    this.payload = payload;
  }
}

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";

export async function apiFetch<T>(
  path: string,
  options: RequestInit & { auth: AuthCredentials; query?: Record<string, string | number | boolean | undefined | null> }
): Promise<T> {
  const url = new URL(path, API_BASE_URL);
  if (options.query) {
    Object.entries(options.query).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== "") {
        url.searchParams.set(key, String(value));
      }
    });
  }

  const headers = new Headers(options.headers);
  headers.set("Content-Type", "application/json");
  headers.set("Authorization", `Basic ${btoa(`${options.auth.username}:${options.auth.password}`)}`);

  const response = await fetch(url, {
    ...options,
    headers
  });

  const contentType = response.headers.get("content-type");
  const body = contentType?.includes("application/json") ? await response.json() : await response.text();

  if (!response.ok) {
    const detail =
      typeof body === "object" && body && "detail" in (body as Record<string, unknown>)
        ? String((body as Record<string, unknown>).detail)
        : `HTTP ${response.status}`;
    throw new ApiError(response.status, detail, body);
  }
  return body as T;
}
