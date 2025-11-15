CREATE TABLE project_members (
  user_id INT NOT NULL,     
  project_id INT NOT NULL REFERENCES projects(id) ON DELETE CASCADE,  
  added_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id, project_id)
);
