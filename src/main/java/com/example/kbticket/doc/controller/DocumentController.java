package com.example.kbticket.doc.controller;

import com.example.kbticket.common.R;
import com.example.kbticket.doc.entity.Document;
import com.example.kbticket.doc.service.DocumentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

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


}
