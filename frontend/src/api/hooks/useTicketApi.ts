import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  addAdminComment,
  addUserComment,
  AdminTicketFilters,
  createTicket,
  deleteAdminTicket,
  getAdminStats,
  getAuditEvents,
  getTicket,
  listAdminTickets,
  listMineTickets,
  patchAdminTicket,
  runTriage
} from "../generated/client";
import { AddCommentRequest, CreateTicketRequest, PatchTicketRequest } from "../generated/openapi";
import { AuthCredentials } from "../http/httpClient";

export function useMineTickets(auth: AuthCredentials, page = 0, size = 20) {
  return useQuery({
    queryKey: ["mine-tickets", auth.username, page, size],
    queryFn: () => listMineTickets(auth, page, size)
  });
}

export function useAdminTickets(auth: AuthCredentials, filters: AdminTicketFilters) {
  return useQuery({
    queryKey: ["admin-tickets", auth.username, filters],
    queryFn: () => listAdminTickets(auth, filters)
  });
}

export function useTicketDetail(auth: AuthCredentials, ticketId: string | null) {
  return useQuery({
    queryKey: ["ticket-detail", auth.username, ticketId],
    queryFn: () => getTicket(auth, ticketId as string),
    enabled: Boolean(ticketId),
    refetchInterval: ticketId ? 4000 : false
  });
}

export function useAuditEvents(auth: AuthCredentials, ticketId: string | null) {
  return useQuery({
    queryKey: ["audit-events", auth.username, ticketId],
    queryFn: () => getAuditEvents(auth, ticketId as string),
    enabled: Boolean(ticketId) && auth.role === "ADMIN"
  });
}

export function useCreateTicket(auth: AuthCredentials) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: CreateTicketRequest) => createTicket(auth, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["mine-tickets", auth.username] });
    }
  });
}

export function useUserComment(auth: AuthCredentials) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ ticketId, payload }: { ticketId: string; payload: AddCommentRequest }) =>
      addUserComment(auth, ticketId, payload),
    onSuccess: (_data, variables) => {
      queryClient.invalidateQueries({ queryKey: ["ticket-detail", auth.username, variables.ticketId] });
    }
  });
}

export function useAdminComment(auth: AuthCredentials) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ ticketId, payload }: { ticketId: string; payload: AddCommentRequest }) =>
      addAdminComment(auth, ticketId, payload),
    onSuccess: (_data, variables) => {
      queryClient.invalidateQueries({ queryKey: ["ticket-detail", auth.username, variables.ticketId] });
      queryClient.invalidateQueries({ queryKey: ["audit-events", auth.username, variables.ticketId] });
    }
  });
}

export function useRunTriage(auth: AuthCredentials) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (ticketId: string) => runTriage(auth, ticketId),
    onSuccess: (_data, ticketId) => {
      queryClient.invalidateQueries({ queryKey: ["ticket-detail", auth.username, ticketId] });
      queryClient.invalidateQueries({ queryKey: ["audit-events", auth.username, ticketId] });
      queryClient.invalidateQueries({ queryKey: ["admin-tickets", auth.username] });
    }
  });
}

export function usePatchTicket(auth: AuthCredentials) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ ticketId, payload }: { ticketId: string; payload: PatchTicketRequest }) =>
      patchAdminTicket(auth, ticketId, payload),
    onSuccess: (_data, variables) => {
      queryClient.invalidateQueries({ queryKey: ["ticket-detail", auth.username, variables.ticketId] });
      queryClient.invalidateQueries({ queryKey: ["audit-events", auth.username, variables.ticketId] });
      queryClient.invalidateQueries({ queryKey: ["admin-tickets", auth.username] });
    }
  });
}

export function useDeleteTicket(auth: AuthCredentials) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (ticketId: string) => deleteAdminTicket(auth, ticketId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["admin-tickets", auth.username] });
    }
  });
}

export function useAdminStats(auth: AuthCredentials) {
  return useQuery({
    queryKey: ["admin-stats", auth.username],
    queryFn: () => getAdminStats(auth),
    enabled: auth.role === "ADMIN",
    retry: 1,
    refetchOnWindowFocus: false
  });
}
