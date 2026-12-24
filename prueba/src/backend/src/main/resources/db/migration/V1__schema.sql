CREATE TABLE quote (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    business_name  VARCHAR(120)   NOT NULL,
    business_type  VARCHAR(20)    NOT NULL,
    insured_value  DECIMAL(12, 2) NOT NULL,
    start_date     DATE           NOT NULL,
    annual_premium DECIMAL(12, 2) NOT NULL,
    valid_until    DATE           NOT NULL,
    created_by     VARCHAR(80)    NOT NULL,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    review_status  VARCHAR(20)    NOT NULL CHECK (review_status IN ('NOT_REQUIRED', 'PENDING', 'APPROVED', 'REJECTED')),
    review_reason  VARCHAR(300),
    reviewed_by    VARCHAR(80),
    reviewed_at    TIMESTAMP WITH TIME ZONE,
    review_comment VARCHAR(300)
);

CREATE SEQUENCE policy_number_seq;

CREATE TABLE policy (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    policy_number  VARCHAR(20)  NOT NULL UNIQUE,
    quote_id       BIGINT       NOT NULL UNIQUE REFERENCES quote (id), -- a quote becomes at most one policy
    business_name  VARCHAR(120) NOT NULL,
    business_type  VARCHAR(20)  NOT NULL,
    start_date     DATE         NOT NULL,
    end_date       DATE         NOT NULL,
    cancelled_from DATE
);

CREATE TABLE policy_version (
    policy_id      BIGINT         NOT NULL REFERENCES policy (id),
    number         INT            NOT NULL,
    effective_date DATE           NOT NULL,
    insured_value  DECIMAL(12, 2) NOT NULL,
    annual_premium DECIMAL(12, 2) NOT NULL,
    PRIMARY KEY (policy_id, number)
);

CREATE TABLE premium_movement (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    policy_id      BIGINT         NOT NULL REFERENCES policy (id),
    type           VARCHAR(20)    NOT NULL CHECK (type IN ('ISSUE', 'ENDORSEMENT', 'CANCELLATION')),
    effective_date DATE           NOT NULL,
    amount         DECIMAL(12, 2) NOT NULL,
    recorded_by    VARCHAR(80)    NOT NULL CHECK (TRIM(recorded_by) <> ''),
    recorded_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    reason         VARCHAR(300)   NOT NULL CHECK (TRIM(reason) <> '')
);

CREATE TRIGGER premium_movement_append_only BEFORE UPDATE, DELETE ON premium_movement
    FOR EACH ROW CALL 'com.northgate.policies.common.AppendOnlyTrigger';
CREATE TRIGGER policy_version_append_only BEFORE UPDATE, DELETE ON policy_version
    FOR EACH ROW CALL 'com.northgate.policies.common.AppendOnlyTrigger';
