// src/test/java/com/example/inventory/presentation/controller/AdminSecurityTest.java
package com.example.inventory.presentation.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.inventory.SecurityConfig;
import com.example.inventory.application.service.CustomUserDetailsService;
import com.example.inventory.application.service.ItemService;
import com.example.inventory.domain.repository.EmployeeRepository;
import com.example.inventory.presentation.handler.CustomAuthenticationFailureHandler;
import com.example.inventory.presentation.handler.CustomAuthenticationSuccessHandler;

@WebMvcTest(AdminItemController.class)
@Import({SecurityConfig.class, CustomAuthenticationSuccessHandler.class, CustomAuthenticationFailureHandler.class})
public class AdminSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    // WebMvcTestでControllerを起動するために必要なモック（実際のDB通信を行わないため）
    @MockitoBean private ItemService itemService;
    @MockitoBean private EmployeeRepository employeeRepository;
    @MockitoBean private CustomUserDetailsService customUserDetailsService;

    @Test
    void 管理者権限を持つユーザーは管理者画面にアクセスできること() throws Exception {
        // Arrange: DTO変換時の.map(...)呼び出しでNPEを防ぐため空ページを返却
        when(itemService.searchItems(isNull(), any(Pageable.class))).thenReturn(Page.empty());

        // Act & Assert: ADMIN権限を持つユーザーとしてリクエストを送信
        mockMvc.perform(get("/admin/items").with(user("99").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void 一般権限のユーザーが管理者画面にアクセスすると403Forbiddenエラーになること() throws Exception {
        // USER権限しか持たないユーザーとして管理者URLへアクセス
        mockMvc.perform(get("/admin/items").with(user("1").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void 未認証ユーザーが管理者画面にアクセスするとログイン画面へリダイレクトされること() throws Exception {
        // ログインしていない状態でアクセス
        mockMvc.perform(get("/admin/items"))
                .andExpect(status().is3xxRedirection());
    }
}