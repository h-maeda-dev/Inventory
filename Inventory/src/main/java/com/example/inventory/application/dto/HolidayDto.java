// src/main/java/com/example/inventory/application/dto/HolidayDto.java
package com.example.inventory.application.dto;

import java.time.LocalDate;

/**
 * 管理者向け休業日マスタ一覧画面へ渡すDTO。
 */
public record HolidayDto(
        LocalDate holidayDate,
        String holidayName) {
}