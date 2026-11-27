// src/test/java/com/example/inventory/presentation/controller/ItemControllerTest.java
package com.example.inventory.presentation.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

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
import com.example.inventory.application.dto.ItemDetailDto;
import com.example.inventory.application.dto.ItemSummaryDto;
import com.example.inventory.application.dto.ReasonDto;
import com.example.inventory.application.dto.UnitDto;
import com.example.inventory.application.service.CustomUserDetailsService;
import com.example.inventory.application.service.ItemService;
import com.example.inventory.application.service.ReasonService;
import com.example.inventory.domain.model.EquipmentStatus;
import com.example.inventory.domain.model.EquipmentUnit;
import com.example.inventory.domain.model.Item;
import com.example.inventory.domain.model.ItemType;
import com.example.inventory.domain.repository.EmployeeRepository;
import com.example.inventory.presentation.form.RequestForm;
import com.example.inventory.presentation.handler.CustomAuthenticationFailureHandler;
import com.example.inventory.presentation.handler.CustomAuthenticationSuccessHandler;

@WebMvcTest(ItemController.class)
@Import({SecurityConfig.class, CustomAuthenticationSuccessHandler.class, CustomAuthenticationFailureHandler.class})
public class ItemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ItemService itemService;
    @MockitoBean
    private ReasonService reasonService;
    @MockitoBean
    private EmployeeRepository employeeRepository;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void 物品検索画面でキーワードとItemSummaryDtoのページ結果が設定されること() throws Exception {
        // Arrange（準備）
        Item item = new Item();
        item.setId(1L);
        item.setName("ノートPC");
        item.setCategory("PC機器");
        item.setItemType(ItemType.EQUIPMENT);

        Page<Item> page = new PageImpl<>(List.of(item), PageRequest.of(0, 10), 1);
        when(itemService.searchItems(eq("PC"), any(Pageable.class))).thenReturn(page);

        // Act（実行）
        MvcResult result = mockMvc.perform(get("/items")
                .param("keyword", "PC")
                .with(user("1").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("items"))
                .andExpect(model().attribute("keyword", "PC"))
                .andExpect(model().attributeExists("itemPage"))
                .andReturn();

        // Assert（検証）
        Page<?> itemPage = (Page<?>) result.getModelAndView().getModel().get("itemPage");
        assertEquals(1, itemPage.getContent().size());
        ItemSummaryDto summaryDto = assertInstanceOf(ItemSummaryDto.class, itemPage.getContent().get(0));
        assertEquals(new ItemSummaryDto(1L, "ノートPC", "PC機器", "EQUIPMENT"), summaryDto);
    }

    @Test
    void 消耗品の詳細画面でrequestFormのversionとItemDetailDtoおよび申請事由が設定されること() throws Exception {
        // Arrange（準備）
        Item consumable = new Item();
        consumable.setId(10L);
        consumable.setName("コピー用紙 A4");
        consumable.setCategory("事務用品");
        consumable.setItemType(ItemType.CONSUMABLE);
        consumable.setStockQuantity(20);
        consumable.setVersion(2L);

        when(itemService.getItem(10L)).thenReturn(consumable);
        when(itemService.getAvailableUnits(10L)).thenReturn(List.of());
        when(reasonService.getAllRequestReasons()).thenReturn(List.of(new ReasonDto(1L, "通常業務での使用")));

        // Act（実行）
        MvcResult result = mockMvc.perform(get("/items/10")
                .with(user("1").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("item_detail"))
                .andExpect(model().attributeExists("itemDto", "requestReasons", "requestForm"))
                .andReturn();

        // Assert（検証）
        RequestForm requestForm = (RequestForm) result.getModelAndView().getModel().get("requestForm");
        assertEquals(10L, requestForm.getItemId());
        assertEquals(2L, requestForm.getVersion());

        ItemDetailDto itemDto = assertInstanceOf(ItemDetailDto.class, result.getModelAndView().getModel().get("itemDto"));
        assertEquals("コピー用紙 A4", itemDto.name());
        assertEquals(20, itemDto.stockQuantity());
    }

    @Test
    void 備品の詳細画面で利用可能個体1件がUnitDtoとしてItemDetailDtoに設定されること() throws Exception {
        // Arrange（準備）
        Item equipment = new Item();
        equipment.setId(20L);
        equipment.setName("MacBook Pro 14");
        equipment.setCategory("PC機器");
        equipment.setItemType(ItemType.EQUIPMENT);
        equipment.setStockQuantity(0);

        EquipmentUnit unit = new EquipmentUnit();
        unit.setId(200L);
        unit.setManagementCode("MBP-2026-001");
        unit.setStatus(EquipmentStatus.AVAILABLE);
        unit.setItem(equipment);

        when(itemService.getItem(20L)).thenReturn(equipment);
        when(itemService.getAvailableUnits(20L)).thenReturn(List.of(unit));
        when(reasonService.getAllRequestReasons()).thenReturn(List.of(new ReasonDto(1L, "通常業務での使用")));

        // Act（実行）
        MvcResult result = mockMvc.perform(get("/items/20")
                .with(user("1").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("item_detail"))
                .andExpect(model().attributeExists("itemDto", "requestReasons", "requestForm"))
                .andReturn();

        // Assert（検証）
        ItemDetailDto itemDto = assertInstanceOf(ItemDetailDto.class, result.getModelAndView().getModel().get("itemDto"));
        assertEquals(1, itemDto.availableUnits().size());
        assertEquals(new UnitDto(200L, "MBP-2026-001"), itemDto.availableUnits().get(0));

        RequestForm requestForm = (RequestForm) result.getModelAndView().getModel().get("requestForm");
        assertNull(requestForm.getVersion());
    }
}