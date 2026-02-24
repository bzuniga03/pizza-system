CREATE TABLE orders
(
    id         UUID PRIMARY KEY,
    pizza_type VARCHAR(32) NOT NULL,
    size       VARCHAR(32) NOT NULL,
    status     VARCHAR(32) NOT NULL,
    is_paid    BOOLEAN     NOT NULL DEFAULT FALSE,
    wf_run_id  VARCHAR(255),
    created_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_orders_wf_run_id ON orders (wf_run_id);

CREATE INDEX idx_orders_created_at ON orders (created_at DESC);
CREATE INDEX idx_orders_status ON orders (status);
