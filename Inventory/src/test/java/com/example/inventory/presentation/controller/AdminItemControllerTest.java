// src/test/java/com/example/inventory/presentation/controller/AdminItemControllerTest.java
package com.example.inventory.presentation.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.example.inventory.SecurityConfig;
import com.example.inventory.application.dto.AdminItemListDto;
import com.example.inventory.application.dto.ItemAdjustViewDto;
import com.example.inventory.application.dto.ItemSaveDto;
import com.example.inventory.application.service.CustomUserDetailsService;
import com.example.inventory.application.service.ItemService;
import com.example.inventory.domain.model.EquipmentStatus;
import com.example.inventory.domain.model.EquipmentUnit;
import com.example.inventory.domain.model.Item;
import com.example.inventory.domain.model.ItemType;
import com.example.inventory.domain.repository.EmployeeRepository;
import com.example.inventory.presentation.form.ItemAdjustForm;
import com.example.inventory.presentation.handler.CustomAuthenticationFailureHandler;
import com.example.inventory.presentation.handler.CustomAuthenticationSuccessHandler;

@WebMvcTest(AdminItemController.class)
@Import({SecurityConfig.class, CustomAuthenticationSuccessHandler.class, CustomAuthenticationFailureHandler.class})
public class AdminItemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ItemService itemService;
    @MockitoBean
    private EmployeeRepository employeeRepository;
    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void 品目マスタ一覧画面でAdminItemListDtoのページ結果が表示されること() throws Exception {
        // Arrange（準備）
        Item item = new Item();
        item.setId(1L);
        item.setName("MacBook Pro 14");
        item.setCategory("PC機器");
        item.setItemType(ItemType.EQUIPMENT);
        item.setStockQuantity(0);
        item.setSafeStockCount(1);

        EquipmentUnit availableUnit = new EquipmentUnit();
        availableUnit.setStatus(EquipmentStatus.AVAILABLE);
        EquipmentUnit inUseUnit = new EquipmentUnit();
        inUseUnit.setStatus(EquipmentStatus.IN_USE);
        item.setEquipmentUnits(List.of(availableUnit, inUseUnit));

        Page<Item> page = new PageImpl<>(List.of(item), PageRequest.of(0, 15), 1);
        when(itemService.searchItems(isNull(), any(Pageable.class))).thenReturn(page);

        // Act（実行）
        MvcResult result = mockMvc.perform(get("/admin/items")
                .with(user("99").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_items"))
                .andExpect(model().attributeExists("itemPage"))
                .andReturn();

        // Assert（検証）
        Page<?> itemPage = (Page<?>) result.getModelAndView().getModel().get("itemPage");
        assertEquals(1, itemPage.getContent().size());
        AdminItemListDto dto = assertInstanceOf(AdminItemListDto.class, itemPage.getContent().get(0));
        assertEquals(new AdminItemListDto(1L, "MacBook Pro 14", "PC機器", "EQUIPMENT", 0, 1, 1L), dto);
    }

    @Test
    void 新規品目登録画面が正常に表示されること() throws Exception {
        // Arrange（準備）: 管理者権限でのアクセス

        // Act & Assert（実行・検証）
        mockMvc.perform(get("/admin/items/new")
                .with(user("99").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_item_form"))
                .andExpect(model().attributeExists("itemForm"));
    }

    @Test
    void 新規品目の登録が成功すると一覧画面へリダイレクトすること() throws Exception {
        // Arrange（準備）: 正常な品目登録パラメータ

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/items/new")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("name", "コピー用紙 A4")
                .param("category", "事務用品")
                .param("itemType", "CONSUMABLE")
                .param("safeStockCount", "5")
                .param("stockQuantity", "20"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/items"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(itemService, times(1)).saveItem(any(ItemSaveDto.class));
    }

    @Test
    void 新規品目登録でバリデーションエラーの場合は登録画面へ戻ること() throws Exception {
        // Arrange（準備）: 必須項目の品名が空

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/items/new")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("name", "")
                .param("category", "事務用品")
                .param("itemType", "CONSUMABLE")
                .param("safeStockCount", "5"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_item_form"))
                .andExpect(model().attributeHasFieldErrors("itemForm", "name"));

        verify(itemService, never()).saveItem(any(ItemSaveDto.class));
    }

    @Test
    void 新規品目登録で品名重複エラーの場合はエラーメッセージ付きで登録画面へ戻ること() throws Exception {
        // Arrange（準備）
        doThrow(new DataIntegrityViolationException(
                "duplicate",
                new RuntimeException("ERROR: duplicate key value violates unique constraint \"items_name_key\"")))
                .when(itemService).saveItem(any(ItemSaveDto.class));

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/items/new")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("name", "既存品目")
                .param("category", "事務用品")
                .param("itemType", "CONSUMABLE")
                .param("safeStockCount", "5")
                .param("stockQuantity", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_item_form"))
                .andExpect(model().attributeExists("errorMessage"));
    }

    @Test
    void 品目削除が実行され一覧画面へリダイレクトすること() throws Exception {
        // Arrange（準備）
        Item item = new Item();
        item.setId(1L);
        item.setName("削除対象品目");
        when(itemService.getItem(1L)).thenReturn(item);

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/items/1/delete")
                .with(user("99").roles("ADMIN"))
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/items"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(itemService, times(1)).deleteItem(1L);
    }

    @Test
    void 在庫調整画面でItemAdjustViewDtoと現在値が設定されること() throws Exception {
        // Arrange（準備）
        Item item = new Item();
        item.setId(10L);
        item.setName("コピー用紙 A4");
        item.setStockQuantity(20);
        item.setSafeStockCount(5);
        item.setVersion(3L);
        when(itemService.getItem(10L)).thenReturn(item);

        // Act（実行）
        MvcResult result = mockMvc.perform(get("/admin/items/10/adjust")
                .with(user("99").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_item_adjust"))
                .andExpect(model().attributeExists("item", "adjustForm"))
                .andReturn();

        // Assert（検証）
        ItemAdjustViewDto itemDto = assertInstanceOf(ItemAdjustViewDto.class, result.getModelAndView().getModel().get("item"));
        assertEquals(new ItemAdjustViewDto(10L, "コピー用紙 A4", 5), itemDto);

        ItemAdjustForm form = (ItemAdjustForm) result.getModelAndView().getModel().get("adjustForm");
        assertEquals(20, form.getStockQuantity());
        assertEquals(3L, form.getVersion());
    }

    @Test
    void 在庫調整が成功すると一覧画面へリダイレクトすること() throws Exception {
        // Arrange（準備）
        Item item = new Item();
        item.setId(10L);
        item.setName("コピー用紙 A4");
        when(itemService.getItem(10L)).thenReturn(item);

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/items/10/adjust")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("stockQuantity", "30")
                .param("version", "3"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/items"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(itemService, times(1)).adjustStock(10L, 30, 3L);
    }

    @Test
    void 在庫調整でバリデーションエラーの場合はadjustFormのエラーを保持して再表示すること() throws Exception {
        // Arrange（準備）
        Item item = new Item();
        item.setId(10L);
        item.setName("コピー用紙 A4");
        item.setSafeStockCount(5);
        when(itemService.getItem(10L)).thenReturn(item);

        // Act & Assert（実行・検証）
        mockMvc.perform(post("/admin/items/10/adjust")
                .with(user("99").roles("ADMIN"))
                .with(csrf())
                .param("stockQuantity", "-1")
                .param("version", "3"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin_item_adjust"))
                .andExpect(model().attributeExists("item"))
                .andExpect(model().attributeHasFieldErrors("adjustForm", "stockQuantity"));

        verify(itemService, never()).adjustStock(anyLong(), anyInt(), anyLong());
    }

    @Test
    void 一般社員が品目管理画面へアクセスすると403になること() throws Exception {
        // Arrange（準備）: ROLE_USER 権限でのアクセス

        // Act & Assert（実行・検証）
        mockMvc.perform(get("/admin/items")
                .with(user("1").roles("USER")))
                .andExpect(status().isForbidden());
    }
}