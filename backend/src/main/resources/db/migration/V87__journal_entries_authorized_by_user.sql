-- Siapa yang mengotorisasi jurnal (otorisasi SETUJU); null = tanpa otor / sistem / legacy

ALTER TABLE journal_entries
    ADD COLUMN IF NOT EXISTS authorized_by_user_id BIGINT NULL REFERENCES users (id);

CREATE INDEX IF NOT EXISTS idx_journal_entries_authorized_by
    ON journal_entries (authorized_by_user_id);
