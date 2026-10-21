package com.example.kbticket.ticket.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.example.kbticket.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 工单表实体。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ticket")
public class Ticket extends BaseEntity {

    private String question;

    /**
     * 0=待处理, 1=处理中, 2=已完成
     */
    private Integer status;

    private String answer;
}
