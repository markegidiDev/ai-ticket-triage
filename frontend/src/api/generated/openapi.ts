export type Priority = "P0" | "P1" | "P2" | "P3";
export type TicketStatus = "NEW" | "TRIAGED" | "IN_REVIEW" | "RESOLVED" | "CLOSED";
export type AuthorRole = "USER" | "ADMIN";
export type AuditType = "CREATED" | "TRIAGED" | "COMMENT_ADDED" | "STATUS_CHANGED" | "ASSIGNED" | "DELETED";
export type TriageCategory = "BILLING" | "BUG" | "FEATURE_REQUEST" | "ACCOUNT" | "OTHER";

export interface CreateTicketRequest {
  title: string;
  description: string;
  priority?: Priority;
}

export interface PatchTicketRequest {
  status?: TicketStatus;
  priority?: Priority;
  assignee?: string;
  slaDueAt?: string;
}

export interface AddCommentRequest {
  body: string;
}

export interface TicketListItemResponse {
  id: string;
  title: string;
  status: TicketStatus;
  priority: Priority;
  assignedTo?: string;
  slaDueAt: string;
  createdAt: string;
  updatedAt: string;
}

export interface CommentResponse {
  id: string;
  author: string;
  authorRole: AuthorRole;
  body: string;
  createdAt: string;
}

export interface TriageResponse {
  id: string;
  model: string;
  summary: string;
  category: TriageCategory;
  suggestedPriority: Priority;
  suggestedAssignee: string;
  tags: string[];
  confidence: number;
  createdAt: string;
}

export interface AuditEventResponse {
  id: string;
  type: AuditType;
  actor: string;
  occurredAt: string;
  metadata?: Record<string, unknown>;
}

export interface TicketDetailResponse {
  id: string;
  title: string;
  description: string;
  status: TicketStatus;
  priority: Priority;
  slaDueAt: string;
  createdAt: string;
  updatedAt: string;
  createdBy: string;
  assignedTo?: string;
  tags: string[];
  comments: CommentResponse[];
  triageResult?: TriageResponse;
  auditEvents: AuditEventResponse[];
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface AdminTicketListResponse {
  items: TicketListItemResponse[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface AdminStatsResponse {
  totalTickets: number;
  openTickets: number;
  triagedTickets: number;
  resolvedTickets: number;
  closedTickets: number;
  ticketsByPriority: Record<string, number>;
  ticketsByCategory: Record<string, number>;
  avgConfidence: number | null;
  autoTriagedCount: number;
}
