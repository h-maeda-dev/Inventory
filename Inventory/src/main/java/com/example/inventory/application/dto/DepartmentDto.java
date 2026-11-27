// src/main/java/com/example/inventory/application/dto/DepartmentDto.java
package com.example.inventory.application.dto;

/**
 * 部署一覧および社員登録・編集画面のプルダウン表示用DTO。
 */
public record DepartmentDto(
        Long id,
        String name) {
}