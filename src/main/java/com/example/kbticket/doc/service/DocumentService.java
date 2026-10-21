package com.example.kbticket.doc.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.kbticket.doc.entity.Document;
import org.springframework.web.multipart.MultipartFile;

public interface DocumentService extends IService<Document> {
    Document upload(MultipartFile file);
}
