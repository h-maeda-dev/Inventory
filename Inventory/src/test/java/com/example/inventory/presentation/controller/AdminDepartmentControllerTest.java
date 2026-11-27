// src/test/java/com/example/inventory/presentation/controller/AdminDepartmentControllerTest.java
package com.example.inventory.presentation.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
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
import org.springframework.test.web.servlet.MvcResult;

import com.example.inventory.SecurityConfig;
import com.example.inventory.application.dto.DepartmentDto;
import com.example.inventory.application.service.CustomUserDetailsService;
import com.example.inventory.application.service.DepartmentService;
import com.example.inventory.domain.model.Department;
import com.example.inventory.domain.repository.EmployeeRepository;
import com.example.inventory.presentation.handler.CustomAuthenticationFailureHandler;
import com.example.inventory.presentation.handler.CustomAuthenticationSuccessHandler;

@WebMvcTest(AdminDepartmentController.class)
@Import({SecurityConfig.class, CustomAuthenticationSuccessHandler.class, CustomAuthenticationFailureHandler.class})
public class AdminDepartmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DepartmentService departmentService;
    @MockitoBean
    private EmployeeRepository employeeRepository;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void 部署一覧画面でDepartmentDtoリストが表示されること() throws Exception {
        // Arrange（準備）
        Department dept = new Department();
        dept.setId(1L);
        dept.setName("総務部");
        when(departmentService.getAllDepartments()).thenReturn(List.of(dept));

        // Act（実行）
        MvcResult result = mockMvc.perform(get("/admin/departments")
                .with(user("99").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_departments"))
                .andExpect(model().attributeExists("departments", "departmentForm"))
                .andReturn();

        // Assert（検証）
        List<?> departments = (List<?>) result.getModelAndView().getModel().get("departments");
        assertEquals(1, departments.size());
        DepartmentDto dto = assertInstanceOf(DepartmentDto.class, departments.get(0));
        assertEquals(new DepartmentDto(1L, "総務部"), dto);
    }

    @Test
    void 新規部署の登録が成功すると一覧画面へリダイレクトすること() throws Exception {
        // Arrange（準備）: 正常な部署名

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/departments")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("name", "開発部"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/departments"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(departmentService, times(1)).saveDepartment("開発部");
    }

    @Test
    void 部署名が空文字の場合はバリデーションエラーとなり再表示されること() throws Exception {
        // Arrange（準備）
        when(departmentService.getAllDepartments()).thenReturn(List.of());

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/departments")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("name", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_departments"))
                .andExpect(model().attributeExists("departments"))
                .andExpect(model().attributeHasFieldErrors("departmentForm", "name"));

        verify(departmentService, never()).saveDepartment(anyString());
    }

    @Test
    void 部署の削除が実行され一覧画面へリダイレクトすること() throws Exception {
        // Arrange（準備）
        Department dept = new Department();
        dept.setId(1L);
        dept.setName("総務部");
        when(departmentService.getAllDepartments()).thenReturn(List.of(dept));

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/departments/1/delete")
                .with(user("99").roles("ADMIN"))
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/departments"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(departmentService, times(1)).deleteDepartment(1L);
    }

    @Test
    void 一般社員が部署管理画面へアクセスすると403になること() throws Exception {
        // Arrange（準備）: ROLE_USER 権限でのアクセス

        // Act & Assert（実行・検証）
        mockMvc.perform(get("/admin/departments")
                .with(user("1").roles("USER")))
                .andExpect(status().isForbidden());
    }
}