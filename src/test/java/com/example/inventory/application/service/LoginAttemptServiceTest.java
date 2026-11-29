// src/test/java/com/example/inventory/application/service/LoginAttemptServiceTest.java
package com.example.inventory.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.inventory.domain.model.Employee;
import com.example.inventory.domain.repository.EmployeeRepository;

@ExtendWith(MockitoExtension.class)
public class LoginAttemptServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @InjectMocks
    private LoginAttemptService loginAttemptService;

    @Test
    void ロック期間が過ぎている場合にロックが自動解除され失敗回数がリセットされること() {
        // Arrange（準備）
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setAccountNonLocked(false);
        employee.setFailedAttempt(5);
        employee.setLockTime(LocalDateTime.now().minusMinutes(16));

        // Act（実行）
        boolean result = loginAttemptService.unlockWhenTimeExpired(employee);

        // Assert（検証）
        assertTrue(result);
        assertTrue(employee.isAccountNonLocked());
        assertNull(employee.getLockTime());
        assertEquals(0, employee.getFailedAttempt());
        verify(employeeRepository, times(1)).save(employee);
    }

    @Test
    void ロック期間がまだ過ぎていない場合はロックが解除されないこと() {
        // Arrange（準備）
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setAccountNonLocked(false);
        employee.setFailedAttempt(5);
        employee.setLockTime(LocalDateTime.now().minusMinutes(5));

        // Act（実行）
        boolean result = loginAttemptService.unlockWhenTimeExpired(employee);

        // Assert（検証）
        assertFalse(result);
        assertFalse(employee.isAccountNonLocked());
        assertNotNull(employee.getLockTime());
        assertEquals(5, employee.getFailedAttempt());
        verify(employeeRepository, never()).save(any(Employee.class));
    }

    @Test
    void ログイン失敗時に失敗回数が0から1へ加算されロックはされないこと() {
        // Arrange（準備）
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setFailedAttempt(0);
        employee.setAccountNonLocked(true);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        // Act（実行）
        loginAttemptService.loginFailed("1");

        // Assert（検証）
        assertEquals(1, employee.getFailedAttempt());
        assertTrue(employee.isAccountNonLocked());
        assertNull(employee.getLockTime());
        verify(employeeRepository, times(1)).save(employee);
    }

    @Test
    void ログイン失敗が5回目に到達するとアカウントがロックされること() {
        // Arrange（準備）
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setFailedAttempt(4);
        employee.setAccountNonLocked(true);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        // Act（実行）
        loginAttemptService.loginFailed("1");

        // Assert（検証）
        assertEquals(5, employee.getFailedAttempt());
        assertFalse(employee.isAccountNonLocked());
        assertNotNull(employee.getLockTime());
        verify(employeeRepository, times(1)).save(employee);
    }

    @Test
    void 既にロック中のユーザーでログイン失敗しても保存処理は行われないこと() {
        // Arrange（準備）
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setFailedAttempt(5);
        employee.setAccountNonLocked(false);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        // Act（実行）
        loginAttemptService.loginFailed("1");

        // Assert（検証）
        assertEquals(5, employee.getFailedAttempt());
        verify(employeeRepository, never()).save(any(Employee.class));
    }

    @Test
    void 非数値のユーザー名でログイン失敗した場合は例外にならず保存されないこと() {
        // Arrange（準備）
        String invalidUsername = "not-a-number";

        // Act（実行）
        loginAttemptService.loginFailed(invalidUsername);

        // Assert（検証）
        verify(employeeRepository, never()).findById(any(Long.class));
        verify(employeeRepository, never()).save(any(Employee.class));
    }

    @Test
    void ログイン成功時に失敗回数が1以上なら0へリセットされ保存されること() {
        // Arrange（準備）
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setFailedAttempt(2);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        // Act（実行）
        loginAttemptService.loginSucceeded("1");

        // Assert（検証）
        assertEquals(0, employee.getFailedAttempt());
        verify(employeeRepository, times(1)).save(employee);
    }

    @Test
    void ログイン成功時に失敗回数が0の場合は保存処理が実行されないこと() {
        // Arrange（準備）
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setFailedAttempt(0);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        // Act（実行）
        loginAttemptService.loginSucceeded("1");

        // Assert（検証）
        assertEquals(0, employee.getFailedAttempt());
        verify(employeeRepository, never()).save(any(Employee.class));
    }
}