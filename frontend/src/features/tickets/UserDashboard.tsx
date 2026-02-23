import { useEffect, useMemo, useRef, useState } from "react";
import { toast } from "sonner";
import { useCreateTicket, useMineTickets, useTicketDetail, useUserComment } from "../../api/hooks/useTicketApi";
import { AuthCredentials } from "../../api/http/httpClient";
import { Card } from "../../components/ui/card";
import { Button } from "../../components/ui/button";
import { Input } from "../../components/ui/input";
import { Textarea } from "../../components/ui/textarea";
import { PriorityBadge, StatusBadge } from "../../components/ui/domain-badges";
import { Skeleton } from "../../components/ui/skeleton";
import { extractGeminiAuditToast, toErrorMessage } from "../../lib/errors";

interface UserDashboardProps {
  auth: AuthCredentials;
}

export function UserDashboard({ auth }: UserDashboardProps) {
  const [selectedTicketId, setSelectedTicketId] = useState<string | null>(null);
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [comment, setComment] = useState("");
  const shownGeminiToastRef = useRef<string | null>(null);

  const mineQuery = useMineTickets(auth);
  const detailQuery = useTicketDetail(auth, selectedTicketId);
  const createMutation = useCreateTicket(auth);
  const commentMutation = useUserComment(auth);

  useEffect(() => {
    if (!selectedTicketId && mineQuery.data?.items.length) {
      setSelectedTicketId(mineQuery.data.items[0].id);
    }
  }, [mineQuery.data, selectedTicketId]);

  const selected = detailQuery.data;
  const empty = !mineQuery.data?.items.length;
  const sortedEvents = useMemo(() => selected?.auditEvents ?? [], [selected]);
  const comments = useMemo(() => {
    const unique = new Map<string, NonNullable<typeof selected>["comments"][number]>();
    (selected?.comments ?? []).forEach((item) => {
      if (!unique.has(item.id)) {
        unique.set(item.id, item);
      }
    });
    return Array.from(unique.values()).sort(
      (a, b) => new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime()
    );
  }, [selected?.comments]);

  useEffect(() => {
    if (!selected) return;
    const latestTriage = [...selected.auditEvents].reverse().find((event) => event.type === "TRIAGED");
    if (!latestTriage) return;

    const geminiToast = extractGeminiAuditToast(latestTriage.metadata);
    if (!geminiToast) return;

    const key = `${selected.id}:${latestTriage.id}`;
    if (shownGeminiToastRef.current === key) return;

    shownGeminiToastRef.current = key;
    toast.error(geminiToast);
  }, [selected]);

  function submitCreateTicket() {
    createMutation.mutate(
      { title, description, priority: "P2" },
      {
        onSuccess: (ticket) => {
          toast.success("Ticket creato");
          setTitle("");
          setDescription("");
          setSelectedTicketId(ticket.id);
          mineQuery.refetch();
        },
        onError: (error) => toast.error(toErrorMessage(error))
      }
    );
  }

  function submitComment() {
    if (!selectedTicketId || !comment.trim()) return;
    commentMutation.mutate(
      {
        ticketId: selectedTicketId,
        payload: { body: comment.trim() }
      },
      {
        onSuccess: () => {
          toast.success("Commento aggiunto");
          setComment("");
          detailQuery.refetch();
        },
        onError: (error) => toast.error(toErrorMessage(error))
      }
    );
  }

  return (
    <div className="grid gap-4 lg:grid-cols-[360px_1fr]">
      <div className="space-y-4">
        <Card className="space-y-3">
          <h3 className="text-base font-semibold text-ink">Create Ticket</h3>
          <Input placeholder="Titolo" value={title} onChange={(e) => setTitle(e.target.value)} />
          <Textarea
            rows={5}
            placeholder="Descrizione (minimo 20 caratteri)"
            value={description}
            onChange={(e) => setDescription(e.target.value)}
          />
          <Button
            type="button"
            disabled={createMutation.isPending || title.trim().length < 3 || description.trim().length < 20}
            onClick={submitCreateTicket}
            className="w-full"
          >
            {createMutation.isPending ? "Creazione..." : "Crea ticket"}
          </Button>
        </Card>

        <Card className="space-y-3">
          <h3 className="text-base font-semibold text-ink">I miei ticket</h3>
          {mineQuery.isLoading && (
            <div className="space-y-2">
              <Skeleton className="h-16 w-full" />
              <Skeleton className="h-16 w-full" />
            </div>
          )}
          {!mineQuery.isLoading && empty && <p className="text-sm text-slate-500">Nessun ticket ancora creato.</p>}
          {mineQuery.data?.items.map((ticket) => (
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
        {!selectedTicketId && <p className="text-sm text-slate-500">Seleziona un ticket per vedere il dettaglio.</p>}
        {detailQuery.isLoading && (
          <div className="space-y-2">
            <Skeleton className="h-8 w-2/3" />
            <Skeleton className="h-24 w-full" />
          </div>
        )}
        {detailQuery.error && <p className="text-sm text-rose-600">{toErrorMessage(detailQuery.error)}</p>}
        {selected && (
          <>
            <div className="space-y-2 border-b border-line pb-4">
              <h3 className="text-xl font-bold text-ink">{selected.title}</h3>
              <p className="text-sm text-slate-600">{selected.description}</p>
              <div className="flex flex-wrap gap-2">
                <StatusBadge status={selected.status} />
                <PriorityBadge priority={selected.priority} />
              </div>
            </div>

            <div>
              <h4 className="mb-2 text-sm font-semibold uppercase tracking-[0.12em] text-slate-500">AI Triage</h4>
              {selected.triageResult ? (
                <div className="rounded-xl border border-emerald-100 bg-emerald-50/50 p-3 text-sm">
                  <p className="font-medium text-ink">{selected.triageResult.summary}</p>
                  <p className="mt-1 text-slate-600">
                    {selected.triageResult.category} | {selected.triageResult.suggestedPriority} | assignee:{" "}
                    {selected.triageResult.suggestedAssignee}
                  </p>
                </div>
              ) : (
                <p className="text-sm text-slate-500">Nessun triage disponibile.</p>
              )}
            </div>

            <div>
              <h4 className="mb-2 text-sm font-semibold uppercase tracking-[0.12em] text-slate-500">Commenti</h4>
              <div className="max-h-48 space-y-2 overflow-auto pr-1">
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
              <div className="mt-3 flex gap-2">
                <Input value={comment} onChange={(e) => setComment(e.target.value)} placeholder="Aggiungi commento..." />
                <Button type="button" onClick={submitComment} disabled={commentMutation.isPending || !comment.trim()}>
                  Invia
                </Button>
              </div>
            </div>

            <div>
              <h4 className="mb-2 text-sm font-semibold uppercase tracking-[0.12em] text-slate-500">Audit Timeline</h4>
              <div className="space-y-2">
                {sortedEvents.map((event) => (
                  <div key={event.id} className="rounded-lg border border-line bg-slate-50 p-2 text-xs text-slate-700">
                    <strong>{event.type}</strong> by {event.actor} at {new Date(event.occurredAt).toLocaleString()}
                  </div>
                ))}
                {!sortedEvents.length && <p className="text-sm text-slate-500">Nessun evento audit.</p>}
              </div>
            </div>
          </>
        )}
      </Card>
    </div>
  );
}
