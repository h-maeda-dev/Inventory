// src/main/java/com/example/inventory/application/dto/PasswordResetApprovalDto.java
package com.example.inventory.application.dto;

import java.time.LocalDateTime;

/**
 * 管理者向けパスワードリセット承認一覧画面へ渡すDTO。
 * トークンやパスワードハッシュ等の秘密情報を画面へ公開しないために使用します。
 */
public record PasswordResetApprovalDto(
        Long id,
        LocalDateTime requestedAt,
        String employeeDisplayName,
        String employeeEmail) {
}