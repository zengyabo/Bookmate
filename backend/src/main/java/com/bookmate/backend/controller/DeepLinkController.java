package com.bookmate.backend.controller;

/**
 * DeepLinkController - DeepLink模块 REST API 控制器
 * 处理客户端请求，调用 Repository 层进行数据操作，返回 JSON 响应
 */

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.view.RedirectView;

@RestController
public class DeepLinkController {

    @GetMapping("/post/{id}")
    public RedirectView postDeepLink(@PathVariable Long id) {
        RedirectView rv = new RedirectView("bookmate://post/" + id);
        rv.setStatusCode(HttpStatus.FOUND);
        return rv;
    }

    @GetMapping("/book/{id}")
    public RedirectView bookDeepLink(@PathVariable Long id) {
        RedirectView rv = new RedirectView("bookmate://book/" + id);
        rv.setStatusCode(HttpStatus.FOUND);
        return rv;
    }
}
