package com.aivle.bookapp.admin;

/** POST /admin/login 요청 본문 {"password": "..."} */
public record AdminLoginRequest(String password) {
}
