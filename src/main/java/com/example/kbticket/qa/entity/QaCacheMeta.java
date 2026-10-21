package com.example.kbticket.qa.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.kbticket.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 问答缓存元数据表实体。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("qa_cache_meta")
public class QaCacheMeta extends BaseEntity {

    private String questionHash;

    private String answer;

    /**
     * 引用的文档分块ID，逗号分隔。
     */
    private String citedChunkIds;
}
