package com.example.kbticket.ticket.dto;

import lombok.Data;

/**
 * 完成工单请求：人工填写的答案。
 */
@Data
public class CompleteTicketRequest {
    private String answer;
}
