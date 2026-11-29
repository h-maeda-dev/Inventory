// src/test/java/com/example/inventory/presentation/controller/AdminRequestWorkflowControllerTest.java
package com.example.inventory.presentation.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.example.inventory.SecurityConfig;
import com.example.inventory.application.dto.PendingRequestDto;
import com.example.inventory.application.dto.ReasonDto;
import com.example.inventory.application.dto.RequestViewDto;
import com.example.inventory.application.service.CustomUserDetailsService;
import com.example.inventory.application.service.ReasonService;
import com.example.inventory.application.service.RequestService;
import com.example.inventory.domain.model.Department;
import com.example.inventory.domain.model.Employee;
import com.example.inventory.domain.model.EquipmentStatus;
import com.example.inventory.domain.model.EquipmentUnit;
import com.example.inventory.domain.model.Item;
import com.example.inventory.domain.model.ItemType;
import com.example.inventory.domain.model.Request;
import com.example.inventory.domain.model.RequestStatus;
import com.example.inventory.domain.model.RequestType;
import com.example.inventory.domain.repository.EmployeeRepository;
import com.example.inventory.presentation.handler.CustomAuthenticationFailureHandler;
import com.example.inventory.presentation.handler.CustomAuthenticationSuccessHandler;

@WebMvcTest(AdminRequestWorkflowController.class)
@Import({SecurityConfig.class, CustomAuthenticationSuccessHandler.class, CustomAuthenticationFailureHandler.class})
public class AdminRequestWorkflowControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RequestService requestService;
    @MockitoBean
    private ReasonService reasonService;
    @MockitoBean
    private EmployeeRepository employeeRepository;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void 未承認申請一覧画面で備品と消耗品の2件がPendingRequestDtoとして表示されること() throws Exception {
        // Arrange（準備）
        Employee employee = createTestEmployee();
        LocalDateTime now = LocalDateTime.of(2026, 11, 27, 10, 0);
        Request borrowRequest = createBorrowRequest(1L, employee, now);
        Request consumeRequest = createConsumeRequest(2L, employee, now);

        when(requestService.getPendingRequests()).thenReturn(List.of(borrowRequest, consumeRequest));

        // Act（実行）
        MvcResult result = mockMvc.perform(get("/admin")
                .with(user("99").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_workflow"))
                .andExpect(model().attributeExists("pendingRequests"))
                .andReturn();

        // Assert（検証）
        List<?> pendingRequests = (List<?>) result.getModelAndView().getModel().get("pendingRequests");
        assertEquals(2, pendingRequests.size());

        PendingRequestDto borrowDto = assertInstanceOf(PendingRequestDto.class, pendingRequests.get(0));
        assertEquals("MacBook Pro 14", borrowDto.itemName());
        assertEquals("MBP-2026-001", borrowDto.managementCode());

        PendingRequestDto consumeDto = assertInstanceOf(PendingRequestDto.class, pendingRequests.get(1));
        assertEquals("コピー用紙 A4", consumeDto.itemName());
        assertNull(consumeDto.managementCode());
        assertEquals(3, consumeDto.quantity());
    }

    @Test
    void 申請承認が実行されワークフロー画面へリダイレクトすること() throws Exception {
        // Arrange（準備）: 申請ID 1 の承認リクエスト

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/requests/1/approve")
                .with(user("99").roles("ADMIN"))
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(requestService, times(1)).approveRequest(1L);
    }

    @Test
    void 却下確認画面でrequestDtoとrejectReasonsとrejectFormが設定されること() throws Exception {
        // Arrange（準備）
        Employee employee = createTestEmployee();
        Request borrowRequest = createBorrowRequest(1L, employee, LocalDateTime.of(2026, 11, 27, 10, 0));

        when(requestService.getRequest(1L)).thenReturn(borrowRequest);
        when(reasonService.getAllRejectReasons()).thenReturn(List.of(new ReasonDto(1L, "在庫不足のため")));

        // Act & Assert（実行・検証）
        mockMvc.perform(get("/admin/requests/1/reject-confirm")
                .with(user("99").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_reject_confirm"))
                .andExpect(model().attributeExists("requestDto", "rejectReasons", "rejectForm"));
    }

    @Test
    void 申請却下が成功するとワークフロー画面へリダイレクトすること() throws Exception {
        // Arrange（準備）: 却下事由IDと補足メモを指定

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/requests/1/reject")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("rejectReasonId", "2")
                .param("rejectNote", "別案件で優先利用"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(requestService, times(1)).rejectRequest(1L, 2L, "別案件で優先利用");
    }

    @Test
    void 却下事由未選択で送信した場合はrejectFormにエラーを保持して却下確認画面を再表示すること() throws Exception {
        // Arrange（準備）
        Employee employee = createTestEmployee();
        Request borrowRequest = createBorrowRequest(1L, employee, LocalDateTime.of(2026, 11, 27, 10, 0));

        when(requestService.getRequest(1L)).thenReturn(borrowRequest);
        when(reasonService.getAllRejectReasons()).thenReturn(List.of(new ReasonDto(1L, "在庫不足のため")));

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/requests/1/reject")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("rejectNote", "事由未選択"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_reject_confirm"))
                .andExpect(model().attributeExists("requestDto", "rejectReasons"))
                .andExpect(model().attributeHasFieldErrors("rejectForm", "rejectReasonId"));

        verify(requestService, never()).rejectRequest(anyLong(), any(), any());
    }

    @Test
    void 履歴照会画面でhistoryPageがRequestViewDtoとして表示されること() throws Exception {
        // Arrange（準備）
        Employee employee = createTestEmployee();
        LocalDateTime now = LocalDateTime.of(2026, 11, 27, 10, 0);
        Request borrowRequest = createBorrowRequest(1L, employee, now);
        Page<Request> page = new PageImpl<>(List.of(borrowRequest), PageRequest.of(0, 15), 1);

        when(requestService.getAllHistory(any(Pageable.class))).thenReturn(page);

        // Act（実行）
        MvcResult result = mockMvc.perform(get("/admin/history")
                .with(user("99").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_history"))
                .andExpect(model().attributeExists("historyPage"))
                .andReturn();

        // Assert（検証）
        Page<?> historyPage = (Page<?>) result.getModelAndView().getModel().get("historyPage");
        assertEquals(1, historyPage.getContent().size());
        RequestViewDto dto = assertInstanceOf(RequestViewDto.class, historyPage.getContent().get(0));
        assertEquals("MacBook Pro 14", dto.itemName());
        assertEquals("MBP-2026-001", dto.managementCode());
        assertEquals("一般 太郎（00000002）: 総務部", dto.employeeDisplayName());
    }

    @Test
    void 一般社員がワークフロー画面へアクセスすると403になること() throws Exception {
        // Arrange（準備）: ROLE_USER 権限でのアクセス

        // Act & Assert（実行・検証）
        mockMvc.perform(get("/admin")
                .with(user("1").roles("USER")))
                .andExpect(status().isForbidden());
    }

    private Employee createTestEmployee() {
        Department dept = new Department();
        dept.setId(1L);
        dept.setName("総務部");

        Employee employee = new Employee();
        employee.setId(2L);
        employee.setName("一般 太郎");
        employee.setDepartment(dept);
        return employee;
    }

    private Request createBorrowRequest(Long id, Employee employee, LocalDateTime now) {
        Item item = new Item();
        item.setId(10L);
        item.setName("MacBook Pro 14");
        item.setItemType(ItemType.EQUIPMENT);

        EquipmentUnit unit = new EquipmentUnit();
        unit.setId(100L);
        unit.setManagementCode("MBP-2026-001");
        unit.setStatus(EquipmentStatus.RESERVED);
        unit.setItem(item);

        Request request = new Request();
        request.setId(id);
        request.setRequestType(RequestType.BORROW);
        request.setStatus(RequestStatus.PENDING);
        request.setEmployee(employee);
        request.setEquipmentUnit(unit);
        request.setRequestedAt(now);
        request.setDueDate(now.plusWeeks(1));
        return request;
    }

    private Request createConsumeRequest(Long id, Employee employee, LocalDateTime now) {
        Item item = new Item();
        item.setId(20L);
        item.setName("コピー用紙 A4");
        item.setItemType(ItemType.CONSUMABLE);

        Request request = new Request();
        request.setId(id);
        request.setRequestType(RequestType.CONSUME);
        request.setStatus(RequestStatus.PENDING);
        request.setEmployee(employee);
        request.setItem(item);
        request.setQuantity(3);
        request.setRequestedAt(now);
        return request;
    }
}