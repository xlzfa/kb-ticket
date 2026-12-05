package com.example.kbticket.doc.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.kbticket.doc.entity.Document;
import com.example.kbticket.doc.mapper.DocumentMapper;
import com.example.kbticket.doc.service.DocumentService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service("document")
public class DocumentServiceImpl extends ServiceImpl<DocumentMapper, Document> implements DocumentService {
    @Override
    public Document upload(MultipartFile file) {

        System.out.println(file.getName());
        System.out.println(file.getContentType());
        System.out.println(file.getOriginalFilename());
        System.out.println(file.getSize());

        return null;

    }
}
