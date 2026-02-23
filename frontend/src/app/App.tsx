import { useState } from "react";
import { Toaster } from "sonner";
import { LoginForm } from "../features/auth/LoginForm";
import { UserDashboard } from "../features/tickets/UserDashboard";
import { AdminDashboard } from "../features/admin/AdminDashboard";
import { Badge } from "../components/ui/badge";
import { Button } from "../components/ui/button";
import { AuthCredentials, apiFetch } from "../api/http/httpClient";
import { LogOut } from "lucide-react";

const AUTH_STORAGE_KEY = "ai-ticket-triage-auth";

function loadStoredAuth(): AuthCredentials | null {
  try {
    const raw = localStorage.getItem(AUTH_STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    if (parsed.username && parsed.password && parsed.role) return parsed as AuthCredentials;
  } catch {
    /* ignore */
  }
  return null;
}

export default function App() {
  const [auth, setAuth] = useState<AuthCredentials | null>(loadStoredAuth);
  const [loginError, setLoginError] = useState<string>();
  const [loginLoading, setLoginLoading] = useState(false);

  async function handleLogin(credentials: AuthCredentials) {
    setLoginError(undefined);
    setLoginLoading(true);
    try {
      // Validate credentials by hitting a lightweight endpoint.
      // The GET /tickets?mine=true will return 401 if creds are wrong.
      await apiFetch("/tickets?mine=true&page=0&size=1", { method: "GET", auth: credentials });
      // If we got here, credentials are valid. Determine role from response or from a second call.
      // Try admin endpoint — if it works, user is admin.
      let role: "USER" | "ADMIN" = "USER";
      try {
        await apiFetch("/admin/tickets?page=0&size=1", { method: "GET", auth: { ...credentials, role: "ADMIN" } });
        role = "ADMIN";
      } catch {
        role = "USER";
      }
      const authed: AuthCredentials = { ...credentials, role };
      localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(authed));
      setAuth(authed);
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : "Credenziali non valide";
      setLoginError(msg);
    } finally {
      setLoginLoading(false);
    }
  }

  function handleLogout() {
    localStorage.removeItem(AUTH_STORAGE_KEY);
    setAuth(null);
  }

  return (
    <div className="relative min-h-screen overflow-hidden bg-canvas px-4 py-6 text-ink md:px-8">
      <div className="pointer-events-none absolute -right-28 -top-24 h-96 w-96 rounded-full bg-emerald-100 blur-3xl" />
      <div className="pointer-events-none absolute -left-24 bottom-0 h-72 w-72 rounded-full bg-sky-100 blur-3xl" />

      {!auth ? (
        <LoginForm onLogin={handleLogin} error={loginError} loading={loginLoading} />
      ) : (
        <div className="relative mx-auto flex w-full max-w-7xl flex-col gap-4">
          <header className="rounded-2xl border border-line bg-white/90 p-5 shadow-card backdrop-blur">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <p className="text-xs uppercase tracking-[0.22em] text-slate-500">AI Ticket Triage</p>
                <h1 className="text-2xl font-bold">Support Dashboard</h1>
              </div>
              <div className="flex items-center gap-3">
                <Badge className="bg-emerald-50 text-emerald-700 border-emerald-200">
                  {auth.username} — {auth.role}
                </Badge>
                <Button type="button" variant="ghost" onClick={handleLogout} className="gap-1.5 text-slate-500">
                  <LogOut className="h-4 w-4" />
                  Esci
                </Button>
              </div>
            </div>
          </header>

          {auth.role === "USER" ? <UserDashboard auth={auth} /> : <AdminDashboard auth={auth} />}
        </div>
      )}

      <Toaster richColors position="top-right" />
    </div>
  );
}
