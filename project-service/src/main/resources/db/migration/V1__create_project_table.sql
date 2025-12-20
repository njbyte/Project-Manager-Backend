CREATE TABLE projects (
  id BIGSERIAL PRIMARY KEY,
  name VARCHAR(255) NOT NULL,
  owner_id BIGINT NOT NULL,
  created_at TIMESTAMP,
  updated_at TIMESTAMP 
);
