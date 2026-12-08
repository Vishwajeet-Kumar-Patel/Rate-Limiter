CREATE TABLE api_credentials (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL REFERENCES managed_applications(id),
    name VARCHAR(80) NOT NULL,
    secret_hash VARCHAR(255) NOT NULL,
    key_prefix VARCHAR(12) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ
);

CREATE INDEX idx_api_credentials_application
    ON api_credentials (application_id, created_at DESC);
