package com.lvyou.recommend.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RootController {

    @GetMapping("/")
    public ResponseEntity<Void> root() {
        return redirectToUserIndex();
    }

    @GetMapping("/static")
    public ResponseEntity<Void> staticRoot() {
        return redirectToUserIndex();
    }

    @GetMapping("/static/")
    public ResponseEntity<Void> staticRootSlash() {
        return redirectToUserIndex();
    }

    private ResponseEntity<Void> redirectToUserIndex() {
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.LOCATION, "/static/user/index.html");
        return new ResponseEntity<>(headers, HttpStatus.FOUND);
    }
}
