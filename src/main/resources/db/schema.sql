-- KB-Ticket 初始化脚本（MySQL 8）
-- 用法：mysql -u root -p < schema.sql
-- 所有语句均为 IF NOT EXISTS，可重复执行。

CREATE DATABASE IF NOT EXISTS kb_ticket
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

USE kb_ticket;

CREATE TABLE IF NOT EXISTS document
(
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    file_name   VARCHAR(255) NOT NULL COMMENT '原始文件名',
    file_path   VARCHAR(500) DEFAULT NULL COMMENT '服务器存储路径',
    file_hash   CHAR(64)     DEFAULT NULL COMMENT 'SHA-256，用于去重',
    status      TINYINT      NOT NULL DEFAULT 0 COMMENT '0=待处理 1=处理中 2=就绪 3=失败',
    chunk_count INT          NOT NULL DEFAULT 0 COMMENT '分块数量',
    created_at  DATETIME     DEFAULT NULL,
    updated_at  DATETIME     DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_document_file_hash (file_hash)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='文档元数据';

CREATE TABLE IF NOT EXISTS document_chunk
(
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    document_id BIGINT       NOT NULL COMMENT '关联 document.id',
    chunk_index INT          NOT NULL COMMENT '在文档中的序号',
    content     TEXT         NOT NULL COMMENT '分块文本',
    vector_id   VARCHAR(100) DEFAULT NULL COMMENT 'Chroma 向量 ID',
    created_at  DATETIME     DEFAULT NULL,
    updated_at  DATETIME     DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_chunk_document_id (document_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='文档分块';

CREATE TABLE IF NOT EXISTS ticket
(
    id         BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    question   TEXT     NOT NULL COMMENT '用户原始问题',
    status     TINYINT  NOT NULL DEFAULT 0 COMMENT '0=待处理 1=处理中 2=已完成',
    answer     TEXT     DEFAULT NULL COMMENT '人工填写的答案',
    created_at DATETIME DEFAULT NULL,
    updated_at DATETIME DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_ticket_status (status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='工单';

CREATE TABLE IF NOT EXISTS qa_cache_meta
(
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    question_hash   CHAR(64)     NOT NULL COMMENT '问题文本 SHA-256',
    answer          TEXT         DEFAULT NULL COMMENT '缓存的答案',
    cited_chunk_ids VARCHAR(500) DEFAULT NULL COMMENT '引用的 chunk id，逗号分隔',
    created_at      DATETIME     DEFAULT NULL,
    updated_at      DATETIME     DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_qa_cache_question_hash (question_hash)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='问答缓存元数据';
