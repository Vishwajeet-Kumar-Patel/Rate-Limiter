CREATE TABLE rate_limit_policies (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    algorithm VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL,
    limit_value BIGINT NOT NULL,
    window_seconds BIGINT NOT NULL,
    capacity BIGINT NOT NULL,
    refill_rate DOUBLE PRECISION NOT NULL,
    leak_rate DOUBLE PRECISION NOT NULL,
    version BIGINT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
