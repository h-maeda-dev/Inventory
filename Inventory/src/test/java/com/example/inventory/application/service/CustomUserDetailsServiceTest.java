// src/test/java/com/example/inventory/application/service/CustomUserDetailsServiceTest.java
package com.example.inventory.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.example.inventory.domain.model.Employee;
import com.example.inventory.domain.model.Role;
import com.example.inventory.domain.repository.EmployeeRepository;

@ExtendWith(MockitoExtension.class)
public class CustomUserDetailsServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private LoginAttemptService loginAttemptService;

    @InjectMocks
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void 社員IDが数値でない場合はUsernameNotFoundExceptionが発生すること() {
        // Arrange（準備）
        String invalidUsername = "abc";

        // Act & Assert（実行・検証）
        UsernameNotFoundException exception = assertThrows(UsernameNotFoundException.class, () -> {
            customUserDetailsService.loadUserByUsername(invalidUsername);
        });
        assertEquals("社員IDは数値で入力してください", exception.getMessage());
        verify(employeeRepository, never()).findById(any(Long.class));
    }

    @Test
    void 存在しない社員IDの場合はUsernameNotFoundExceptionが発生すること() {
        // Arrange（準備）
        when(employeeRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert（実行・検証）
        UsernameNotFoundException exception = assertThrows(UsernameNotFoundException.class, () -> {
            customUserDetailsService.loadUserByUsername("999");
        });
        assertEquals("ユーザーが見つかりません: 999", exception.getMessage());
    }

    @Test
    void 未ロックの社員IDを指定するとロックなし状態のUserDetailsが返されること() {
        // Arrange（準備）
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setPassword("encodedPassword");
        employee.setRole(Role.USER);
        employee.setAccountNonLocked(true);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        // Act（実行）
        UserDetails userDetails = customUserDetailsService.loadUserByUsername("1");

        // Assert（検証）
        assertEquals("1", userDetails.getUsername());
        assertEquals("encodedPassword", userDetails.getPassword());
        assertTrue(userDetails.isAccountNonLocked());
        assertTrue(userDetails.getAuthorities().stream()
                .anyMatch(a -> "ROLE_USER".equals(a.getAuthority())));
        verify(loginAttemptService, never()).unlockWhenTimeExpired(any(Employee.class));
    }

    @Test
    void ロック中の社員でも解除期限到来済みなら未ロック状態のUserDetailsが返されること() {
        // Arrange（準備）
        Employee employee = new Employee();
        employee.setId(2L);
        employee.setPassword("encodedPassword");
        employee.setRole(Role.ADMIN);
        employee.setAccountNonLocked(false);

        when(employeeRepository.findById(2L)).thenReturn(Optional.of(employee));
        when(loginAttemptService.unlockWhenTimeExpired(employee)).thenReturn(true);

        // Act（実行）
        UserDetails userDetails = customUserDetailsService.loadUserByUsername("2");

        // Assert（検証）
        assertTrue(userDetails.isAccountNonLocked());
        assertTrue(userDetails.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())));
        verify(loginAttemptService, times(1)).unlockWhenTimeExpired(employee);
    }

    @Test
    void ロック中の社員で解除期限前の場合はロック状態のUserDetailsが返されること() {
        // Arrange（準備）
        Employee employee = new Employee();
        employee.setId(3L);
        employee.setPassword("encodedPassword");
        employee.setRole(Role.USER);
        employee.setAccountNonLocked(false);

        when(employeeRepository.findById(3L)).thenReturn(Optional.of(employee));
        when(loginAttemptService.unlockWhenTimeExpired(employee)).thenReturn(false);

        // Act（実行）
        UserDetails userDetails = customUserDetailsService.loadUserByUsername("3");

        // Assert（検証）
        assertFalse(userDetails.isAccountNonLocked());
        verify(loginAttemptService, times(1)).unlockWhenTimeExpired(employee);
    }
}