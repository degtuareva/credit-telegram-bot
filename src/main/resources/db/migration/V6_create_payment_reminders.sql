CREATE TABLE payment_reminders(
    id BIGSERIAL PRIMARY KEY ,
    user_id BIGINT NOT NULL REFERENCES users(id),
    amount NUMERIC(19,2) NOT NULL,
    reminder_date TIMESTAMP NOT NULL ,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);