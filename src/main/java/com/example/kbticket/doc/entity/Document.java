package com.example.kbticket.doc.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.kbticket.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文档表实体。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("document")
public class Document extends BaseEntity {

    private String fileName;

    private String filePath;

    private String fileHash;

    /**
     * 0=待处理, 1=处理中, 2=就绪, 3=失败
     */
    private Integer status;

    private Integer chunkCount;
}
