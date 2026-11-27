// src/test/java/com/example/inventory/presentation/controller/DashboardControllerTest.java
package com.example.inventory.presentation.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.example.inventory.SecurityConfig;
import com.example.inventory.application.dto.RequestViewDto;
import com.example.inventory.application.service.CustomUserDetailsService;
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

@WebMvcTest(DashboardController.class)
@Import({SecurityConfig.class, CustomAuthenticationSuccessHandler.class, CustomAuthenticationFailureHandler.class})
public class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RequestService requestService;
    @MockitoBean
    private EmployeeRepository employeeRepository;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void ルートURLへのアクセスがダッシュボードへリダイレクトされること() throws Exception {
        // Arrange（準備）: 認証済み一般社員でのアクセス

        // Act & Assert（実行・検証）
        mockMvc.perform(get("/")
                .with(user("1").roles("USER")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    void ダッシュボード画面に貸出中備品と申請履歴がRequestViewDtoとして設定されること() throws Exception {
        // Arrange（準備）
        Department department = new Department();
        department.setId(1L);
        department.setName("総務部");

        Employee employee = new Employee();
        employee.setId(1L);
        employee.setName("一般 太郎");
        employee.setDepartment(department);

        Item equipmentItem = new Item();
        equipmentItem.setId(10L);
        equipmentItem.setName("MacBook Pro 14");
        equipmentItem.setItemType(ItemType.EQUIPMENT);

        EquipmentUnit unit = new EquipmentUnit();
        unit.setId(100L);
        unit.setManagementCode("MBP-2026-001");
        unit.setStatus(EquipmentStatus.IN_USE);
        unit.setItem(equipmentItem);

        LocalDateTime now = LocalDateTime.of(2026, 11, 27, 10, 0);

        Request borrowRequest = new Request();
        borrowRequest.setId(1L);
        borrowRequest.setRequestType(RequestType.BORROW);
        borrowRequest.setStatus(RequestStatus.APPROVED);
        borrowRequest.setEmployee(employee);
        borrowRequest.setEquipmentUnit(unit);
        borrowRequest.setRequestedAt(now);
        borrowRequest.setDueDate(now.plusWeeks(1));

        Item consumableItem = new Item();
        consumableItem.setId(20L);
        consumableItem.setName("コピー用紙 A4");
        consumableItem.setItemType(ItemType.CONSUMABLE);

        Request consumeRequest = new Request();
        consumeRequest.setId(2L);
        consumeRequest.setRequestType(RequestType.CONSUME);
        consumeRequest.setStatus(RequestStatus.PENDING);
        consumeRequest.setEmployee(employee);
        consumeRequest.setItem(consumableItem);
        consumeRequest.setQuantity(3);
        consumeRequest.setRequestedAt(now);

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(requestService.getMyBorrowingRequests(employee)).thenReturn(List.of(borrowRequest));
        when(requestService.getMyRequests(employee)).thenReturn(List.of(borrowRequest, consumeRequest));

        // Act（実行）
        MvcResult result = mockMvc.perform(get("/dashboard")
                .with(user("1").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("dashboard"))
                .andExpect(model().attributeExists("borrowingRequests", "myRequests"))
                .andReturn();

        // Assert（検証）
        List<?> borrowingList = (List<?>) result.getModelAndView().getModel().get("borrowingRequests");
        List<?> myRequestList = (List<?>) result.getModelAndView().getModel().get("myRequests");

        assertEquals(1, borrowingList.size());
        RequestViewDto borrowingDto = assertInstanceOf(RequestViewDto.class, borrowingList.get(0));
        assertEquals("MacBook Pro 14", borrowingDto.itemName());
        assertEquals("MBP-2026-001", borrowingDto.managementCode());
        assertEquals("一般 太郎（00000001）: 総務部", borrowingDto.employeeDisplayName());

        assertEquals(2, myRequestList.size());
        RequestViewDto consumeDto = assertInstanceOf(RequestViewDto.class, myRequestList.get(1));
        assertEquals("コピー用紙 A4", consumeDto.itemName());
        assertNull(consumeDto.managementCode());
        assertEquals(3, consumeDto.quantity());
    }
}