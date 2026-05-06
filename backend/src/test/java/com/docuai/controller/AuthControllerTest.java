package com.docuai.controller;

import com.docuai.config.TestSecurityConfig;
import com.docuai.dto.AuthDto.LoginRequest;
import com.docuai.dto.AuthDto.RegisterRequest;
import com.docuai.security.JwtAuthenticationFilter;
import com.docuai.security.JwtTokenProvider;
import com.docuai.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(TestSecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void register_WithValidData_Returns201() throws Exception {
        RegisterRequest request = new RegisterRequest("testuser", "test@email.com", "password");

        when(authService.register(any())).thenReturn(null);

        mockMvc.perform(post("/auth/register")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    void login_WithValidCredentials_Returns200() throws Exception {
        LoginRequest request = new LoginRequest("testuser", "password");

        when(authService.login(any())).thenReturn(null);

        mockMvc.perform(post("/auth/login")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void logout_Returns200() throws Exception {
        mockMvc.perform(post("/auth/logout")
                        .principal(new UsernamePasswordAuthenticationToken("testuser", "password")))
                .andExpect(status().isOk());
    }
}