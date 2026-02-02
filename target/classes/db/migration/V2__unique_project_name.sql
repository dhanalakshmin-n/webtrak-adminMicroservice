-- Enforce unique project name (case-insensitive). No two projects may have the same name ignoring case.
-- If existing data has duplicate names (e.g. "WebTrak Portal" and "webtrak portal"), rename duplicates
-- by appending " (id: <id>)" so the unique index can be created.
WITH ranked AS (
  SELECT id, name, ROW_NUMBER() OVER (PARTITION BY LOWER(name) ORDER BY id) AS rn
  FROM admin_schema.projects
)
UPDATE admin_schema.projects p
SET name = p.name || ' (id: ' || p.id || ')'
FROM ranked r
WHERE p.id = r.id AND r.rn > 1;

CREATE UNIQUE INDEX idx_projects_name_lower ON admin_schema.projects (LOWER(name));
