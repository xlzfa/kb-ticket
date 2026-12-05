package com.example.kbticket.doc.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.kbticket.common.R;
import com.example.kbticket.doc.entity.Document;
import com.example.kbticket.doc.service.DocumentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/document")
public class DocumentController {

    @Autowired
    private DocumentService documentService;

    @RequestMapping("/upload")
    public R upload(MultipartFile file) {
        Document doc = documentService.upload(file);
        return R.ok(doc);
    }

    /**
     * 文档列表（按 id 倒序）。
     */
    @GetMapping("/list")
    public R<List<Document>> list() {
        List<Document> documents = documentService.list(
                Wrappers.<Document>query().orderByDesc("id"));
        return R.ok(documents);
    }

    /**
     * 查询单个文档的处理状态，前端轮询用。
     */
    @GetMapping("/{id}/status")
    public R<Document> status(@PathVariable Long id) {
        Document doc = documentService.getById(id);
        if (doc == null) {
            return R.error(404, "文档不存在: " + id);
        }
        return R.ok(doc);
    }
}
