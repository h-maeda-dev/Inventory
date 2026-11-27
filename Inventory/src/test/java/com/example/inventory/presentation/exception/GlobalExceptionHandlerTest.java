// src/test/java/com/example/inventory/presentation/exception/GlobalExceptionHandlerTest.java
package com.example.inventory.presentation.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import com.example.inventory.domain.model.Item;

public class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void 排他制御エラー時にRefererが存在する場合は元のURLへリダイレクトされること() {
        // Arrange（準備）
        ObjectOptimisticLockingFailureException ex = new ObjectOptimisticLockingFailureException(Item.class, 1L);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Referer", "/items/1");
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        // Act（実行）
        String viewName = handler.handleOptimisticLockingFailure(ex, request, redirectAttributes);

        // Assert（検証）
        assertEquals("redirect:/items/1", viewName);
        assertEquals(
                "他のユーザーによってデータが更新されました。もう一度やり直してください。",
                redirectAttributes.getFlashAttributes().get("errorMessage"));
    }

    @Test
    void 排他制御エラー時にRefererがnullの場合はダッシュボードへリダイレクトされること() {
        // Arrange（準備）
        ObjectOptimisticLockingFailureException ex = new ObjectOptimisticLockingFailureException(Item.class, 1L);
        MockHttpServletRequest request = new MockHttpServletRequest();
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        // Act（実行）
        String viewName = handler.handleOptimisticLockingFailure(ex, request, redirectAttributes);

        // Assert（検証）
        assertEquals("redirect:/dashboard", viewName);
        assertEquals(
                "他のユーザーによってデータが更新されました。もう一度やり直してください。",
                redirectAttributes.getFlashAttributes().get("errorMessage"));
    }

    @Test
    void IllegalArgumentException発生時に例外メッセージとRefererが反映されること() {
        // Arrange（準備）
        IllegalArgumentException ex = new IllegalArgumentException("在庫が不足しています");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Referer", "/items/2");
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        // Act（実行）
        String viewName = handler.handleIllegalArgumentException(ex, request, redirectAttributes);

        // Assert（検証）
        assertEquals("redirect:/items/2", viewName);
        assertEquals("在庫が不足しています", redirectAttributes.getFlashAttributes().get("errorMessage"));
    }

    @Test
    void IllegalArgumentException発生時にRefererがnullならダッシュボードへリダイレクトされること() {
        // Arrange（準備）
        IllegalArgumentException ex = new IllegalArgumentException("在庫が不足しています");
        MockHttpServletRequest request = new MockHttpServletRequest();
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        // Act（実行）
        String viewName = handler.handleIllegalArgumentException(ex, request, redirectAttributes);

        // Assert（検証）
        assertEquals("redirect:/dashboard", viewName);
        assertEquals("在庫が不足しています", redirectAttributes.getFlashAttributes().get("errorMessage"));
    }

    @Test
    void 管理番号重複の制約違反で対応メッセージが設定されること() {
        // Arrange（準備）
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "duplicate",
                new RuntimeException("ERROR: duplicate key value violates unique constraint \"equipment_units_management_code_key\""));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Referer", "/admin/items/1/units");
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        // Act（実行）
        String viewName = handler.handleDataIntegrityViolation(ex, request, redirectAttributes);

        // Assert（検証）
        assertEquals("redirect:/admin/items/1/units", viewName);
        assertEquals(
                "入力された管理番号は既に登録されています。別の番号を指定してください。",
                redirectAttributes.getFlashAttributes().get("errorMessage"));
    }

    @Test
    void メールアドレス重複の制約違反で対応メッセージが設定されること() {
        // Arrange（準備）
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "duplicate",
                new RuntimeException("ERROR: duplicate key value violates unique constraint \"employees_email_key\""));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Referer", "/admin/users");
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        // Act（実行）
        String viewName = handler.handleDataIntegrityViolation(ex, request, redirectAttributes);

        // Assert（検証）
        assertEquals("redirect:/admin/users", viewName);
        assertEquals(
                "入力されたメールアドレスは既に他の社員に登録されています。",
                redirectAttributes.getFlashAttributes().get("errorMessage"));
    }

    @Test
    void 部署名重複の制約違反で対応メッセージが設定されること() {
        // Arrange（準備）
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "duplicate",
                new RuntimeException("ERROR: duplicate key value violates unique constraint \"departments_name_key\""));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Referer", "/admin/departments");
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        // Act（実行）
        String viewName = handler.handleDataIntegrityViolation(ex, request, redirectAttributes);

        // Assert（検証）
        assertEquals("redirect:/admin/departments", viewName);
        assertEquals(
                "入力された部署名は既に登録されています。",
                redirectAttributes.getFlashAttributes().get("errorMessage"));
    }

    @Test
    void 品名重複の制約違反で対応メッセージが設定されること() {
        // Arrange（準備）
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "duplicate",
                new RuntimeException("ERROR: duplicate key value violates unique constraint \"items_name_key\""));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Referer", "/admin/items/new");
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        // Act（実行）
        String viewName = handler.handleDataIntegrityViolation(ex, request, redirectAttributes);

        // Assert（検証）
        assertEquals("redirect:/admin/items/new", viewName);
        assertEquals(
                "入力された品名は既に登録されています。",
                redirectAttributes.getFlashAttributes().get("errorMessage"));
    }

    @Test
    void 外部キー制約違反で削除不可メッセージが設定されること() {
        // Arrange（準備）
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "fk",
                new RuntimeException("ERROR: update or delete violates foreign key constraint"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Referer", "/admin/departments");
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        // Act（実行）
        String viewName = handler.handleDataIntegrityViolation(ex, request, redirectAttributes);

        // Assert（検証）
        assertEquals("redirect:/admin/departments", viewName);
        assertEquals(
                "このデータは他のシステム情報（申請履歴や所属社員など）で使用されているため、削除できません。",
                redirectAttributes.getFlashAttributes().get("errorMessage"));
    }

    @Test
    void 該当パターン外の制約違反で汎用エラーメッセージが設定されReferer未設定時はダッシュボードへ戻ること() {
        // Arrange（準備）
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "other",
                new RuntimeException("other database constraint error"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        // Act（実行）
        String viewName = handler.handleDataIntegrityViolation(ex, request, redirectAttributes);

        // Assert（検証）
        assertEquals("redirect:/dashboard", viewName);
        assertEquals(
                "データの重複、または保存・削除できない内容が含まれています。",
                redirectAttributes.getFlashAttributes().get("errorMessage"));
    }
}