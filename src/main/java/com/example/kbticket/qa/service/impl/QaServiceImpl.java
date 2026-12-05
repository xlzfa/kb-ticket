package com.example.kbticket.qa.service.impl;

import com.example.kbticket.qa.dto.AskResponse;
import com.example.kbticket.qa.service.QaService;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * 问答占位实现：RAG 链路（Embedding + Chroma + LLM）尚未接入。
 * 接入时只需替换本类，Controller 与前端无需改动。
 */
@Service
public class QaServiceImpl implements QaService {

    @Override
    public AskResponse ask(String question) {
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("question 不能为空");
        }
        return new AskResponse(
                "知识库问答模块尚未接入（LLM / Embedding 未配置），当前为占位响应。你可以直接转人工创建工单。",
                Collections.emptyList(),
                true);
    }
}
