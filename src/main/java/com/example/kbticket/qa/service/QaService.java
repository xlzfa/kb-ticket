package com.example.kbticket.qa.service;

import com.example.kbticket.qa.dto.AskResponse;

public interface QaService {

    AskResponse ask(String question);
}
