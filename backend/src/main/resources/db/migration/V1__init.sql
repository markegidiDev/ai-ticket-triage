CREATE TABLE tickets (
    id UUID PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    status VARCHAR(20) NOT NULL,
    priority VARCHAR(10) NOT NULL,
    sla_due_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by VARCHAR(80) NOT NULL,
    assigned_to VARCHAR(80)
);

CREATE TABLE tags (
    id UUID PRIMARY KEY,
    name VARCHAR(30) NOT NULL UNIQUE
);

CREATE TABLE ticket_tags (
    ticket_id UUID NOT NULL,
    tag_id UUID NOT NULL,
    PRIMARY KEY (ticket_id, tag_id),
    CONSTRAINT fk_ticket_tags_ticket FOREIGN KEY (ticket_id) REFERENCES tickets(id) ON DELETE CASCADE,
    CONSTRAINT fk_ticket_tags_tag FOREIGN KEY (tag_id) REFERENCES tags(id) ON DELETE CASCADE
);

CREATE TABLE ticket_comments (
    id UUID PRIMARY KEY,
    ticket_id UUID NOT NULL,
    author VARCHAR(80) NOT NULL,
    author_role VARCHAR(10) NOT NULL,
    body TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_ticket_comment_ticket FOREIGN KEY (ticket_id) REFERENCES tickets(id) ON DELETE CASCADE
);

CREATE TABLE triage_results (
    id UUID PRIMARY KEY,
    ticket_id UUID NOT NULL UNIQUE,
    model VARCHAR(100) NOT NULL,
    summary TEXT NOT NULL,
    category VARCHAR(20) NOT NULL,
    suggested_priority VARCHAR(10) NOT NULL,
    suggested_assignee VARCHAR(80) NOT NULL,
    confidence DOUBLE PRECISION NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    raw_response_json JSONB,
    CONSTRAINT fk_triage_ticket FOREIGN KEY (ticket_id) REFERENCES tickets(id) ON DELETE CASCADE
);

CREATE TABLE triage_result_tags (
    triage_result_id UUID NOT NULL,
    tag VARCHAR(30) NOT NULL,
    CONSTRAINT fk_triage_result_tags FOREIGN KEY (triage_result_id) REFERENCES triage_results(id) ON DELETE CASCADE
);

CREATE TABLE assignments (
    id UUID PRIMARY KEY,
    ticket_id UUID NOT NULL,
    assignee VARCHAR(80) NOT NULL,
    assigned_at TIMESTAMPTZ NOT NULL,
    assigned_by VARCHAR(10) NOT NULL
);

CREATE TABLE audit_events (
    id UUID PRIMARY KEY,
    ticket_id UUID NOT NULL,
    type VARCHAR(30) NOT NULL,
    actor VARCHAR(80) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_tickets_status ON tickets(status);
CREATE INDEX idx_tickets_priority ON tickets(priority);
CREATE INDEX idx_tickets_created_by ON tickets(created_by);
CREATE INDEX idx_tickets_created_at ON tickets(created_at);
CREATE INDEX idx_tickets_assigned_to ON tickets(assigned_to);
CREATE INDEX idx_ticket_tags_tag_id ON ticket_tags(tag_id);
CREATE INDEX idx_audit_events_ticket_occurred ON audit_events(ticket_id, occurred_at);
