// src/test/java/com/example/inventory/application/service/HolidayServiceTest.java
package com.example.inventory.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.charset.Charset;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import com.example.inventory.domain.model.Holiday;
import com.example.inventory.domain.repository.HolidayRepository;

@ExtendWith(MockitoExtension.class)
public class HolidayServiceTest {

    @Mock
    private HolidayRepository holidayRepository;

    @InjectMocks
    private HolidayService holidayService;

    @Test
    void 全ての休業日が取得できること() {
        // Arrange（準備）
        Holiday h1 = new Holiday();
        h1.setHolidayDate(LocalDate.of(2026, 1, 1));
        Holiday h2 = new Holiday();
        h2.setHolidayDate(LocalDate.of(2026, 5, 3));
        when(holidayRepository.findAll()).thenReturn(Arrays.asList(h1, h2));

        // Act（実行）
        List<Holiday> result = holidayService.getAllHolidays();

        // Assert（検証）
        assertEquals(2, result.size());
        verify(holidayRepository, times(1)).findAll();
    }

    @Test
    void 休業日の追加がリポジトリに正しく渡されること() {
        // Arrange（準備）
        LocalDate targetDate = LocalDate.of(2026, 12, 25);

        // Act（実行）
        holidayService.addHoliday(targetDate, "クリスマス休業");

        // Assert（検証）
        verify(holidayRepository, times(1)).save(argThat(h ->
            h.getHolidayDate().equals(targetDate) && h.getHolidayName().equals("クリスマス休業")
        ));
    }

    @Test
    void 営業日計算が正しく行われること_週末と祝日をスキップする() {
        // Arrange（準備）: 2026-11-05(木) から 3営業日前を算出
        // 11/4(水)=1営業日前、11/3(火:祝)スキップ、11/2(月)=2営業日前、11/1(日)・10/31(土)スキップ、10/30(金)=3営業日前
        LocalDate targetDate = LocalDate.of(2026, 11, 5);
        when(holidayRepository.existsById(LocalDate.of(2026, 11, 4))).thenReturn(false);
        when(holidayRepository.existsById(LocalDate.of(2026, 11, 3))).thenReturn(true);
        when(holidayRepository.existsById(LocalDate.of(2026, 11, 2))).thenReturn(false);
        when(holidayRepository.existsById(LocalDate.of(2026, 10, 30))).thenReturn(false);

        // Act（実行）
        LocalDate result = holidayService.calculateBusinessDaysBefore(targetDate, 3);

        // Assert（検証）
        assertEquals(LocalDate.of(2026, 10, 30), result);
        verify(holidayRepository, times(1)).existsById(LocalDate.of(2026, 11, 3));
    }

    @Test
    void 指定した日付の休業日が削除されること() {
        // Arrange（準備）
        LocalDate deleteDate = LocalDate.of(2026, 12, 25);

        // Act（実行）
        holidayService.deleteHoliday(deleteDate);

        // Assert（検証）
        verify(holidayRepository, times(1)).deleteById(deleteDate);
    }

    @Test
    void Shift_JIS形式のCSVから休業日を一括インポートできること() {
        // Arrange（準備）
        String csv = "国民の祝日・休日月日,国民の祝日・休日名称\n2026/1/1,元日\n2026/2/11,建国記念の日\n";
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "syukujitsu.csv",
                "text/csv",
                csv.getBytes(Charset.forName("Shift_JIS")));

        // Act（実行）
        holidayService.importCsv(file);

        // Assert（検証）
        ArgumentCaptor<Holiday> captor = ArgumentCaptor.forClass(Holiday.class);
        verify(holidayRepository, times(2)).save(captor.capture());
        List<Holiday> savedHolidays = captor.getAllValues();
        assertEquals(LocalDate.of(2026, 1, 1), savedHolidays.get(0).getHolidayDate());
        assertEquals("元日", savedHolidays.get(0).getHolidayName());
        assertEquals(LocalDate.of(2026, 2, 11), savedHolidays.get(1).getHolidayDate());
        assertEquals("建国記念の日", savedHolidays.get(1).getHolidayName());
    }

    @Test
    void CSVファイルの読み込みに失敗した場合はRuntimeExceptionが発生すること() throws IOException {
        // Arrange（準備）
        MultipartFile brokenFile = mock(MultipartFile.class);
        when(brokenFile.getInputStream()).thenThrow(new IOException("ストリーム読込エラー"));

        // Act & Assert（実行・検証）
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            holidayService.importCsv(brokenFile);
        });
        assertEquals("CSVファイルの読み込みに失敗しました", exception.getMessage());
    }
}