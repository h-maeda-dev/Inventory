// src/test/java/com/example/inventory/presentation/handler/CustomAuthenticationSuccessHandlerTest.java
package com.example.inventory.presentation.handler;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.ServletException;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

public class CustomAuthenticationSuccessHandlerTest {

    @Test
    void 認証成功時にダッシュボードへリダイレクトされること() throws ServletException, IOException {
        // Arrange（準備）
        CustomAuthenticationSuccessHandler handler = new CustomAuthenticationSuccessHandler();
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                "1",
                "Password123",
                List.of(new SimpleGrantedAuthority("ROLE_USER")));

        // Act（実行）
        handler.onAuthenticationSuccess(request, response, authentication);

        // Assert（検証）
        assertEquals("/dashboard", response.getRedirectedUrl());
    }
}