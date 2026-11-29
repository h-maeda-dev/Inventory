// src/test/java/com/example/inventory/presentation/controller/AdminHolidayControllerTest.java
package com.example.inventory.presentation.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.multipart.MultipartFile;

import com.example.inventory.SecurityConfig;
import com.example.inventory.application.dto.HolidayDto;
import com.example.inventory.application.service.CustomUserDetailsService;
import com.example.inventory.application.service.HolidayService;
import com.example.inventory.domain.model.Holiday;
import com.example.inventory.domain.repository.EmployeeRepository;
import com.example.inventory.presentation.handler.CustomAuthenticationFailureHandler;
import com.example.inventory.presentation.handler.CustomAuthenticationSuccessHandler;

@WebMvcTest(AdminHolidayController.class)
@Import({SecurityConfig.class, CustomAuthenticationSuccessHandler.class, CustomAuthenticationFailureHandler.class})
public class AdminHolidayControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HolidayService holidayService;
    @MockitoBean
    private EmployeeRepository employeeRepository;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void 休業日一覧画面でHolidayDtoリストが表示されること() throws Exception {
        // Arrange（準備）
        Holiday holiday = new Holiday();
        holiday.setHolidayDate(LocalDate.of(2026, 1, 1));
        holiday.setHolidayName("元日");
        when(holidayService.getAllHolidays()).thenReturn(List.of(holiday));

        // Act（実行）
        MvcResult result = mockMvc.perform(get("/admin/holidays")
                .with(user("99").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_holidays"))
                .andExpect(model().attributeExists("holidays"))
                .andReturn();

        // Assert（検証）
        List<?> holidays = (List<?>) result.getModelAndView().getModel().get("holidays");
        assertEquals(1, holidays.size());
        HolidayDto dto = assertInstanceOf(HolidayDto.class, holidays.get(0));
        assertEquals(new HolidayDto(LocalDate.of(2026, 1, 1), "元日"), dto);
    }

    @Test
    void 休業日追加が実行され一覧画面へリダイレクトすること() throws Exception {
        // Arrange（準備）: 休業日の日付と名称

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/holidays/add")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("holidayDate", "2026-12-25")
                .param("holidayName", "クリスマス休業"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/holidays"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(holidayService, times(1)).addHoliday(LocalDate.of(2026, 12, 25), "クリスマス休業");
    }

    @Test
    void 休業日削除が実行され一覧画面へリダイレクトすること() throws Exception {
        // Arrange（準備）
        Holiday holiday = new Holiday();
        holiday.setHolidayDate(LocalDate.of(2026, 12, 25));
        holiday.setHolidayName("クリスマス休業");
        when(holidayService.getAllHolidays()).thenReturn(List.of(holiday));

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/holidays/2026-12-25/delete")
                .with(user("99").roles("ADMIN"))
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/holidays"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(holidayService, times(1)).deleteHoliday(LocalDate.of(2026, 12, 25));
    }

    @Test
    void 空ファイルをCSVインポートしようとするとエラーメッセージが設定され処理されないこと() throws Exception {
        // Arrange（準備）
        MockMultipartFile emptyFile = new MockMultipartFile("file", "empty.csv", "text/csv", new byte[0]);

        // Act & Assert（実行・検証）
        mockMvc.perform(multipart("/admin/holidays/import")
                .file(emptyFile)
                .with(user("99").roles("ADMIN"))
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/holidays"))
                .andExpect(flash().attributeExists("errorMessage"));

        verify(holidayService, never()).importCsv(any(MultipartFile.class));
    }

    @Test
    void 正常なCSVファイルのインポートで成功メッセージが設定されること() throws Exception {
        // Arrange（準備）
        MockMultipartFile csvFile = new MockMultipartFile(
                "file",
                "syukujitsu.csv",
                "text/csv",
                "日付,名称\n2026/1/1,元日\n".getBytes(StandardCharsets.UTF_8));

        // Act & Assert（実行・検証）
        mockMvc.perform(multipart("/admin/holidays/import")
                .file(csvFile)
                .with(user("99").roles("ADMIN"))
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/holidays"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(holidayService, times(1)).importCsv(any(MultipartFile.class));
    }

    @Test
    void CSVインポート中に例外が発生するとエラーメッセージが設定されること() throws Exception {
        // Arrange（準備）
        MockMultipartFile csvFile = new MockMultipartFile(
                "file",
                "broken.csv",
                "text/csv",
                "broken-content".getBytes(StandardCharsets.UTF_8));
        doThrow(new RuntimeException("CSVファイルの読み込みに失敗しました"))
                .when(holidayService).importCsv(any(MultipartFile.class));

        // Act & Assert（実行・検証）
        mockMvc.perform(multipart("/admin/holidays/import")
                .file(csvFile)
                .with(user("99").roles("ADMIN"))
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/holidays"))
                .andExpect(flash().attributeExists("errorMessage"));
    }

    @Test
    void 一般社員が休業日管理画面へアクセスすると403になること() throws Exception {
        // Arrange（準備）: ROLE_USER 権限でのアクセス

        // Act & Assert（実行・検証）
        mockMvc.perform(get("/admin/holidays")
                .with(user("1").roles("USER")))
                .andExpect(status().isForbidden());
    }
}