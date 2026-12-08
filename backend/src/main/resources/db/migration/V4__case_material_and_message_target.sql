-- 历史记录保留每次整改结果及其佐证材料，已有流转和消息继续可读。
ALTER TABLE heritage_history
    ADD COLUMN result_text VARCHAR(2000) NOT NULL DEFAULT '',
    ADD COLUMN file_id BIGINT NULL UNIQUE,
    ADD CONSTRAINT fk_history_file FOREIGN KEY (file_id) REFERENCES heritage_file(id);
ALTER TABLE heritage_case ADD COLUMN part VARCHAR(160) NOT NULL DEFAULT '';
ALTER TABLE heritage_message
    ADD COLUMN case_id BIGINT NULL,
    ADD CONSTRAINT fk_message_case FOREIGN KEY (case_id) REFERENCES heritage_case(id);
