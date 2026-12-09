CREATE INDEX ix_resources_parent ON resources (parent_id);
CREATE INDEX ix_resource_grants_user_action ON resource_grants (user_id, action_name);
CREATE INDEX ix_resource_grants_resource ON resource_grants (resource_id);

ALTER TABLE resources
    ADD CONSTRAINT fk_resources_parent FOREIGN KEY (parent_id) REFERENCES resources (id);

ALTER TABLE resource_grants
    ADD CONSTRAINT fk_grants_user FOREIGN KEY (user_id) REFERENCES app_users (id);

ALTER TABLE resource_grants
    ADD CONSTRAINT fk_grants_resource FOREIGN KEY (resource_id) REFERENCES resources (id);
