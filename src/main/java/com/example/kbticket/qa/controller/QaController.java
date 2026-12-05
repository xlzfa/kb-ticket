package com.example.kbticket.qa.controller;

import com.example.kbticket.common.R;
import com.example.kbticket.qa.dto.AskRequest;
import com.example.kbticket.qa.dto.AskResponse;
import com.example.kbticket.qa.service.QaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/qa")
public class QaController {

    @Autowired
    private QaService qaService;

    @PostMapping("/ask")
    public R<AskResponse> ask(@RequestBody AskRequest request) {
        return R.ok(qaService.ask(request == null ? null : request.getQuestion()));
    }
}
