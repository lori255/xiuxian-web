ALTER TABLE npc_template
    ADD COLUMN profile_text VARCHAR(512) NOT NULL DEFAULT '' AFTER drop_table_json,
    ADD COLUMN opening_line VARCHAR(255) NOT NULL DEFAULT '' AFTER profile_text,
    ADD COLUMN defeat_line VARCHAR(255) NOT NULL DEFAULT '' AFTER opening_line,
    ADD COLUMN victory_line VARCHAR(255) NOT NULL DEFAULT '' AFTER defeat_line;
