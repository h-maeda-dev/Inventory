// src/test/java/com/example/inventory/GlobalControllerAdviceTest.java
package com.example.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.security.Principal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;

import com.example.inventory.domain.model.Department;
import com.example.inventory.domain.model.Employee;
import com.example.inventory.domain.repository.EmployeeRepository;

@ExtendWith(MockitoExtension.class)
public class GlobalControllerAdviceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @InjectMocks
    private GlobalControllerAdvice globalControllerAdvice;

    @Test
    void 現在のリクエストURIがそのまま返却されること() {
        // Arrange（準備）
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/items");

        // Act（実行）
        String result = globalControllerAdvice.requestURI(request);

        // Assert（検証）
        assertEquals("/items", result);
    }

    @Test
    void 未ログイン時はゲストが返却されること() {
        // Arrange（準備）
        Principal principal = null;

        // Act（実行）
        String result = globalControllerAdvice.loginUserInfo(principal);

        // Assert（検証）
        assertEquals("ゲスト", result);
    }

    @Test
    void 所属部署ありの社員が存在する場合は8桁ゼロ埋めIDと部署名付きで返却されること() {
        // Arrange（準備）
        Department dept = new Department();
        dept.setId(1L);
        dept.setName("総務部");

        Employee employee = new Employee();
        employee.setId(1L);
        employee.setName("太郎");
        employee.setDepartment(dept);

        Principal principal = () -> "1";
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        // Act（実行）
        String result = globalControllerAdvice.loginUserInfo(principal);

        // Assert（検証）
        assertEquals("太郎（00000001）: 総務部", result);
    }

    @Test
    void 所属部署がnullの社員が存在する場合は未所属として返却されること() {
        // Arrange（準備）
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setName("太郎");
        employee.setDepartment(null);

        Principal principal = () -> "1";
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        // Act（実行）
        String result = globalControllerAdvice.loginUserInfo(principal);

        // Assert（検証）
        assertEquals("太郎（00000001）: 未所属", result);
    }

    @Test
    void 社員が見つからない場合は不明なユーザーが返却されること() {
        // Arrange（準備）
        Principal principal = () -> "999";
        when(employeeRepository.findById(999L)).thenReturn(Optional.empty());

        // Act（実行）
        String result = globalControllerAdvice.loginUserInfo(principal);

        // Assert（検証）
        assertEquals("不明なユーザー", result);
    }

    @Test
    void Principal名が非数値の場合はそのままの文字列が返却されること() {
        // Arrange（準備）
        Principal principal = () -> "admin";

        // Act（実行）
        String result = globalControllerAdvice.loginUserInfo(principal);

        // Assert（検証）
        assertEquals("admin", result);
    }
}