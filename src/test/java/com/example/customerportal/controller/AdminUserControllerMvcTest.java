package com.example.customerportal.controller;

import com.example.customerportal.domain.Role;
import com.example.customerportal.domain.User;
import com.example.customerportal.dto.UserForm;
import com.example.customerportal.service.UserService;
import com.example.customerportal.util.SecurityUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminUserController.class)
@ActiveProfiles("test")
class AdminUserControllerMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @MockBean
    private SecurityUtils securityUtils;

    private User testUser;
    private UUID testId;

    @BeforeEach
    void setUp() {
        testId = UUID.randomUUID();
        testUser = new User();
        testUser.setId(testId);
        testUser.setUsername("testuser");
        testUser.setRole(Role.STAFF);
        testUser.setEnabled(true);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void listUsers_asAdmin_showsUserList() throws Exception {
        when(userService.findAll(any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(testUser)));

        mockMvc.perform(get("/admin/users"))
            .andExpect(status().isOk())
            .andExpect(view().name("admin/users/list"))
            .andExpect(model().attributeExists("users"));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void listUsers_asStaff_forbidden() throws Exception {
        mockMvc.perform(get("/admin/users"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "VIEWER")
    void listUsers_asViewer_forbidden() throws Exception {
        mockMvc.perform(get("/admin/users"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void newUserForm_asAdmin_showsForm() throws Exception {
        mockMvc.perform(get("/admin/users/new"))
            .andExpect(status().isOk())
            .andExpect(view().name("admin/users/form"))
            .andExpect(model().attributeExists("userForm"))
            .andExpect(model().attributeExists("roles"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createUser_validForm_redirectsToList() throws Exception {
        when(userService.isUsernameTaken(any())).thenReturn(false);
        when(userService.create(any(UserForm.class), any(), any()))
            .thenReturn(testUser);

        mockMvc.perform(post("/admin/users")
                .with(csrf())
                .param("username", "newuser")
                .param("password", "password123")
                .param("confirmPassword", "password123")
                .param("role", "STAFF"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/users"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createUser_existingUsername_showsError() throws Exception {
        when(userService.isUsernameTaken("existinguser")).thenReturn(true);

        mockMvc.perform(post("/admin/users")
                .with(csrf())
                .param("username", "existinguser")
                .param("password", "password123")
                .param("confirmPassword", "password123")
                .param("role", "STAFF"))
            .andExpect(status().isOk())
            .andExpect(view().name("admin/users/form"))
            .andExpect(model().hasErrors());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createUser_passwordMismatch_showsError() throws Exception {
        when(userService.isUsernameTaken(any())).thenReturn(false);

        mockMvc.perform(post("/admin/users")
                .with(csrf())
                .param("username", "newuser")
                .param("password", "password123")
                .param("confirmPassword", "differentpassword")
                .param("role", "STAFF"))
            .andExpect(status().isOk())
            .andExpect(view().name("admin/users/form"))
            .andExpect(model().hasErrors());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void editUserForm_asAdmin_showsForm() throws Exception {
        UserForm form = new UserForm();
        form.setId(testId);
        form.setUsername("testuser");
        when(userService.findById(testId)).thenReturn(testUser);
        when(userService.toForm(testUser)).thenReturn(form);

        mockMvc.perform(get("/admin/users/" + testId + "/edit"))
            .andExpect(status().isOk())
            .andExpect(view().name("admin/users/form"))
            .andExpect(model().attributeExists("userForm"))
            .andExpect(model().attributeExists("user"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateUser_validForm_redirectsToList() throws Exception {
        when(userService.update(any(UUID.class), any(UserForm.class), any(), any()))
            .thenReturn(testUser);

        mockMvc.perform(post("/admin/users/" + testId)
                .with(csrf())
                .param("role", "ADMIN")
                .param("enabled", "true"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/users"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void resetPassword_asAdmin_redirectsToEditForm() throws Exception {
        mockMvc.perform(post("/admin/users/" + testId + "/reset-password")
                .with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/users/" + testId + "/edit"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void unlockUser_asAdmin_redirectsToEditForm() throws Exception {
        mockMvc.perform(post("/admin/users/" + testId + "/unlock")
                .with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/admin/users/" + testId + "/edit"));
    }

    @Test
    void adminEndpoint_unauthenticated_redirectsToLogin() throws Exception {
        mockMvc.perform(get("/admin/users"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("**/login"));
    }
}
