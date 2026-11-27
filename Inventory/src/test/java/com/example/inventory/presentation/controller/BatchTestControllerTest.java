// src/test/java/com/example/inventory/presentation/controller/BatchTestControllerTest.java
package com.example.inventory.presentation.controller;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.inventory.SecurityConfig;
import com.example.inventory.application.service.BatchService;
import com.example.inventory.application.service.CustomUserDetailsService;
import com.example.inventory.domain.repository.EmployeeRepository;
import com.example.inventory.presentation.handler.CustomAuthenticationFailureHandler;
import com.example.inventory.presentation.handler.CustomAuthenticationSuccessHandler;

@WebMvcTest(BatchTestController.class)
@Import({SecurityConfig.class, CustomAuthenticationSuccessHandler.class, CustomAuthenticationFailureHandler.class})
public class BatchTestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BatchService batchService;
    @MockitoBean
    private EmployeeRepository employeeRepository;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void 管理者が通知バッチ手動実行を行うとバッチ処理が1回実行されダッシュボードへリダイレクトすること() throws Exception {
        // Arrange（準備）: ADMIN 権限での POST リクエスト

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/test-batch")
                .with(user("99").roles("ADMIN"))
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(batchService, times(1)).executeDailyNotifications();
    }

    @Test
    void 一般社員が通知バッチ手動実行を行うと403となりバッチ処理は実行されないこと() throws Exception {
        // Arrange（準備）: ROLE_USER 権限での POST リクエスト

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/test-batch")
                .with(user("1").roles("USER"))
                .with(csrf()))
                .andExpect(status().isForbidden());

        verify(batchService, never()).executeDailyNotifications();
    }
}