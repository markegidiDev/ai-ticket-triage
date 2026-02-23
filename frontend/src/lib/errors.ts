import { ApiError } from "../api/http/httpClient";

function classifyGeminiIssue(raw: string): string | null {
  const message = raw.toLowerCase();

  if (
    message.includes("too_many_requests") ||
    message.includes("resource_exhausted") ||
    message.includes("quota") ||
    message.includes("429")
  ) {
    return "Gemini ha raggiunto il limite richieste (Too Many Requests). Riprova tra poco.";
  }

  if (
    message.includes("bad_request") ||
    message.includes("invalid_argument") ||
    message.includes("response_schema") ||
    message.includes("responseschema") ||
    message.includes("responsejsonschema") ||
    message.includes("400")
  ) {
    return "Gemini ha rifiutato la richiesta (Bad Request / schema non valido).";
  }

  if (message.includes("retryexhaustedexception") || message.includes("timeout")) {
    return "Gemini non ha risposto in tempo. Riprova tra poco.";
  }

  return null;
}

function toRawErrorText(error: unknown): string {
  if (error instanceof ApiError) {
    const payloadText = typeof error.payload === "string" ? error.payload : JSON.stringify(error.payload);
    return `${error.message} ${payloadText}`.trim();
  }
  if (error instanceof Error) {
    return error.message;
  }
  if (typeof error === "string") {
    return error;
  }
  return "";
}

export function toGeminiErrorToast(error: unknown): string | null {
  return classifyGeminiIssue(toRawErrorText(error));
}

export function extractGeminiAuditToast(metadata?: Record<string, unknown>): string | null {
  if (!metadata) {
    return null;
  }

  const mode = String(metadata.mode ?? "");
  if (mode !== "FALLBACK") {
    return null;
  }

  const validationErrors = metadata.validationErrors;
  let raw = "";
  if (Array.isArray(validationErrors) && validationErrors.length > 0) {
    raw = validationErrors.map((entry) => String(entry)).join(" | ");
  } else if (metadata.errorCode != null) {
    raw = String(metadata.errorCode);
  }

  return classifyGeminiIssue(raw) ?? "Triage AI in fallback: risposta Gemini non valida o non disponibile.";
}

export function toErrorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    if (error.status === 401) {
      return "Credenziali non valide. Usa l'account switcher.";
    }
    if (error.status === 403) {
      return "Permessi insufficienti per questa azione.";
    }
    const geminiIssue = toGeminiErrorToast(error);
    if (geminiIssue) {
      return geminiIssue;
    }
    return error.message;
  }
  const geminiIssue = toGeminiErrorToast(error);
  if (geminiIssue) {
    return geminiIssue;
  }
  if (error instanceof Error) {
    return error.message;
  }
  return "Errore inatteso.";
}
