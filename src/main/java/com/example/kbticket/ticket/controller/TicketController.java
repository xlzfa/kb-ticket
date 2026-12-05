package com.example.kbticket.ticket.controller;

import com.example.kbticket.common.R;
import com.example.kbticket.ticket.dto.CompleteTicketRequest;
import com.example.kbticket.ticket.dto.CreateTicketRequest;
import com.example.kbticket.ticket.entity.Ticket;
import com.example.kbticket.ticket.service.TicketService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/ticket")
public class TicketController {

    @Autowired
    private TicketService ticketService;

    @PostMapping("/create")
    public R<Ticket> create(@RequestBody CreateTicketRequest request) {
        return R.ok(ticketService.create(request == null ? null : request.getQuestion()));
    }

    /**
     * 工单列表，可选按状态过滤：0=待处理 1=处理中 2=已完成。
     */
    @GetMapping("/list")
    public R<List<Ticket>> list(@RequestParam(required = false) Integer status) {
        return R.ok(ticketService.listByStatus(status));
    }

    @PutMapping("/{id}/processing")
    public R<Ticket> start(@PathVariable Long id) {
        return R.ok(ticketService.start(id));
    }

    @PutMapping("/{id}/complete")
    public R<Ticket> complete(@PathVariable Long id, @RequestBody CompleteTicketRequest request) {
        return R.ok(ticketService.complete(id, request == null ? null : request.getAnswer()));
    }
}
