// src/test/java/com/example/inventory/presentation/controller/PasswordChangeControllerTest.java
package com.example.inventory.presentation.controller;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.inventory.SecurityConfig;
import com.example.inventory.application.service.CustomUserDetailsService;
import com.example.inventory.application.service.PasswordResetService;
import com.example.inventory.domain.model.Employee;
import com.example.inventory.domain.repository.EmployeeRepository;
import com.example.inventory.presentation.handler.CustomAuthenticationFailureHandler;
import com.example.inventory.presentation.handler.CustomAuthenticationSuccessHandler;

@WebMvcTest(PasswordChangeController.class)
@Import({SecurityConfig.class, CustomAuthenticationSuccessHandler.class, CustomAuthenticationFailureHandler.class})
public class PasswordChangeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmployeeRepository employeeRepository;
    @MockitoBean
    private PasswordEncoder passwordEncoder;
    @MockitoBean
    private PasswordResetService passwordResetService;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void パスワード変更画面が正常に表示されること() throws Exception {
        // Arrange（準備）: 認証済み一般社員でのアクセス

        // Act & Assert（実行・検証）
        mockMvc.perform(get("/password-change")
                .with(user("1").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("password_change"))
                .andExpect(model().attributeExists("passwordChangeForm"));
    }

    @Test
    void 新パスワードが7文字の場合はバリデーションエラーとなり更新されないこと() throws Exception {
        // Arrange（準備）: 8文字未満の新パスワード

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/password-change")
                .with(user("1").roles("USER"))
                .with(csrf())
                .param("currentPassword", "OldPass123")
                .param("newPassword", "short77"))
                .andExpect(status().isOk())
                .andExpect(view().name("password_change"))
                .andExpect(model().attributeHasFieldErrors("passwordChangeForm", "newPassword"));

        verify(passwordResetService, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void 現在のパスワードが不一致の場合はエラーメッセージを表示し更新されないこと() throws Exception {
        // Arrange（準備）
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setPassword("encodedCurrent");
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(passwordEncoder.matches("WrongPass123", "encodedCurrent")).thenReturn(false);

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/password-change")
                .with(user("1").roles("USER"))
                .with(csrf())
                .param("currentPassword", "WrongPass123")
                .param("newPassword", "NewPass123"))
                .andExpect(status().isOk())
                .andExpect(view().name("password_change"))
                .andExpect(model().attribute("errorMessage", "現在のパスワードが正しくありません"));

        verify(passwordResetService, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void 正常な入力でパスワードが更新されダッシュボードへリダイレクトすること() throws Exception {
        // Arrange（準備）
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setPassword("encodedCurrent");
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(passwordEncoder.matches("OldPass123", "encodedCurrent")).thenReturn(true);

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/password-change")
                .with(user("1").roles("USER"))
                .with(csrf())
                .param("currentPassword", "OldPass123")
                .param("newPassword", "NewPass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(passwordResetService, times(1)).updatePassword(1L, "NewPass123");
    }
}