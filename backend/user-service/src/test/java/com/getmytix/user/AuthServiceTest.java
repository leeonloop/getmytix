package com.getmytix.user;

import com.getmytix.common.BusinessException;
import com.getmytix.common.Role;
import com.getmytix.user.dto.AuthDtos.*;
import com.getmytix.user.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.*;

/** Auth rules against a real (H2) database - no mocks for our own persistence. */
@SpringBootTest
class AuthServiceTest {

    @Autowired AuthService auth;

    @Test
    void registerReturnsTokenAndUserRole() {
        var res = auth.register(new RegisterRequest("new1@test.in", "Password@1", "New One"));
        assertThat(res.token()).isNotBlank();
        assertThat(res.user().role()).isEqualTo(Role.USER);
        assertThat(res.user().email()).isEqualTo("new1@test.in");
    }

    @Test
    void duplicateEmailIsConflict() {
        auth.register(new RegisterRequest("dup@test.in", "Password@1", "Dup"));
        assertThatThrownBy(() -> auth.register(new RegisterRequest("DUP@test.in", "Password@1", "Dup2")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void loginWithCorrectPasswordWorks() {
        auth.register(new RegisterRequest("login@test.in", "Password@1", "Login"));
        var res = auth.login(new LoginRequest("login@test.in", "Password@1"));
        assertThat(res.token()).isNotBlank();
    }

    @Test
    void loginWithWrongPasswordFails() {
        auth.register(new RegisterRequest("wrong@test.in", "Password@1", "Wrong"));
        assertThatThrownBy(() -> auth.login(new LoginRequest("wrong@test.in", "Nope@1234")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Invalid email or password");
    }

    @Test
    void seededDemoAccountsCanLogin() {
        var admin = auth.login(new LoginRequest("admin@getmytix.in", "Admin@123"));
        assertThat(admin.user().role()).isEqualTo(Role.ADMIN);
        var organizer = auth.login(new LoginRequest("organizer@getmytix.in", "Organizer@123"));
        assertThat(organizer.user().role()).isEqualTo(Role.ORGANIZER);
    }
}
