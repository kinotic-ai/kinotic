-- When each application and project was created; one created before this column existed has none.
ALTER TABLE kinotic_application ADD COLUMN created DATE;
ALTER TABLE kinotic_project ADD COLUMN created DATE;
