import { useAdminStats } from "../../api/hooks/useTicketApi";
import { AuthCredentials } from "../../api/http/httpClient";
import { Card } from "../../components/ui/card";
import { Skeleton } from "../../components/ui/skeleton";

interface AdminStatsPanelProps {
  auth: AuthCredentials;
}

const priorityColors: Record<string, string> = {
  P0: "bg-rose-500",
  P1: "bg-orange-400",
  P2: "bg-sky-400",
  P3: "bg-slate-300"
};

const categoryColors: Record<string, string> = {
  BUG: "bg-rose-400",
  FEATURE_REQUEST: "bg-violet-400",
  BILLING: "bg-amber-400",
  ACCOUNT: "bg-sky-400",
  OTHER: "bg-slate-300"
};

function BarChart({ data, colors }: { data: Record<string, number>; colors: Record<string, string> }) {
  const max = Math.max(...Object.values(data), 1);
  return (
    <div className="space-y-2">
      {Object.entries(data).map(([label, value]) => (
        <div key={label} className="flex items-center gap-3">
          <span className="w-32 text-xs font-medium text-slate-600 text-right truncate">{label}</span>
          <div className="flex-1 h-5 rounded-full bg-slate-100 overflow-hidden">
            <div
              className={`h-full rounded-full transition-all duration-500 ${colors[label] ?? "bg-emerald-400"}`}
              style={{ width: `${(value / max) * 100}%`, minWidth: value > 0 ? "1rem" : "0" }}
            />
          </div>
          <span className="w-8 text-xs font-semibold text-ink text-right">{value}</span>
        </div>
      ))}
    </div>
  );
}

function StatCard({ label, value, accent }: { label: string; value: number | string; accent?: string }) {
  return (
    <div className="rounded-xl border border-line bg-white p-4 text-center">
      <p className={`text-2xl font-bold ${accent ?? "text-ink"}`}>{value}</p>
      <p className="mt-1 text-xs text-slate-500">{label}</p>
    </div>
  );
}

export function AdminStatsPanel({ auth }: AdminStatsPanelProps) {
  const statsQuery = useAdminStats(auth);

  if (statsQuery.isLoading) {
    return (
      <Card className="space-y-3">
        <Skeleton className="h-6 w-48" />
        <div className="grid grid-cols-2 gap-3 md:grid-cols-5">
          {Array.from({ length: 5 }).map((_, i) => (
            <Skeleton key={i} className="h-20 w-full" />
          ))}
        </div>
        <Skeleton className="h-32 w-full" />
      </Card>
    );
  }

  if (statsQuery.error || !statsQuery.data) {
    return (
      <Card className="space-y-3">
        <h3 className="text-base font-semibold text-ink">Dashboard Statistiche</h3>
        <p className="text-sm text-slate-500">Statistiche non disponibili al momento.</p>
      </Card>
    );
  }

  const stats = statsQuery.data;

  return (
    <Card className="space-y-4">
      <h3 className="text-base font-semibold text-ink">Dashboard Statistiche</h3>

      <div className="grid grid-cols-2 gap-3 md:grid-cols-5">
        <StatCard label="Totali" value={stats.totalTickets} />
        <StatCard label="Aperti" value={stats.openTickets} accent="text-amber-600" />
        <StatCard label="Triaged" value={stats.triagedTickets} accent="text-emerald-600" />
        <StatCard label="Risolti" value={stats.resolvedTickets} accent="text-sky-600" />
        <StatCard label="Chiusi" value={stats.closedTickets} accent="text-slate-500" />
      </div>

      <div className="grid gap-4 md:grid-cols-2">
        <div>
          <h4 className="mb-2 text-sm font-semibold uppercase tracking-[0.12em] text-slate-500">Per priorità</h4>
          <BarChart data={stats.ticketsByPriority} colors={priorityColors} />
        </div>
        <div>
          <h4 className="mb-2 text-sm font-semibold uppercase tracking-[0.12em] text-slate-500">Per categoria AI</h4>
          <BarChart data={stats.ticketsByCategory} colors={categoryColors} />
        </div>
      </div>

      <div className="flex flex-wrap gap-4 border-t border-line pt-3">
        <div className="text-sm text-slate-600">
          <span className="font-semibold text-ink">{stats.autoTriagedCount}</span> ticket triaged dall'AI
        </div>
        {stats.avgConfidence != null && (
          <div className="text-sm text-slate-600">
            Confidence media: <span className="font-semibold text-ink">{(stats.avgConfidence * 100).toFixed(0)}%</span>
          </div>
        )}
      </div>
    </Card>
  );
}
