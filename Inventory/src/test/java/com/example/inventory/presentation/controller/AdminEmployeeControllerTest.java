// src/test/java/com/example/inventory/presentation/controller/AdminEmployeeControllerTest.java
package com.example.inventory.presentation.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.example.inventory.SecurityConfig;
import com.example.inventory.application.dto.DepartmentDto;
import com.example.inventory.application.dto.EmployeeViewDto;
import com.example.inventory.application.service.CustomUserDetailsService;
import com.example.inventory.application.service.EmployeeService;
import com.example.inventory.domain.model.Department;
import com.example.inventory.domain.model.Employee;
import com.example.inventory.domain.model.Role;
import com.example.inventory.domain.repository.EmployeeRepository;
import com.example.inventory.presentation.form.EmployeeEditForm;
import com.example.inventory.presentation.form.EmployeeForm;
import com.example.inventory.presentation.handler.CustomAuthenticationFailureHandler;
import com.example.inventory.presentation.handler.CustomAuthenticationSuccessHandler;

@WebMvcTest(AdminEmployeeController.class)
@Import({SecurityConfig.class, CustomAuthenticationSuccessHandler.class, CustomAuthenticationFailureHandler.class})
public class AdminEmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmployeeService employeeService;
    @MockitoBean
    private EmployeeRepository employeeRepository;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void 社員一覧画面でEmployeeViewDtoとDepartmentDtoが表示されること() throws Exception {
        // Arrange（準備）
        Department dept = new Department();
        dept.setId(1L);
        dept.setName("総務部");

        Employee emp = new Employee();
        emp.setId(2L);
        emp.setName("一般 太郎");
        emp.setEmail("user@example.com");
        emp.setRole(Role.USER);
        emp.setDepartment(dept);

        when(employeeService.getAllEmployees()).thenReturn(List.of(emp));
        when(employeeService.getAllDepartments()).thenReturn(List.of(dept));

        // Act（実行）
        MvcResult result = mockMvc.perform(get("/admin/users")
                .with(user("99").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_users"))
                .andExpect(model().attributeExists("users", "departments", "employeeForm"))
                .andReturn();

        // Assert（検証）
        List<?> users = (List<?>) result.getModelAndView().getModel().get("users");
        List<?> departments = (List<?>) result.getModelAndView().getModel().get("departments");

        EmployeeViewDto userDto = assertInstanceOf(EmployeeViewDto.class, users.get(0));
        assertEquals(new EmployeeViewDto(2L, "一般 太郎（00000002）: 総務部", "user@example.com", "USER"), userDto);

        DepartmentDto deptDto = assertInstanceOf(DepartmentDto.class, departments.get(0));
        assertEquals(new DepartmentDto(1L, "総務部"), deptDto);
    }

    @Test
    void 新規社員の登録が成功すると一覧画面へリダイレクトすること() throws Exception {
        // Arrange（準備）: 複雑性要件を満たすパスワードでの登録リクエスト

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/users")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("name", "新規 花子")
                .param("email", "hanako@example.com")
                .param("password", "Password123")
                .param("role", "USER")
                .param("departmentId", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(employeeService, times(1)).saveEmployee(any(EmployeeForm.class));
    }

    @Test
    void 新規社員登録でパスワード要件違反の場合は一覧画面を再表示すること() throws Exception {
        // Arrange（準備）
        when(employeeService.getAllEmployees()).thenReturn(List.of());
        when(employeeService.getAllDepartments()).thenReturn(List.of());

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/users")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("name", "新規 花子")
                .param("email", "hanako@example.com")
                .param("password", "weakpass")
                .param("role", "USER")
                .param("departmentId", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_users"))
                .andExpect(model().attributeHasFieldErrors("employeeForm", "password"));

        verify(employeeService, never()).saveEmployee(any(EmployeeForm.class));
    }

    @Test
    void 社員情報編集画面が正常に表示されること() throws Exception {
        // Arrange（準備）
        Department dept = new Department();
        dept.setId(1L);
        dept.setName("総務部");

        Employee emp = new Employee();
        emp.setId(2L);
        emp.setName("一般 太郎");
        emp.setEmail("user@example.com");
        emp.setRole(Role.USER);
        emp.setDepartment(dept);

        when(employeeService.getEmployee(2L)).thenReturn(emp);
        when(employeeService.getAllDepartments()).thenReturn(List.of(dept));

        // Act（実行）
        MvcResult result = mockMvc.perform(get("/admin/users/2/edit")
                .with(user("99").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_user_edit"))
                .andExpect(model().attributeExists("employeeEditForm", "departments"))
                .andReturn();

        // Assert（検証）
        EmployeeEditForm form = (EmployeeEditForm) result.getModelAndView().getModel().get("employeeEditForm");
        assertEquals(2L, form.getId());
        assertEquals("一般 太郎", form.getName());
        assertEquals(1L, form.getDepartmentId());
    }

    @Test
    void 社員情報の更新が成功すると一覧画面へリダイレクトすること() throws Exception {
        // Arrange（準備）: 正常な更新リクエスト

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/users/2/edit")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("id", "2")
                .param("name", "更新 太郎")
                .param("email", "updated@example.com")
                .param("password", "")
                .param("role", "USER")
                .param("departmentId", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(employeeService, times(1)).updateEmployee(any(EmployeeEditForm.class));
    }

    @Test
    void 社員情報更新時にパスIDとフォームIDが不一致ならGlobalExceptionHandlerで捕捉されリダイレクトすること() throws Exception {
        // Arrange（準備）: パス変数2とフォームID99が不一致

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/users/2/edit")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .header("Referer", "/admin/users/2/edit")
                .param("id", "99")
                .param("name", "更新 太郎")
                .param("email", "updated@example.com")
                .param("password", "")
                .param("role", "USER")
                .param("departmentId", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users/2/edit"))
                .andExpect(flash().attribute("errorMessage", "不正なリクエストです"));

        verify(employeeService, never()).updateEmployee(any(EmployeeEditForm.class));
    }

    @Test
    void 社員情報更新でバリデーションエラーの場合は編集画面へ戻ること() throws Exception {
        // Arrange（準備）
        when(employeeService.getAllDepartments()).thenReturn(List.of());

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/users/2/edit")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("id", "2")
                .param("name", "")
                .param("email", "updated@example.com")
                .param("password", "")
                .param("role", "USER")
                .param("departmentId", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_user_edit"))
                .andExpect(model().attributeHasFieldErrors("employeeEditForm", "name"));

        verify(employeeService, never()).updateEmployee(any(EmployeeEditForm.class));
    }

    @Test
    void 社員情報更新でメールアドレス重複時はエラーメッセージ付きで編集画面へ戻ること() throws Exception {
        // Arrange（準備）
        when(employeeService.getAllDepartments()).thenReturn(List.of());
        doThrow(new DataIntegrityViolationException("duplicate email"))
                .when(employeeService).updateEmployee(any(EmployeeEditForm.class));

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/users/2/edit")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("id", "2")
                .param("name", "更新 太郎")
                .param("email", "duplicate@example.com")
                .param("password", "")
                .param("role", "USER")
                .param("departmentId", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_user_edit"))
                .andExpect(model().attributeExists("errorMessage", "departments"));
    }

    @Test
    void 社員削除が実行され一覧画面へリダイレクトすること() throws Exception {
        // Arrange（準備）
        Employee emp = new Employee();
        emp.setId(2L);
        emp.setName("削除 太郎");
        when(employeeService.getAllEmployees()).thenReturn(List.of(emp));

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/users/2/delete")
                .with(user("99").roles("ADMIN"))
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(employeeService, times(1)).deleteEmployee(2L);
    }

    @Test
    void 一般社員が社員管理画面へアクセスすると403になること() throws Exception {
        // Arrange（準備）: ROLE_USER 権限でのアクセス

        // Act & Assert（実行・検証）
        mockMvc.perform(get("/admin/users")
                .with(user("1").roles("USER")))
                .andExpect(status().isForbidden());
    }
}