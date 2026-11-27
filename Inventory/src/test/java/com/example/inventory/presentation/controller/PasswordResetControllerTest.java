// src/test/java/com/example/inventory/presentation/controller/PasswordResetControllerTest.java
package com.example.inventory.presentation.controller;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.inventory.SecurityConfig;
import com.example.inventory.application.service.CustomUserDetailsService;
import com.example.inventory.application.service.PasswordResetService;
import com.example.inventory.domain.repository.EmployeeRepository;
import com.example.inventory.presentation.handler.CustomAuthenticationFailureHandler;
import com.example.inventory.presentation.handler.CustomAuthenticationSuccessHandler;

@WebMvcTest(PasswordResetController.class)
@Import({SecurityConfig.class, CustomAuthenticationSuccessHandler.class, CustomAuthenticationFailureHandler.class})
public class PasswordResetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PasswordResetService passwordResetService;
    @MockitoBean
    private EmployeeRepository employeeRepository;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void 未認証でもパスワードリセット申請画面が表示されること() throws Exception {
        // Arrange（準備）: 未認証状態でのアクセス

        // Act & Assert（実行・検証）
        mockMvc.perform(get("/password-reset/request"))
                .andExpect(status().isOk())
                .andExpect(view().name("password_reset_request"));
    }

    @Test
    void パスワードリセット申請が成功するとログイン画面へリダイレクトし成功メッセージが設定されること() throws Exception {
        // Arrange（準備）: 正常な社員IDとメールアドレス

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/password-reset/request")
                .with(csrf())
                .param("employeeId", "1")
                .param("email", "user@example.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(passwordResetService, times(1)).requestReset(1L, "user@example.com");
    }

    @Test
    void パスワードリセット申請で例外発生時は申請画面へリダイレクトしエラーメッセージが設定されること() throws Exception {
        // Arrange（準備）
        doThrow(new IllegalArgumentException("登録情報と一致しません"))
                .when(passwordResetService).requestReset(1L, "wrong@example.com");

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/password-reset/request")
                .with(csrf())
                .param("employeeId", "1")
                .param("email", "wrong@example.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/password-reset/request"))
                .andExpect(flash().attribute("errorMessage", "登録情報と一致しません"));
    }

    @Test
    void 未認証でもトークン付きのパスワード再設定画面が表示されること() throws Exception {
        // Arrange（準備）: トークン文字列 "abc"

        // Act & Assert（実行・検証）
        mockMvc.perform(get("/password-reset/form")
                .param("token", "abc"))
                .andExpect(status().isOk())
                .andExpect(view().name("password_reset_form"))
                .andExpect(model().attribute("token", "abc"));
    }

    @Test
    void トークンによるパスワード更新が成功するとログイン画面へリダイレクトし成功メッセージが設定されること() throws Exception {
        // Arrange（準備）: 有効なトークンと新パスワード

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/password-reset/update")
                .with(csrf())
                .param("token", "abc")
                .param("newPassword", "NewPass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(passwordResetService, times(1)).updatePasswordWithToken("abc", "NewPass123");
    }

    @Test
    void トークンによるパスワード更新で例外発生時はトークン付き再設定画面へリダイレクトすること() throws Exception {
        // Arrange（準備）
        doThrow(new IllegalArgumentException("無効なトークンです"))
                .when(passwordResetService).updatePasswordWithToken("abc", "NewPass123");

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/password-reset/update")
                .with(csrf())
                .param("token", "abc")
                .param("newPassword", "NewPass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/password-reset/form?token=abc"))
                .andExpect(flash().attribute("errorMessage", "無効なトークンです"));
    }
}