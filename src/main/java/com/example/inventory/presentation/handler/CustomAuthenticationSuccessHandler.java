// src/main/java/com/example/inventory/presentation/handler/CustomAuthenticationSuccessHandler.java
package com.example.inventory.presentation.handler;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

/**
 * ログイン認証が成功した直後に呼び出されるカスタムハンドラー。
 * ログイン後の遷移先をダッシュボードへ固定します。
 * （ログイン失敗回数のリセットは AuthenticationEventListener で一元管理します）
 */
@Component
public class CustomAuthenticationSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    public CustomAuthenticationSuccessHandler() {
        // ログイン成功時のデフォルト遷移先をダッシュボードに設定
        setDefaultTargetUrl("/dashboard");
        // 直前のURLを無視し、必ずダッシュボードへ遷移させる
        setAlwaysUseDefaultTargetUrl(true);
    }

    /**
     * 認証成功時の処理。親クラスの遷移処理を呼び出します。
     *
     * @param request HTTPリクエスト
     * @param response HTTPレスポンス
     * @param authentication 認証されたユーザー情報
     * @throws ServletException サーブレットの例外
     * @throws IOException 入出力例外
     */
    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws ServletException, IOException {
        super.onAuthenticationSuccess(request, response, authentication);
    }
}