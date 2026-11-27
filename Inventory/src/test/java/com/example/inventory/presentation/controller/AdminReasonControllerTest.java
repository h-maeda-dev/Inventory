// src/test/java/com/example/inventory/presentation/controller/AdminReasonControllerTest.java
package com.example.inventory.presentation.controller;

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

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.inventory.SecurityConfig;
import com.example.inventory.application.dto.ReasonDto;
import com.example.inventory.application.service.CustomUserDetailsService;
import com.example.inventory.application.service.ReasonService;
import com.example.inventory.domain.repository.EmployeeRepository;
import com.example.inventory.presentation.handler.CustomAuthenticationFailureHandler;
import com.example.inventory.presentation.handler.CustomAuthenticationSuccessHandler;

@WebMvcTest(AdminReasonController.class)
@Import({SecurityConfig.class, CustomAuthenticationSuccessHandler.class, CustomAuthenticationFailureHandler.class})
public class AdminReasonControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReasonService reasonService;
    @MockitoBean
    private EmployeeRepository employeeRepository;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void 事由管理画面で申請事由と却下事由のフォームおよび一覧が設定されること() throws Exception {
        // Arrange（準備）
        when(reasonService.getAllRequestReasons()).thenReturn(List.of(new ReasonDto(1L, "通常業務での使用")));
        when(reasonService.getAllRejectReasons()).thenReturn(List.of(new ReasonDto(10L, "在庫不足のため")));

        // Act & Assert（実行・検証）
        mockMvc.perform(get("/admin/reasons")
                .with(user("99").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_reasons"))
                .andExpect(model().attributeExists("requestReasons", "rejectReasons", "requestReasonForm", "rejectReasonForm"));
    }

    @Test
    void 申請事由の登録が成功すると一覧画面へリダイレクトすること() throws Exception {
        // Arrange（準備）: 正常な申請事由テキスト

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/reasons/request")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("reasonText", "新規プロジェクト対応"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/reasons"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(reasonService, times(1)).saveRequestReason("新規プロジェクト対応");
    }

    @Test
    void 申請事由が空文字の場合はrequestReasonFormにエラーを保持して再表示すること() throws Exception {
        // Arrange（準備）
        when(reasonService.getAllRequestReasons()).thenReturn(List.of());
        when(reasonService.getAllRejectReasons()).thenReturn(List.of());

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/reasons/request")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("reasonText", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_reasons"))
                .andExpect(model().attributeHasFieldErrors("requestReasonForm", "reasonText"))
                .andExpect(model().attributeExists("rejectReasonForm"));

        verify(reasonService, never()).saveRequestReason(anyString());
    }

    @Test
    void 申請事由の削除が実行され一覧画面へリダイレクトすること() throws Exception {
        // Arrange（準備）
        when(reasonService.getAllRequestReasons()).thenReturn(List.of(new ReasonDto(1L, "通常業務での使用")));

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/reasons/request/1/delete")
                .with(user("99").roles("ADMIN"))
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/reasons"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(reasonService, times(1)).deleteRequestReason(1L);
    }

    @Test
    void 却下事由の登録が成功すると一覧画面へリダイレクトすること() throws Exception {
        // Arrange（準備）: 正常な却下事由テキスト

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/reasons/reject")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("reasonText", "申請内容に不備があるため"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/reasons"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(reasonService, times(1)).saveRejectReason("申請内容に不備があるため");
    }

    @Test
    void 却下事由が空文字の場合はrejectReasonFormにエラーを保持して再表示すること() throws Exception {
        // Arrange（準備）
        when(reasonService.getAllRequestReasons()).thenReturn(List.of());
        when(reasonService.getAllRejectReasons()).thenReturn(List.of());

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/reasons/reject")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("reasonText", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_reasons"))
                .andExpect(model().attributeHasFieldErrors("rejectReasonForm", "reasonText"))
                .andExpect(model().attributeExists("requestReasonForm"));

        verify(reasonService, never()).saveRejectReason(anyString());
    }

    @Test
    void 却下事由の削除が実行され一覧画面へリダイレクトすること() throws Exception {
        // Arrange（準備）
        when(reasonService.getAllRejectReasons()).thenReturn(List.of(new ReasonDto(2L, "在庫不足のため")));

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/reasons/reject/2/delete")
                .with(user("99").roles("ADMIN"))
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/reasons"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(reasonService, times(1)).deleteRejectReason(2L);
    }

    @Test
    void 一般社員が事由管理画面へアクセスすると403になること() throws Exception {
        // Arrange（準備）: ROLE_USER 権限でのアクセス

        // Act & Assert（実行・検証）
        mockMvc.perform(get("/admin/reasons")
                .with(user("1").roles("USER")))
                .andExpect(status().isForbidden());
    }
}