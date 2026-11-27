// src/test/java/com/example/inventory/application/service/PasswordResetServiceTest.java
package com.example.inventory.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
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
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.inventory.domain.model.Employee;
import com.example.inventory.domain.model.PasswordResetRequest;
import com.example.inventory.domain.repository.EmployeeRepository;
import com.example.inventory.domain.repository.PasswordResetRequestRepository;

@ExtendWith(MockitoExtension.class)
public class PasswordResetServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private PasswordResetRequestRepository resetRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private PasswordResetService passwordResetService;

    @Test
    void パスワードリセット申請が正常に作成されること() {
        // Arrange（準備）
        Employee emp = new Employee();
        emp.setId(1L);
        emp.setEmail("test@example.com");
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));

        // Act（実行）
        passwordResetService.requestReset(1L, "test@example.com");

        // Assert（検証）
        verify(resetRepository, times(1)).save(argThat(req ->
            req.getEmployee().getId().equals(1L) &&
            req.getToken() != null &&
            !req.getIsApproved()
        ));
    }

    @Test
    void 申請時にメールアドレスが不一致の場合は例外が発生すること() {
        // Arrange（準備）
        Employee emp = new Employee();
        emp.setId(1L);
        emp.setEmail("test@example.com");
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));

        // Act & Assert（実行・検証）
        assertThrows(IllegalArgumentException.class, () -> {
            passwordResetService.requestReset(1L, "wrong@example.com");
        });
    }

    @Test
    void 管理者が承認するとフラグが更新されメールが送信されること() {
        // Arrange（準備）
        PasswordResetRequest req = new PasswordResetRequest();
        req.setId(10L);
        req.setToken("dummy-token");
        Employee emp = new Employee();
        emp.setEmail("test@example.com");
        req.setEmployee(emp);
        req.setIsApproved(false);

        when(resetRepository.findById(10L)).thenReturn(Optional.of(req));

        // Act（実行）
        passwordResetService.approveRequest(10L);

        // Assert（検証）
        assertTrue(req.getIsApproved());
        verify(resetRepository, times(1)).save(req);
        verify(notificationService, times(1)).sendPasswordResetUrl("test@example.com", "dummy-token");
    }

    @Test
    void トークンを使用したパスワード更新が正常に行われること() {
        // Arrange（準備）
        PasswordResetRequest req = new PasswordResetRequest();
        req.setToken("valid-token");
        req.setIsApproved(true);
        req.setIsUsed(false);
        req.setExpiresAt(LocalDateTime.now().plusHours(1));
        Employee emp = new Employee();
        req.setEmployee(emp);

        when(resetRepository.findByToken("valid-token")).thenReturn(Optional.of(req));
        when(passwordEncoder.encode("newPassword")).thenReturn("encoded");

        // Act（実行）
        passwordResetService.updatePasswordWithToken("valid-token", "newPassword");

        // Assert（検証）
        assertTrue(req.getIsUsed());
        assertEquals("encoded", emp.getPassword());
        verify(employeeRepository, times(1)).save(emp);
        verify(resetRepository, times(1)).save(req);
    }

    @Test
    void 存在しないトークンでパスワード更新すると例外が発生すること() {
        // Arrange（準備）
        when(resetRepository.findByToken("unknown-token")).thenReturn(Optional.empty());

        // Act & Assert（実行・検証）
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            passwordResetService.updatePasswordWithToken("unknown-token", "newPass");
        });
        assertEquals("無効なトークンです", exception.getMessage());
        verify(employeeRepository, never()).save(any(Employee.class));
    }

    @Test
    void 使用済みトークンでパスワード更新すると例外が発生すること() {
        // Arrange（準備）
        PasswordResetRequest req = new PasswordResetRequest();
        req.setToken("used-token");
        req.setIsApproved(true);
        req.setIsUsed(true);
        req.setExpiresAt(LocalDateTime.now().plusHours(1));
        when(resetRepository.findByToken("used-token")).thenReturn(Optional.of(req));

        // Act & Assert（実行・検証）
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            passwordResetService.updatePasswordWithToken("used-token", "newPass");
        });
        assertEquals("このトークンは期限切れ、または既に使用されています", exception.getMessage());
        verify(employeeRepository, never()).save(any(Employee.class));
    }

    @Test
    void 未承認トークンでパスワード更新すると例外が発生すること() {
        // Arrange（準備）
        PasswordResetRequest req = new PasswordResetRequest();
        req.setToken("unapproved-token");
        req.setIsApproved(false);
        req.setIsUsed(false);
        req.setExpiresAt(LocalDateTime.now().plusHours(1));
        when(resetRepository.findByToken("unapproved-token")).thenReturn(Optional.of(req));

        // Act & Assert（実行・検証）
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            passwordResetService.updatePasswordWithToken("unapproved-token", "newPass");
        });
        assertEquals("このトークンは期限切れ、または既に使用されています", exception.getMessage());
        verify(employeeRepository, never()).save(any(Employee.class));
    }

    @Test
    void 期限切れトークンでパスワード更新すると例外が発生すること() {
        // Arrange（準備）
        PasswordResetRequest req = new PasswordResetRequest();
        req.setToken("expired-token");
        req.setIsApproved(true);
        req.setIsUsed(false);
        req.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(resetRepository.findByToken("expired-token")).thenReturn(Optional.of(req));

        // Act & Assert（実行・検証）
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            passwordResetService.updatePasswordWithToken("expired-token", "newPass");
        });
        assertEquals("このトークンは期限切れ、または既に使用されています", exception.getMessage());
        verify(employeeRepository, never()).save(any(Employee.class));
    }

    @Test
    void ログイン中ユーザーのパスワード変更で暗号化され保存されること() {
        // Arrange（準備）
        Employee emp = new Employee();
        emp.setId(1L);
        emp.setPassword("oldEncoded");
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));
        when(passwordEncoder.encode("newPass")).thenReturn("encodedNewPass");

        // Act（実行）
        passwordResetService.updatePassword(1L, "newPass");

        // Assert（検証）
        assertEquals("encodedNewPass", emp.getPassword());
        verify(employeeRepository, times(1)).save(emp);
    }
}