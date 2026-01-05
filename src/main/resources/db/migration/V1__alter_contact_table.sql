ALTER TABLE contact
    RENAME COLUMN date_annniversaire TO date_anniversaire;

ALTER TABLE contact
ALTER COLUMN date_anniversaire TYPE TIMESTAMP
USING date_anniversaire::TIMESTAMP;