CREATE EXTENSION IF NOT EXISTS vector;

ALTER TABLE customers ADD COLUMN embedding vector;
