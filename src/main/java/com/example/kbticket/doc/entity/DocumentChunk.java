package com.example.kbticket.doc.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.kbticket.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文档分块表实体。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("document_chunk")
public class DocumentChunk extends BaseEntity {

    private Long documentId;

    private Integer chunkIndex;

    private String content;

    private String vectorId;
}
