package com.example.kbticket.qa.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 问答响应。canCreateTicket=true 表示前端应展示“转人工”入口。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AskResponse {
    private String answer;
    private List<SourceItem> sources;
    private boolean canCreateTicket;
}
