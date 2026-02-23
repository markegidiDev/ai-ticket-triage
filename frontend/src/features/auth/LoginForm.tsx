import { useState } from "react";
import { LogIn } from "lucide-react";
import { Button } from "../../components/ui/button";
import { Card } from "../../components/ui/card";
import { Input } from "../../components/ui/input";
import { AuthCredentials } from "../../api/http/httpClient";

interface LoginFormProps {
  onLogin: (credentials: AuthCredentials) => void;
  error?: string;
  loading?: boolean;
}

export function LoginForm({ onLogin, error, loading }: LoginFormProps) {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!username.trim() || !password.trim()) return;
    onLogin({ username: username.trim(), password: password.trim(), role: "USER" });
  }

  return (
    <div className="flex min-h-[60vh] items-center justify-center">
      <Card className="w-full max-w-sm space-y-4">
        <div className="text-center">
          <p className="text-xs uppercase tracking-[0.2em] text-slate-500">AI Ticket Triage</p>
          <h2 className="text-xl font-bold text-ink">Login</h2>
        </div>
        <form onSubmit={handleSubmit} className="space-y-3">
          <Input
            placeholder="Username"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            autoComplete="username"
            autoFocus
          />
          <Input
            type="password"
            placeholder="Password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            autoComplete="current-password"
          />
          {error && <p className="text-sm text-rose-600">{error}</p>}
          <Button type="submit" className="w-full gap-2" disabled={loading || !username.trim() || !password.trim()}>
            <LogIn className="h-4 w-4" />
            {loading ? "Accesso..." : "Accedi"}
          </Button>
        </form>
        <p className="text-center text-xs text-slate-400">Credenziali demo: user1/password oppure admin/password</p>
      </Card>
    </div>
  );
}
