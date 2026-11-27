// src/test/java/com/example/inventory/presentation/controller/AdminPasswordResetControllerTest.java
package com.example.inventory.presentation.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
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

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.example.inventory.SecurityConfig;
import com.example.inventory.application.dto.PasswordResetApprovalDto;
import com.example.inventory.application.service.CustomUserDetailsService;
import com.example.inventory.application.service.PasswordResetService;
import com.example.inventory.domain.model.Department;
import com.example.inventory.domain.model.Employee;
import com.example.inventory.domain.model.PasswordResetRequest;
import com.example.inventory.domain.repository.EmployeeRepository;
import com.example.inventory.presentation.handler.CustomAuthenticationFailureHandler;
import com.example.inventory.presentation.handler.CustomAuthenticationSuccessHandler;

@WebMvcTest(AdminPasswordResetController.class)
@Import({SecurityConfig.class, CustomAuthenticationSuccessHandler.class, CustomAuthenticationFailureHandler.class})
public class AdminPasswordResetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PasswordResetService passwordResetService;
    @MockitoBean
    private EmployeeRepository employeeRepository;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void パスワードリセット承認一覧画面でPasswordResetApprovalDtoリストが表示されること() throws Exception {
        // Arrange（準備）
        Department dept = new Department();
        dept.setId(1L);
        dept.setName("総務部");

        Employee emp = new Employee();
        emp.setId(2L);
        emp.setName("一般 太郎");
        emp.setEmail("user@example.com");
        emp.setDepartment(dept);

        LocalDateTime requestedAt = LocalDateTime.of(2026, 11, 27, 14, 0);
        PasswordResetRequest resetRequest = new PasswordResetRequest();
        resetRequest.setId(5L);
        resetRequest.setRequestedAt(requestedAt);
        resetRequest.setEmployee(emp);

        when(passwordResetService.getPendingRequests()).thenReturn(List.of(resetRequest));

        // Act（実行）
        MvcResult result = mockMvc.perform(get("/admin/reset-approvals")
                .with(user("99").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_reset_approvals"))
                .andExpect(model().attributeExists("pendingResets"))
                .andReturn();

        // Assert（検証）
        List<?> pendingResets = (List<?>) result.getModelAndView().getModel().get("pendingResets");
        assertEquals(1, pendingResets.size());
        PasswordResetApprovalDto dto = assertInstanceOf(PasswordResetApprovalDto.class, pendingResets.get(0));
        assertEquals(
                new PasswordResetApprovalDto(5L, requestedAt, "一般 太郎（00000002）: 総務部", "user@example.com"),
                dto);
    }

    @Test
    void パスワードリセット申請の承認が実行され一覧画面へリダイレクトすること() throws Exception {
        // Arrange（準備）: 申請ID 5 の承認リクエスト

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/reset-approvals/5/approve")
                .with(user("99").roles("ADMIN"))
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/reset-approvals"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(passwordResetService, times(1)).approveRequest(5L);
    }

    @Test
    void 一般社員がパスワードリセット承認画面へアクセスすると403になること() throws Exception {
        // Arrange（準備）: ROLE_USER 権限でのアクセス

        // Act & Assert（実行・検証）
        mockMvc.perform(get("/admin/reset-approvals")
                .with(user("1").roles("USER")))
                .andExpect(status().isForbidden());
    }
}