CREATE TABLE payments (
    id bigint GENERATED ALWAYS AS IDENTITY (START WITH 21) PRIMARY KEY,
    account_id bigint NOT NULL,
    account_number varchar(20) NOT NULL,
    amount numeric(19, 2) NOT NULL CHECK (amount > 0),
    currency varchar(3) NOT NULL CHECK (currency IN ('AZN', 'USD', 'EUR')),
    description varchar(255),
    status varchar(20) NOT NULL CHECK (status IN ('PENDING', 'COMPLETED', 'FAILED')),
    created_at timestamp NOT NULL
);

CREATE INDEX payments_account_id_idx ON payments (account_id, id);
