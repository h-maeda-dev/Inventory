// src/test/java/com/example/inventory/presentation/controller/AdminEquipmentUnitControllerTest.java
package com.example.inventory.presentation.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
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

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.example.inventory.SecurityConfig;
import com.example.inventory.application.dto.AdminItemUnitsDto;
import com.example.inventory.application.dto.AdminUnitDto;
import com.example.inventory.application.service.CustomUserDetailsService;
import com.example.inventory.application.service.ItemService;
import com.example.inventory.domain.model.EquipmentStatus;
import com.example.inventory.domain.model.EquipmentUnit;
import com.example.inventory.domain.model.Item;
import com.example.inventory.domain.repository.EmployeeRepository;
import com.example.inventory.presentation.handler.CustomAuthenticationFailureHandler;
import com.example.inventory.presentation.handler.CustomAuthenticationSuccessHandler;

@WebMvcTest(AdminEquipmentUnitController.class)
@Import({SecurityConfig.class, CustomAuthenticationSuccessHandler.class, CustomAuthenticationFailureHandler.class})
public class AdminEquipmentUnitControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ItemService itemService;
    @MockitoBean
    private EmployeeRepository employeeRepository;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void 個体管理画面でAdminItemUnitsDtoが表示されること() throws Exception {
        // Arrange（準備）
        Item item = new Item();
        item.setId(10L);
        item.setName("MacBook Pro 14");
        item.setCategory("PC機器");

        EquipmentUnit unit = new EquipmentUnit();
        unit.setId(100L);
        unit.setManagementCode("MBP-2026-001");
        unit.setStatus(EquipmentStatus.AVAILABLE);
        item.setEquipmentUnits(List.of(unit));

        when(itemService.getItem(10L)).thenReturn(item);

        // Act（実行）
        MvcResult result = mockMvc.perform(get("/admin/items/10/units")
                .with(user("99").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_item_units"))
                .andExpect(model().attributeExists("item", "unitForm"))
                .andReturn();

        // Assert（検証）
        AdminItemUnitsDto dto = assertInstanceOf(AdminItemUnitsDto.class, result.getModelAndView().getModel().get("item"));
        assertEquals(10L, dto.id());
        assertEquals("MacBook Pro 14", dto.name());
        assertEquals(1, dto.equipmentUnits().size());
        assertEquals(new AdminUnitDto(100L, "MBP-2026-001", "AVAILABLE"), dto.equipmentUnits().get(0));
    }

    @Test
    void 個体追加が成功すると個体管理画面へリダイレクトすること() throws Exception {
        // Arrange（準備）: 正常な管理番号

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/items/10/units")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("managementCode", "MBP-2026-003"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/items/10/units"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(itemService, times(1)).addEquipmentUnit(10L, "MBP-2026-003");
    }

    @Test
    void 管理番号が空文字の場合はバリデーションエラーとなり再表示されること() throws Exception {
        // Arrange（準備）
        Item item = new Item();
        item.setId(10L);
        item.setName("MacBook Pro 14");
        item.setCategory("PC機器");
        item.setEquipmentUnits(List.of());
        when(itemService.getItem(10L)).thenReturn(item);

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/items/10/units")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("managementCode", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_item_units"))
                .andExpect(model().attributeExists("item"))
                .andExpect(model().attributeHasFieldErrors("unitForm", "managementCode"));

        verify(itemService, never()).addEquipmentUnit(anyLong(), anyString());
    }

    @Test
    void 一般社員が個体管理画面へアクセスすると403になること() throws Exception {
        // Arrange（準備）: ROLE_USER 権限でのアクセス

        // Act & Assert（実行・検証）
        mockMvc.perform(get("/admin/items/10/units")
                .with(user("1").roles("USER")))
                .andExpect(status().isForbidden());
    }
}