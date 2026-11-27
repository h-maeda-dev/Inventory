// src/test/java/com/example/inventory/application/service/NotificationServiceTest.java
package com.example.inventory.application.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.inventory.domain.model.Employee;
import com.example.inventory.domain.model.RequestStatus;
import com.example.inventory.domain.model.Role;
import com.example.inventory.domain.repository.EmployeeRepository;

@ExtendWith(MockitoExtension.class)
public class NotificationServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private EmployeeRepository employeeRepository;

    @InjectMocks
    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(notificationService, "baseUrl", "http://localhost:8080");
    }

    @Test
    void 新規申請通知が全管理者へ送信されること() {
        // Arrange（準備）
        when(employeeRepository.findByRole(Role.ADMIN)).thenReturn(createTwoAdmins());

        // Act（実行）
        notificationService.sendRequestNotification("一般 太郎（00000002）: 総務部");

        // Assert（検証）
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(2)).send(captor.capture());
        List<SimpleMailMessage> messages = captor.getAllValues();
        assertEquals("admin1@example.com", messages.get(0).getTo()[0]);
        assertEquals("admin2@example.com", messages.get(1).getTo()[0]);
        assertEquals("[備品管理システム] 新規申請がありました", messages.get(0).getSubject());
        assertTrue(messages.get(0).getText().contains("一般 太郎（00000002）: 総務部さんから新規申請が提出されました。"));
        assertTrue(messages.get(0).getText().contains("http://localhost:8080"));
    }

    @Test
    void 在庫低下アラートが全管理者へ送信されること() {
        // Arrange（準備）
        when(employeeRepository.findByRole(Role.ADMIN)).thenReturn(createTwoAdmins());

        // Act（実行）
        notificationService.sendLowStockAlert("コピー用紙 A4", 2);

        // Assert（検証）
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(2)).send(captor.capture());
        List<SimpleMailMessage> messages = captor.getAllValues();
        assertEquals("admin1@example.com", messages.get(0).getTo()[0]);
        assertEquals("admin2@example.com", messages.get(1).getTo()[0]);
        assertEquals("[備品管理システム] 在庫低下アラート", messages.get(0).getSubject());
        assertTrue(messages.get(0).getText().contains("コピー用紙 A4 の利用可能在庫（個体数）が 2 になりました。"));
    }

    @Test
    void 申請承認結果通知が申請者へ送信されること() {
        // Arrange（準備）
        String recipientEmail = "user@example.com";

        // Act（実行）
        notificationService.sendApprovalResultNotification(recipientEmail, 10L, RequestStatus.APPROVED);

        // Assert（検証）
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(1)).send(captor.capture());
        SimpleMailMessage message = captor.getValue();
        assertEquals(recipientEmail, message.getTo()[0]);
        assertEquals("[備品管理システム] 申請結果のお知らせ", message.getSubject());
        assertTrue(message.getText().contains("あなたの申請（ID: 10）が承認されました。"));
    }

    @Test
    void 申請却下結果通知が申請者へ送信されること() {
        // Arrange（準備）
        String recipientEmail = "user@example.com";

        // Act（実行）
        notificationService.sendApprovalResultNotification(recipientEmail, 11L, RequestStatus.REJECTED);

        // Assert（検証）
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(1)).send(captor.capture());
        SimpleMailMessage message = captor.getValue();
        assertEquals(recipientEmail, message.getTo()[0]);
        assertEquals("[備品管理システム] 申請結果のお知らせ", message.getSubject());
        assertTrue(message.getText().contains("あなたの申請（ID: 11）が却下されました。"));
    }

    @Test
    void 期日前リマインド通知が申請者へ送信されること() {
        // Arrange（準備）
        String recipientEmail = "user@example.com";

        // Act（実行）
        notificationService.sendRemindNotification(recipientEmail, 12L);

        // Assert（検証）
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(1)).send(captor.capture());
        SimpleMailMessage message = captor.getValue();
        assertEquals(recipientEmail, message.getTo()[0]);
        assertEquals("[備品管理システム] 返却期限が近づいています", message.getSubject());
        assertTrue(message.getText().contains("貸出中の備品（申請ID: 12）の返却期限が3営業日後に迫っています。"));
    }

    @Test
    void 返却期限超過の督促通知が申請者へ送信されること() {
        // Arrange（準備）
        String recipientEmail = "user@example.com";

        // Act（実行）
        notificationService.sendOverdueNotification(recipientEmail, 13L);

        // Assert（検証）
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(1)).send(captor.capture());
        SimpleMailMessage message = captor.getValue();
        assertEquals(recipientEmail, message.getTo()[0]);
        assertEquals("[備品管理システム] 【督促】返却期限を超過しています", message.getSubject());
        assertTrue(message.getText().contains("貸出中の備品（申請ID: 13）の返却期限を過ぎています。"));
    }

    @Test
    void パスワード再設定URL通知が申請者へ送信されること() {
        // Arrange（準備）
        String recipientEmail = "user@example.com";
        String token = "sample-token-123";

        // Act（実行）
        notificationService.sendPasswordResetUrl(recipientEmail, token);

        // Assert（検証）
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(1)).send(captor.capture());
        SimpleMailMessage message = captor.getValue();
        assertEquals(recipientEmail, message.getTo()[0]);
        assertEquals("[備品管理システム] パスワード再設定URLのお知らせ", message.getSubject());
        assertTrue(message.getText().contains("http://localhost:8080/password-reset/form?token=sample-token-123"));
    }

    @Test
    void メール送信失敗時に例外が外部へ再スローされず正常終了すること() {
        // Arrange（準備）
        doThrow(new RuntimeException("SMTP接続失敗"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        // Act & Assert（実行・検証）
        assertDoesNotThrow(() -> {
            notificationService.sendRemindNotification("user@example.com", 99L);
        });
        verify(mailSender, times(1)).send(any(SimpleMailMessage.class));
    }

    private List<Employee> createTwoAdmins() {
        Employee admin1 = new Employee();
        admin1.setEmail("admin1@example.com");
        admin1.setRole(Role.ADMIN);

        Employee admin2 = new Employee();
        admin2.setEmail("admin2@example.com");
        admin2.setRole(Role.ADMIN);

        return List.of(admin1, admin2);
    }
}