// src/main/java/com/example/inventory/application/dto/EmployeeViewDto.java
package com.example.inventory.application.dto;

/**
 * 管理者向け社員一覧画面へ渡すDTO。
 * パスワードハッシュやロック制御情報を除外して表示用項目のみを保持します。
 */
public record EmployeeViewDto(
        Long id,
        String displayName,
        String email,
        String role) {
}