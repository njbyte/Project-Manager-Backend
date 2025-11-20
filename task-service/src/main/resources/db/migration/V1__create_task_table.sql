CREATE TABLE tasks (
  id SERIAL PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  content TEXT,
  status VARCHAR(20),
  user_id INT NOT NULL,
  project_id INT NOT NULL,
  created_at TIMESTAMP,
  updated_at TIMESTAMP 
);
