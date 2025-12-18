CREATE TABLE tasks (
  id BIGSERIAL PRIMARY KEY,
  name VARCHAR(255) NOT NULL,
  content TEXT,
  status VARCHAR(20),
  user_id BIGINT NOT NULL,
  project_id BIGINT NOT NULL,
  created_at TIMESTAMP,
  updated_at TIMESTAMP 
);
