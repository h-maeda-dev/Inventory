// src/test/java/com/example/inventory/presentation/controller/RequestControllerTest.java
package com.example.inventory.presentation.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.inventory.SecurityConfig;
import com.example.inventory.application.service.CustomUserDetailsService;
import com.example.inventory.application.service.RequestService;
import com.example.inventory.domain.model.Employee;
import com.example.inventory.domain.repository.EmployeeRepository;
import com.example.inventory.presentation.form.RequestForm;
import com.example.inventory.presentation.handler.CustomAuthenticationFailureHandler;
import com.example.inventory.presentation.handler.CustomAuthenticationSuccessHandler;

@WebMvcTest(RequestController.class)
@Import({SecurityConfig.class, CustomAuthenticationSuccessHandler.class, CustomAuthenticationFailureHandler.class})
public class RequestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RequestService requestService;
    @MockitoBean
    private EmployeeRepository employeeRepository;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void 入力値にエラーがある場合は申請処理が実行されず元の画面へリダイレクトすること() throws Exception {
        // Arrange（準備）: バリデーション違反となるパラメータ（数量0・事由未選択）

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/requests")
                .with(user("1").roles("USER"))
                .with(csrf())
                .param("itemId", "10")
                .param("quantity", "0"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/items/10"))
                .andExpect(flash().attributeExists("errorMessage"));

        verify(requestService, never()).createRequest(any(RequestForm.class), any(Employee.class));
    }

    @Test
    void 正常な申請リクエストで申請処理が実行されダッシュボードへリダイレクトすること() throws Exception {
        // Arrange（準備）
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setName("一般 太郎");
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/requests")
                .with(user("1").roles("USER"))
                .with(csrf())
                .param("itemId", "10")
                .param("quantity", "2")
                .param("version", "1")
                .param("requestReasonId", "1")
                .param("requestNote", "業務利用"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(requestService, times(1)).createRequest(any(RequestForm.class), eq(employee));
    }

    @Test
    void 申請キャンセルが実行されダッシュボードへリダイレクトすること() throws Exception {
        // Arrange（準備）
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setName("一般 太郎");
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/requests/100/cancel")
                .with(user("1").roles("USER"))
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(requestService, times(1)).cancelRequest(100L, employee);
    }

    @Test
    void 貸出備品の返却処理が実行されダッシュボードへリダイレクトすること() throws Exception {
        // Arrange（準備）
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setName("一般 太郎");
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/requests/100/return")
                .with(user("1").roles("USER"))
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(requestService, times(1)).returnEquipment(100L, employee);
    }
}