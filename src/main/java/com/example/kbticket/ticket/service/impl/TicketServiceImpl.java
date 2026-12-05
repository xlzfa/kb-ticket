package com.example.kbticket.ticket.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.kbticket.ticket.entity.Ticket;
import com.example.kbticket.ticket.mapper.TicketMapper;
import com.example.kbticket.ticket.service.TicketService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TicketServiceImpl extends ServiceImpl<TicketMapper, Ticket> implements TicketService {

    private static final int STATUS_PENDING = 0;
    private static final int STATUS_PROCESSING = 1;
    private static final int STATUS_DONE = 2;

    @Override
    public Ticket create(String question) {
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("question 不能为空");
        }
        Ticket ticket = new Ticket();
        ticket.setQuestion(question.trim());
        ticket.setStatus(STATUS_PENDING);
        LocalDateTime now = LocalDateTime.now();
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        save(ticket);
        return ticket;
    }

    @Override
    public List<Ticket> listByStatus(Integer status) {
        QueryWrapper<Ticket> query = Wrappers.<Ticket>query().orderByDesc("id");
        if (status != null) {
            query.eq("status", status);
        }
        return list(query);
    }

    @Override
    public Ticket start(Long id) {
        Ticket ticket = requireTicket(id);
        if (ticket.getStatus() != STATUS_PENDING) {
            throw new IllegalArgumentException("只有待处理工单可以开始处理");
        }
        ticket.setStatus(STATUS_PROCESSING);
        ticket.setUpdatedAt(LocalDateTime.now());
        updateById(ticket);
        return ticket;
    }

    @Override
    public Ticket complete(Long id, String answer) {
        Ticket ticket = requireTicket(id);
        if (ticket.getStatus() == STATUS_DONE) {
            throw new IllegalArgumentException("工单已完成，不能重复处理");
        }
        if (answer == null || answer.isBlank()) {
            throw new IllegalArgumentException("answer 不能为空");
        }
        ticket.setStatus(STATUS_DONE);
        ticket.setAnswer(answer.trim());
        ticket.setUpdatedAt(LocalDateTime.now());
        updateById(ticket);
        return ticket;
    }

    private Ticket requireTicket(Long id) {
        Ticket ticket = getById(id);
        if (ticket == null) {
            throw new IllegalArgumentException("工单不存在: " + id);
        }
        return ticket;
    }
}
