import { Priority, TicketStatus } from "../../api/generated/openapi";
import { Badge } from "./badge";

export function StatusBadge({ status }: { status: TicketStatus }) {
  const color =
    status === "NEW"
      ? "bg-blue-50 text-blue-700 border-blue-200"
      : status === "TRIAGED"
        ? "bg-emerald-50 text-emerald-700 border-emerald-200"
        : status === "IN_REVIEW"
          ? "bg-amber-50 text-amber-700 border-amber-200"
          : status === "RESOLVED"
            ? "bg-slate-100 text-slate-700 border-slate-300"
            : "bg-zinc-100 text-zinc-700 border-zinc-300";
  return <Badge className={color}>{status}</Badge>;
}

export function PriorityBadge({ priority }: { priority: Priority }) {
  const color =
    priority === "P0"
      ? "bg-rose-50 text-rose-700 border-rose-200"
      : priority === "P1"
        ? "bg-orange-50 text-orange-700 border-orange-200"
        : priority === "P2"
          ? "bg-cyan-50 text-cyan-700 border-cyan-200"
          : "bg-violet-50 text-violet-700 border-violet-200";
  return <Badge className={color}>{priority}</Badge>;
}
