package com.queenbee.api.auth;

import com.queenbee.api.auth.dto.AuthDtos.DeviceResponse;
import com.queenbee.api.auth.dto.AuthDtos.UserProfileResponse;
import com.queenbee.api.common.GlobalExceptionHandler;
import com.queenbee.api.common.Role;
import com.queenbee.api.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import com.queenbee.api.auth.controller.MoiController;
import com.queenbee.api.auth.entity.Plateforme;
import com.queenbee.api.auth.service.ActivityService;
import com.queenbee.api.auth.service.AuthService;

@ExtendWith(MockitoExtension.class)
class MoiControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private ActivityService activityService;

    private AuthenticatedUser currentUser;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        currentUser = new AuthenticatedUser(UUID.randomUUID(), Role.APICULTEUR, "api@queenbee.org");
        MoiController controller = new MoiController(authService, activityService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new HandlerMethodArgumentResolver() {
                    @Override
                    public boolean supportsParameter(MethodParameter parameter) {
                        return parameter.hasParameterAnnotation(AuthenticationPrincipal.class)
                                && parameter.getParameterType().equals(AuthenticatedUser.class);
                    }

                    @Override
                    public Object resolveArgument(
                            MethodParameter parameter,
                            ModelAndViewContainer mavContainer,
                            NativeWebRequest webRequest,
                            WebDataBinderFactory binderFactory
                    ) {
                        return currentUser;
                    }
                })
                .build();
    }

    @Test
    void getProfile_returnsCurrentUserProfile() throws Exception {
        UserProfileResponse profile = new UserProfileResponse(
                currentUser.id(), currentUser.email(), "+33612345678",
                "Bee", "Keeper", "fr", Role.APICULTEUR, false, Instant.now(), Set.of(UUID.randomUUID()));
        when(authService.getProfile(currentUser.id())).thenReturn(profile);

        mockMvc.perform(get("/api/v1/moi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("api@queenbee.org"))
                .andExpect(jsonPath("$.role").value("APICULTEUR"));
    }

    @Test
    void updateProfile_updatesAndReturnsProfile() throws Exception {
        UserProfileResponse updated = new UserProfileResponse(
                currentUser.id(), currentUser.email(), "+33699999999",
                "Nouveau", "Nom", "en", Role.APICULTEUR, false, Instant.now(), Set.of());
        when(authService.updateProfile(eq(currentUser.id()), any())).thenReturn(updated);

        mockMvc.perform(put("/api/v1/moi")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":"Nouveau","prenom":"Nom","telephone":"+33699999999","langue":"en"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Nouveau"))
                .andExpect(jsonPath("$.langue").value("en"));
    }

    @Test
    void registerDevice_returns201Created() throws Exception {
        UUID deviceId = UUID.randomUUID();
        DeviceResponse device = new DeviceResponse(deviceId, Plateforme.ANDROID, "1.2.0", Instant.now());
        when(authService.registerDevice(eq(currentUser.id()), any())).thenReturn(device);

        mockMvc.perform(post("/api/v1/moi/appareils")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"plateforme":"ANDROID","versionApp":"1.2.0","jetonPush":"fcm-token"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idAppareil").value(deviceId.toString()))
                .andExpect(jsonPath("$.plateforme").value("ANDROID"));
    }
}
