CREATE TABLE managed_applications (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    owner_email VARCHAR(254) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE managed_environments (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL REFERENCES managed_applications(id),
    name VARCHAR(80) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_application_environment_name UNIQUE (application_id, name)
);
