// src/test/java/com/example/inventory/presentation/handler/AuthenticationEventListenerTest.java
package com.example.inventory.presentation.handler;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;

import com.example.inventory.application.service.LoginAttemptService;

@ExtendWith(MockitoExtension.class)
public class AuthenticationEventListenerTest {

    @Mock
    private LoginAttemptService loginAttemptService;

    @InjectMocks
    private AuthenticationEventListener authenticationEventListener;

    @Test
    void 認証成功イベント受信時にloginSucceededが1回呼ばれること() {
        // Arrange（準備）
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken("1", "Password123");
        AuthenticationSuccessEvent event = new AuthenticationSuccessEvent(auth);

        // Act（実行）
        authenticationEventListener.authenticationSuccess(event);

        // Assert（検証）
        verify(loginAttemptService, times(1)).loginSucceeded("1");
    }

    @Test
    void 認証失敗イベント受信時にloginFailedが1回呼ばれること() {
        // Arrange（準備）
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken("2", "wrongPass");
        AuthenticationFailureBadCredentialsEvent event =
                new AuthenticationFailureBadCredentialsEvent(auth, new BadCredentialsException("認証失敗"));

        // Act（実行）
        authenticationEventListener.authenticationFailed(event);

        // Assert（検証）
        verify(loginAttemptService, times(1)).loginFailed("2");
    }
}