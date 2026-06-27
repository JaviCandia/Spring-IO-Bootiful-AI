DROP TABLE IF EXISTS vector_store;

CREATE TABLE IF NOT EXISTS dog
(
    id          SERIAL PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    description TEXT
);