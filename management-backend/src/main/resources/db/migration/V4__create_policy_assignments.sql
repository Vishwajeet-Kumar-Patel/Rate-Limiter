CREATE TABLE policy_assignments (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL REFERENCES managed_applications(id),
    environment_id UUID REFERENCES managed_environments(id),
    policy_id UUID NOT NULL REFERENCES rate_limit_policies(id),
    endpoint_pattern VARCHAR(200) NOT NULL,
    key_strategy VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_policy_assignments_application
    ON policy_assignments (application_id, created_at);

CREATE INDEX idx_policy_assignments_policy
    ON policy_assignments (policy_id);
