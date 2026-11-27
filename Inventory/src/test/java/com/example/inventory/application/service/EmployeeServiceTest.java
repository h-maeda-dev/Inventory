// src/test/java/com/example/inventory/application/service/EmployeeServiceTest.java
package com.example.inventory.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.inventory.domain.model.Department;
import com.example.inventory.domain.model.Employee;
import com.example.inventory.domain.model.Role;
import com.example.inventory.domain.repository.DepartmentRepository;
import com.example.inventory.domain.repository.EmployeeRepository;
import com.example.inventory.presentation.form.EmployeeEditForm;
import com.example.inventory.presentation.form.EmployeeForm;

@ExtendWith(MockitoExtension.class)
public class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private EmployeeService employeeService;

    @Test
    void 全ての社員が取得できること() {
        // Arrange（準備）
        Employee e1 = new Employee();
        e1.setName("テスト社員A");
        Employee e2 = new Employee();
        e2.setName("テスト社員B");
        when(employeeRepository.findAll()).thenReturn(Arrays.asList(e1, e2));

        // Act（実行）
        List<Employee> result = employeeService.getAllEmployees();

        // Assert（検証）
        assertEquals(2, result.size());
        verify(employeeRepository, times(1)).findAll();
    }

    @Test
    void 新規社員の登録が正しく行われること() {
        // Arrange（準備）
        EmployeeForm form = new EmployeeForm();
        form.setName("新規社員");
        form.setEmail("test@example.com");
        form.setPassword("rawpassword");
        form.setRole(Role.USER);
        form.setDepartmentId(1L);

        Department dept = new Department();
        dept.setId(1L);

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));
        when(passwordEncoder.encode("rawpassword")).thenReturn("encodedpassword");

        // Act（実行）
        employeeService.saveEmployee(form);

        // Assert（検証）
        verify(employeeRepository, times(1)).save(argThat(emp ->
            emp.getName().equals("新規社員") &&
            emp.getEmail().equals("test@example.com") &&
            emp.getPassword().equals("encodedpassword") &&
            emp.getDepartment().getId().equals(1L)
        ));
    }

    @Test
    void 存在しない部署を指定して社員登録すると例外が発生すること() {
        // Arrange（準備）
        EmployeeForm form = new EmployeeForm();
        form.setDepartmentId(99L);
        when(departmentRepository.findById(99L)).thenReturn(Optional.empty());

        // Act & Assert（実行・検証）
        assertThrows(IllegalArgumentException.class, () -> {
            employeeService.saveEmployee(form);
        });
        verify(employeeRepository, never()).save(any(Employee.class));
    }

    @Test
    void 存在するIDで社員情報を取得できること() {
        // Arrange（準備）
        Employee emp = new Employee();
        emp.setId(1L);
        emp.setName("取得対象社員");
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));

        // Act（実行）
        Employee result = employeeService.getEmployee(1L);

        // Assert（検証）
        assertEquals(1L, result.getId());
        assertEquals("取得対象社員", result.getName());
    }

    @Test
    void 存在しないIDで社員情報を取得すると例外が発生すること() {
        // Arrange（準備）
        when(employeeRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert（実行・検証）
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            employeeService.getEmployee(999L);
        });
        assertEquals("指定された社員が見つかりません", exception.getMessage());
    }

    @Test
    void 社員更新時にパスワード入力がある場合は暗号化して更新されること() {
        // Arrange（準備）
        Employee existing = new Employee();
        existing.setId(1L);
        existing.setName("旧氏名");
        existing.setEmail("old@example.com");
        existing.setPassword("oldEncoded");
        existing.setRole(Role.USER);

        Department newDept = new Department();
        newDept.setId(2L);
        newDept.setName("開発部");

        EmployeeEditForm form = new EmployeeEditForm();
        form.setId(1L);
        form.setName("新氏名");
        form.setEmail("new@example.com");
        form.setPassword("NewPass123");
        form.setRole(Role.ADMIN);
        form.setDepartmentId(2L);

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(newDept));
        when(passwordEncoder.encode("NewPass123")).thenReturn("newEncoded");

        // Act（実行）
        employeeService.updateEmployee(form);

        // Assert（検証）
        assertEquals("新氏名", existing.getName());
        assertEquals("new@example.com", existing.getEmail());
        assertEquals("newEncoded", existing.getPassword());
        assertEquals(Role.ADMIN, existing.getRole());
        assertEquals(newDept, existing.getDepartment());
        verify(passwordEncoder, times(1)).encode("NewPass123");
        verify(employeeRepository, times(1)).save(existing);
    }

    @Test
    void 社員更新時にパスワードが空文字の場合は既存パスワードが維持されること() {
        // Arrange（準備）
        Employee existing = new Employee();
        existing.setId(1L);
        existing.setPassword("oldEncoded");

        Department dept = new Department();
        dept.setId(1L);

        EmployeeEditForm form = new EmployeeEditForm();
        form.setId(1L);
        form.setName("更新後氏名");
        form.setEmail("updated@example.com");
        form.setPassword("");
        form.setRole(Role.USER);
        form.setDepartmentId(1L);

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));

        // Act（実行）
        employeeService.updateEmployee(form);

        // Assert（検証）
        assertEquals("oldEncoded", existing.getPassword());
        assertEquals("更新後氏名", existing.getName());
        verify(passwordEncoder, never()).encode(anyString());
        verify(employeeRepository, times(1)).save(existing);
    }

    @Test
    void 指定したIDの社員が削除されること() {
        // Arrange（準備）
        Long employeeId = 1L;

        // Act（実行）
        employeeService.deleteEmployee(employeeId);

        // Assert（検証）
        verify(employeeRepository, times(1)).deleteById(1L);
    }
}