import { useEffect, useMemo, useRef, useState } from "react";
import { toast } from "sonner";
import {
  useAdminComment,
  useAdminTickets,
  useAuditEvents,
  useDeleteTicket,
  usePatchTicket,
  useRunTriage,
  useTicketDetail
} from "../../api/hooks/useTicketApi";
import { AuthCredentials } from "../../api/http/httpClient";
import { Priority, TicketStatus } from "../../api/generated/openapi";
import { Button } from "../../components/ui/button";
import { Card } from "../../components/ui/card";
import { Input } from "../../components/ui/input";
import { Select } from "../../components/ui/select";
import { Skeleton } from "../../components/ui/skeleton";
import { Textarea } from "../../components/ui/textarea";
import { PriorityBadge, StatusBadge } from "../../components/ui/domain-badges";
import { extractGeminiAuditToast, toErrorMessage } from "../../lib/errors";
import { AdminStatsPanel } from "./AdminStatsPanel";

interface AdminDashboardProps {
  auth: AuthCredentials;
}

const statusOptions: Array<TicketStatus | ""> = ["", "NEW", "TRIAGED", "IN_REVIEW", "RESOLVED", "CLOSED"];
const priorityOptions: Array<Priority | ""> = ["", "P0", "P1", "P2", "P3"];

export function AdminDashboard({ auth }: AdminDashboardProps) {
  const [selectedTicketId, setSelectedTicketId] = useState<string | null>(null);
  const [statusFilter, setStatusFilter] = useState<string>("");
  const [priorityFilter, setPriorityFilter] = useState<string>("");
  const [tagFilter, setTagFilter] = useState("");
  const [assigneeFilter, setAssigneeFilter] = useState("");
  const [createdFrom, setCreatedFrom] = useState("");
  const [createdTo, setCreatedTo] = useState("");

  const [patchStatus, setPatchStatus] = useState<string>("");
  const [patchPriority, setPatchPriority] = useState<string>("");
  const [patchAssignee, setPatchAssignee] = useState("");
  const [patchSla, setPatchSla] = useState("");
  const [adminComment, setAdminComment] = useState("");
  const shownGeminiToastRef = useRef<string | null>(null);

  const adminTicketsQuery = useAdminTickets(auth, {
    status: statusFilter || undefined,
    priority: priorityFilter || undefined,
    tag: tagFilter || undefined,
    assignee: assigneeFilter || undefined,
    createdFrom: createdFrom ? new Date(createdFrom).toISOString() : undefined,
    createdTo: createdTo ? new Date(createdTo).toISOString() : undefined
  });
  const detailQuery = useTicketDetail(auth, selectedTicketId);
  const auditQuery = useAuditEvents(auth, selectedTicketId);
  const runTriageMutation = useRunTriage(auth);
  const patchMutation = usePatchTicket(auth);
  const deleteMutation = useDeleteTicket(auth);
  const adminCommentMutation = useAdminComment(auth);

  useEffect(() => {
    if (!selectedTicketId && adminTicketsQuery.data?.items.length) {
      setSelectedTicketId(adminTicketsQuery.data.items[0].id);
    }
  }, [adminTicketsQuery.data, selectedTicketId]);

  const detail = detailQuery.data;
  const auditEvents = useMemo(() => auditQuery.data ?? detail?.auditEvents ?? [], [auditQuery.data, detail?.auditEvents]);
  const comments = useMemo(() => {
    const unique = new Map<string, NonNullable<typeof detail>["comments"][number]>();
    (detail?.comments ?? []).forEach((item) => {
      if (!unique.has(item.id)) {
        unique.set(item.id, item);
      }
    });
    return Array.from(unique.values()).sort(
      (a, b) => new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime()
    );
  }, [detail?.comments]);

  useEffect(() => {
    if (!detail) return;
    const latestTriage = [...auditEvents].reverse().find((event) => event.type === "TRIAGED");
    if (!latestTriage) return;

    const geminiToast = extractGeminiAuditToast(latestTriage.metadata);
    if (!geminiToast) return;

    const key = `${detail.id}:${latestTriage.id}`;
    if (shownGeminiToastRef.current === key) return;

    shownGeminiToastRef.current = key;
    toast.error(geminiToast);
  }, [auditEvents, detail]);

  function applyPatch() {
    if (!selectedTicketId) return;
    patchMutation.mutate(
      {
        ticketId: selectedTicketId,
        payload: {
          status: (patchStatus as TicketStatus) || undefined,
          priority: (patchPriority as Priority) || undefined,
          assignee: patchAssignee || undefined,
          slaDueAt: patchSla ? new Date(patchSla).toISOString() : undefined
        }
      },
      {
        onSuccess: () => {
          toast.success("Ticket aggiornato");
          adminTicketsQuery.refetch();
        },
        onError: (error) => toast.error(toErrorMessage(error))
      }
    );
  }

  function runTriage() {
    if (!selectedTicketId) return;
    runTriageMutation.mutate(selectedTicketId, {
      onSuccess: (triage) => {
        if (triage.model !== "fallback") {
          toast.success("Triage completato");
        }
        detailQuery.refetch();
        auditQuery.refetch();
        adminTicketsQuery.refetch();
      },
      onError: (error) => toast.error(toErrorMessage(error))
    });
  }

  function submitAdminComment() {
    if (!selectedTicketId || !adminComment.trim()) return;
    adminCommentMutation.mutate(
      { ticketId: selectedTicketId, payload: { body: adminComment.trim() } },
      {
        onSuccess: () => {
          toast.success("Commento admin aggiunto");
          setAdminComment("");
          detailQuery.refetch();
          auditQuery.refetch();
        },
        onError: (error) => toast.error(toErrorMessage(error))
      }
    );
  }

  function removeTicket() {
    if (!selectedTicketId) return;
    if (!window.confirm("Delete ticket permanently?")) return;
    deleteMutation.mutate(selectedTicketId, {
      onSuccess: () => {
        toast.success("Ticket eliminato");
        setSelectedTicketId(null);
        adminTicketsQuery.refetch();
      },
      onError: (error) => toast.error(toErrorMessage(error))
    });
  }

  return (
    <div className="space-y-4">
      <AdminStatsPanel auth={auth} />
      <div className="grid gap-4 lg:grid-cols-[390px_1fr]">
      <div className="space-y-4">
        <Card className="space-y-3">
          <h3 className="text-base font-semibold text-ink">Filtri Admin</h3>
          <div className="grid grid-cols-2 gap-2">
            <Select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
              {statusOptions.map((status) => (
                <option key={status || "all-status"} value={status}>
                  {status || "All status"}
                </option>
              ))}
            </Select>
            <Select value={priorityFilter} onChange={(e) => setPriorityFilter(e.target.value)}>
              {priorityOptions.map((priority) => (
                <option key={priority || "all-priority"} value={priority}>
                  {priority || "All priority"}
                </option>
              ))}
            </Select>
          </div>
          <Input placeholder="Tag" value={tagFilter} onChange={(e) => setTagFilter(e.target.value)} />
          <Input placeholder="Assignee" value={assigneeFilter} onChange={(e) => setAssigneeFilter(e.target.value)} />
          <div className="grid grid-cols-2 gap-2">
            <Input type="datetime-local" value={createdFrom} onChange={(e) => setCreatedFrom(e.target.value)} />
            <Input type="datetime-local" value={createdTo} onChange={(e) => setCreatedTo(e.target.value)} />
          </div>
          <Button type="button" variant="secondary" onClick={() => adminTicketsQuery.refetch()} className="w-full">
            Applica filtri
          </Button>
        </Card>

        <Card className="space-y-3">
          <h3 className="text-base font-semibold text-ink">Tutti i ticket</h3>
          {adminTicketsQuery.isLoading && (
            <div className="space-y-2">
              <Skeleton className="h-16 w-full" />
              <Skeleton className="h-16 w-full" />
            </div>
          )}
          {adminTicketsQuery.data?.items.map((ticket) => (
            <button
              key={ticket.id}
              type="button"
              className={`w-full rounded-xl border p-3 text-left transition ${
                selectedTicketId === ticket.id ? "border-accent bg-emerald-50/30" : "border-line bg-white hover:bg-slate-50"
              }`}
              onClick={() => setSelectedTicketId(ticket.id)}
            >
              <p className="text-sm font-semibold text-ink">{ticket.title}</p>
              <div className="mt-2 flex flex-wrap gap-2">
                <StatusBadge status={ticket.status} />
                <PriorityBadge priority={ticket.priority} />
              </div>
            </button>
          ))}
        </Card>
      </div>

      <Card className="space-y-4">
        {!detail && !detailQuery.isLoading && <p className="text-sm text-slate-500">Seleziona un ticket dalla lista.</p>}
        {detailQuery.isLoading && (
          <div className="space-y-2">
            <Skeleton className="h-8 w-2/3" />
            <Skeleton className="h-24 w-full" />
          </div>
        )}
        {detailQuery.error && <p className="text-sm text-rose-600">{toErrorMessage(detailQuery.error)}</p>}
        {detail && (
          <>
            <div className="space-y-2 border-b border-line pb-3">
              <h3 className="text-xl font-bold text-ink">{detail.title}</h3>
              <p className="text-sm text-slate-600">{detail.description}</p>
              <div className="flex flex-wrap gap-2">
                <StatusBadge status={detail.status} />
                <PriorityBadge priority={detail.priority} />
              </div>
            </div>

            <div className="flex flex-wrap gap-2">
              <Button type="button" onClick={runTriage} disabled={runTriageMutation.isPending}>
                {runTriageMutation.isPending ? "Triaging..." : "Run Triage"}
              </Button>
              <Button type="button" variant="danger" onClick={removeTicket} disabled={deleteMutation.isPending}>
                Delete
              </Button>
            </div>

            <div>
              <h4 className="mb-2 text-sm font-semibold uppercase tracking-[0.12em] text-slate-500">AI Triage</h4>
              {detail.triageResult ? (
                <div className="rounded-xl border border-emerald-100 bg-emerald-50/50 p-3 text-sm space-y-1">
                  <p className="font-medium text-ink">{detail.triageResult.summary}</p>
                  <p className="text-slate-600">
                    <span className="font-semibold">Category:</span> {detail.triageResult.category}
                  </p>
                  <p className="text-slate-600">
                    <span className="font-semibold">Suggested priority:</span> {detail.triageResult.suggestedPriority}
                  </p>
                  <p className="text-slate-600">
                    <span className="font-semibold">Suggested assignee:</span> {detail.triageResult.suggestedAssignee}
                  </p>
                </div>
              ) : (
                <p className="text-sm text-slate-500">Nessun triage disponibile. Clicca &quot;Run Triage&quot; per avviare l&apos;analisi AI.</p>
              )}
            </div>

            <div className="grid gap-2 md:grid-cols-2">
              <Select value={patchStatus} onChange={(e) => setPatchStatus(e.target.value)}>
                {statusOptions.map((status) => (
                  <option key={status || "patch-status-all"} value={status}>
                    {status || "Keep current status"}
                  </option>
                ))}
              </Select>
              <Select value={patchPriority} onChange={(e) => setPatchPriority(e.target.value)}>
                {priorityOptions.map((priority) => (
                  <option key={priority || "patch-priority-all"} value={priority}>
                    {priority || "Keep current priority"}
                  </option>
                ))}
              </Select>
              <Input placeholder="Assignee" value={patchAssignee} onChange={(e) => setPatchAssignee(e.target.value)} />
              <Input type="datetime-local" value={patchSla} onChange={(e) => setPatchSla(e.target.value)} />
            </div>
            <Button type="button" variant="secondary" onClick={applyPatch} disabled={patchMutation.isPending}>
              {patchMutation.isPending ? "Updating..." : "Patch ticket"}
            </Button>

            <div>
              <h4 className="mb-2 text-sm font-semibold uppercase tracking-[0.12em] text-slate-500">Commenti</h4>
              <div className="max-h-40 space-y-2 overflow-auto pr-1">
                {comments.map((item) => (
                  <div key={item.id} className="rounded-lg border border-line p-2 text-sm">
                    <p className="font-semibold text-ink">
                      {item.author} <span className="text-xs text-slate-500">({item.authorRole})</span>
                    </p>
                    <p className="text-slate-700">{item.body}</p>
                  </div>
                ))}
                {!comments.length && <p className="text-sm text-slate-500">Nessun commento.</p>}
              </div>
            </div>

            <div>
              <h4 className="mb-2 text-sm font-semibold uppercase tracking-[0.12em] text-slate-500">Admin comment</h4>
              <div className="flex gap-2">
                <Textarea
                  rows={2}
                  placeholder="Commento interno..."
                  value={adminComment}
                  onChange={(e) => setAdminComment(e.target.value)}
                />
                <Button type="button" onClick={submitAdminComment} disabled={adminCommentMutation.isPending || !adminComment.trim()}>
                  Invia
                </Button>
              </div>
            </div>

            <div>
              <h4 className="mb-2 text-sm font-semibold uppercase tracking-[0.12em] text-slate-500">Audit</h4>
              <div className="max-h-44 space-y-2 overflow-auto pr-1">
                {auditEvents.map((event) => (
                  <div key={event.id} className="rounded-lg border border-line bg-slate-50 p-2 text-xs text-slate-700">
                    <strong>{event.type}</strong> by {event.actor} at {new Date(event.occurredAt).toLocaleString()}
                  </div>
                ))}
                {!auditEvents.length && <p className="text-sm text-slate-500">Nessun evento audit disponibile.</p>}
              </div>
            </div>
          </>
        )}
      </Card>
    </div>
    </div>
  );
}
