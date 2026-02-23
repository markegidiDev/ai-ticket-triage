import { apiFetch, AuthCredentials } from "../http/httpClient";
import {
  AddCommentRequest,
  AdminStatsResponse,
  AdminTicketListResponse,
  AuditEventResponse,
  CreateTicketRequest,
  PageResponse,
  PatchTicketRequest,
  TicketDetailResponse,
  TicketListItemResponse,
  TriageResponse
} from "./openapi";

export interface AdminTicketFilters {
  status?: string;
  priority?: string;
  createdFrom?: string;
  createdTo?: string;
  tag?: string;
  assignee?: string;
  page?: number;
  size?: number;
  sort?: string;
}

export function createTicket(auth: AuthCredentials, payload: CreateTicketRequest) {
  return apiFetch<TicketDetailResponse>("/tickets", {
    method: "POST",
    auth,
    body: JSON.stringify(payload)
  });
}

export function getTicket(auth: AuthCredentials, ticketId: string) {
  return apiFetch<TicketDetailResponse>(`/tickets/${ticketId}`, {
    method: "GET",
    auth
  });
}

export function listMineTickets(auth: AuthCredentials, page = 0, size = 20) {
  return apiFetch<PageResponse<TicketListItemResponse>>("/tickets", {
    method: "GET",
    auth,
    query: {
      mine: true,
      page,
      size,
      sort: "createdAt,desc"
    }
  });
}

export function addUserComment(auth: AuthCredentials, ticketId: string, payload: AddCommentRequest) {
  return apiFetch(`/tickets/${ticketId}/comments`, {
    method: "POST",
    auth,
    body: JSON.stringify(payload)
  });
}

export function listAdminTickets(auth: AuthCredentials, filters: AdminTicketFilters) {
  return apiFetch<AdminTicketListResponse>("/admin/tickets", {
    method: "GET",
    auth,
    query: {
      status: filters.status,
      priority: filters.priority,
      createdFrom: filters.createdFrom,
      createdTo: filters.createdTo,
      tag: filters.tag,
      assignee: filters.assignee,
      page: filters.page ?? 0,
      size: filters.size ?? 20,
      sort: filters.sort ?? "createdAt,desc"
    }
  });
}

export function patchAdminTicket(auth: AuthCredentials, ticketId: string, payload: PatchTicketRequest) {
  return apiFetch<TicketDetailResponse>(`/admin/tickets/${ticketId}`, {
    method: "PATCH",
    auth,
    body: JSON.stringify(payload)
  });
}

export function deleteAdminTicket(auth: AuthCredentials, ticketId: string) {
  return apiFetch<void>(`/admin/tickets/${ticketId}`, {
    method: "DELETE",
    auth
  });
}

export function addAdminComment(auth: AuthCredentials, ticketId: string, payload: AddCommentRequest) {
  return apiFetch(`/admin/tickets/${ticketId}/comments`, {
    method: "POST",
    auth,
    body: JSON.stringify(payload)
  });
}

export function runTriage(auth: AuthCredentials, ticketId: string) {
  return apiFetch<TriageResponse>(`/tickets/${ticketId}/triage`, {
    method: "POST",
    auth
  });
}

export function getAuditEvents(auth: AuthCredentials, ticketId: string) {
  return apiFetch<AuditEventResponse[]>(`/admin/tickets/${ticketId}/audit`, {
    method: "GET",
    auth
  });
}

export function getAdminStats(auth: AuthCredentials) {
  return apiFetch<AdminStatsResponse>("/admin/tickets/stats", {
    method: "GET",
    auth
  });
}
