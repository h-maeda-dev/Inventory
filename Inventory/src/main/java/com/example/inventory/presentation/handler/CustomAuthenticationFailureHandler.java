// src/main/java/com/example/inventory/presentation/handler/CustomAuthenticationFailureHandler.java
package com.example.inventory.presentation.handler;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

/**
 * パスワード間違いやアカウントロックでログインに失敗した際に呼び出されるカスタムハンドラー。
 * エラー種類に応じたリダイレクトのみを行います。
 * （ログイン失敗回数のカウントアップは AuthenticationEventListener で一元管理します）
 */
@Component
public class CustomAuthenticationFailureHandler implements AuthenticationFailureHandler {

    /**
     * 認証失敗時の処理。例外の種類に応じたクエリパラメータを付与してログイン画面へリダイレクトします。
     *
     * @param request HTTPリクエスト
     * @param response HTTPレスポンス
     * @param exception 発生した認証例外
     * @throws IOException 入出力例外
     * @throws ServletException サーブレットの例外
     */
    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception) throws IOException, ServletException {

        // 失敗の種類に応じたリダイレクト先URLのパラメータを確定
        String redirectUrl = "/login?error=true";
        if (exception instanceof LockedException) {
            redirectUrl = "/login?error=locked";
        }

        // HttpServletResponseを使ってリダイレクトを実行
        response.sendRedirect(request.getContextPath() + redirectUrl);
    }
}