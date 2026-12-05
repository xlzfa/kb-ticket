package com.example.kbticket.qa.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 答案引用的文档来源。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SourceItem {
    private String documentName;
    private Integer chunkIndex;
}
