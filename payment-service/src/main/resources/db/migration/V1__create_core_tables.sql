-- =========================================
-- MERCHANT
-- =========================================
CREATE TABLE merchant (
                          id                   VARCHAR(40)  PRIMARY KEY,
                          name                 VARCHAR(150) NOT NULL,
                          api_key_id           VARCHAR(60)  NOT NULL UNIQUE,
                          api_key_secret_hash  VARCHAR(200) NOT NULL,
                          webhook_url          VARCHAR(500),
                          webhook_secret       VARCHAR(200),
                          status               VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
                          created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
                          updated_at           TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- =========================================
-- PAYMENT ORDER
-- =========================================
CREATE TABLE payment_order (
                               id           VARCHAR(40)  PRIMARY KEY,
                               merchant_id  VARCHAR(40)  NOT NULL REFERENCES merchant(id),
                               amount       BIGINT       NOT NULL CHECK (amount > 0),
                               currency     CHAR(3)      NOT NULL,
                               receipt      VARCHAR(100),
                               status       VARCHAR(20)  NOT NULL,          -- CREATED, ATTEMPTED, PAID
                               created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
                               updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
                               CONSTRAINT uk_order_merchant_receipt UNIQUE (merchant_id, receipt)
);

CREATE INDEX idx_order_merchant ON payment_order(merchant_id);

-- =========================================
-- PAYMENT
-- =========================================
CREATE TABLE payment (
                         id                 VARCHAR(40)  PRIMARY KEY,
                         order_id           VARCHAR(40)  NOT NULL REFERENCES payment_order(id),
                         merchant_id        VARCHAR(40)  NOT NULL REFERENCES merchant(id),
                         amount             BIGINT       NOT NULL CHECK (amount > 0),
                         currency           CHAR(3)      NOT NULL,
                         status             VARCHAR(30)  NOT NULL,    -- CREATED, PENDING, AUTHORIZED, CAPTURED, FAILED ...
                         method             VARCHAR(20)  NOT NULL,    -- CARD (UPI later)
                         card_last4         CHAR(4),
                         card_network       VARCHAR(20),              -- VISA, MASTERCARD, RUPAY
                         bank_reference     VARCHAR(100),             -- reference returned by the bank
                         error_code         VARCHAR(50),
                         error_description  VARCHAR(255),
                         captured_amount    BIGINT       NOT NULL DEFAULT 0,
                         version            BIGINT       NOT NULL DEFAULT 0,   -- optimistic locking
                         authorized_at      TIMESTAMPTZ,
                         captured_at        TIMESTAMPTZ,
                         created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
                         updated_at         TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_payment_order    ON payment(order_id);
CREATE INDEX idx_payment_merchant ON payment(merchant_id);
CREATE INDEX idx_payment_status   ON payment(status);

-- =========================================
-- PAYMENT STATUS HISTORY (audit trail)
-- =========================================
CREATE TABLE payment_status_history (
                                        id           BIGSERIAL    PRIMARY KEY,
                                        payment_id   VARCHAR(40)  NOT NULL REFERENCES payment(id),
                                        from_status  VARCHAR(30),
                                        to_status    VARCHAR(30)  NOT NULL,
                                        reason       VARCHAR(255),
                                        changed_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_history_payment ON payment_status_history(payment_id);

-- =========================================
-- IDEMPOTENCY KEY
-- =========================================
CREATE TABLE idempotency_key (
                                 id               BIGSERIAL     PRIMARY KEY,
                                 merchant_id      VARCHAR(40)   NOT NULL REFERENCES merchant(id),
                                 idem_key         VARCHAR(100)  NOT NULL,
                                 request_path     VARCHAR(200)  NOT NULL,
                                 request_hash     VARCHAR(64)   NOT NULL,     -- SHA-256 of request body
                                 status           VARCHAR(20)   NOT NULL,     -- IN_PROGRESS, COMPLETED
                                 response_status  INT,
                                 response_body    TEXT,
                                 created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
                                 expires_at       TIMESTAMPTZ   NOT NULL,
                                 CONSTRAINT uk_idem_merchant_key UNIQUE (merchant_id, idem_key)
);