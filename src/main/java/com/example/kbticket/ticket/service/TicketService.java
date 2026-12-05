package com.example.kbticket.ticket.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.kbticket.ticket.entity.Ticket;

import java.util.List;

public interface TicketService extends IService<Ticket> {

    Ticket create(String question);

    List<Ticket> listByStatus(Integer status);

    Ticket start(Long id);

    Ticket complete(Long id, String answer);
}
