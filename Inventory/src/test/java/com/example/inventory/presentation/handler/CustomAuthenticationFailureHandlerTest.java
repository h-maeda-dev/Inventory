// src/test/java/com/example/inventory/presentation/handler/CustomAuthenticationFailureHandlerTest.java
package com.example.inventory.presentation.handler;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;

import jakarta.servlet.ServletException;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;

public class CustomAuthenticationFailureHandlerTest {

    @Test
    void LockedException発生時はロックエラー用URLへリダイレクトされること() throws ServletException, IOException {
        // Arrange（準備）
        CustomAuthenticationFailureHandler handler = new CustomAuthenticationFailureHandler();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContextPath("");
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Act（実行）
        handler.onAuthenticationFailure(request, response, new LockedException("アカウントがロックされています"));

        // Assert（検証）
        assertEquals("/login?error=locked", response.getRedirectedUrl());
    }

    @Test
    void BadCredentialsException発生時は通常エラー用URLへリダイレクトされること() throws ServletException, IOException {
        // Arrange（準備）
        CustomAuthenticationFailureHandler handler = new CustomAuthenticationFailureHandler();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContextPath("");
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Act（実行）
        handler.onAuthenticationFailure(request, response, new BadCredentialsException("パスワード不一致"));

        // Assert（検証）
        assertEquals("/login?error=true", response.getRedirectedUrl());
    }

    @Test
    void コンテキストパスが存在する場合もパス付きでリダイレクトされること() throws ServletException, IOException {
        // Arrange（準備）
        CustomAuthenticationFailureHandler handler = new CustomAuthenticationFailureHandler();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContextPath("/app");
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Act（実行）
        handler.onAuthenticationFailure(request, response, new LockedException("ロック中"));

        // Assert（検証）
        assertEquals("/app/login?error=locked", response.getRedirectedUrl());
    }
}