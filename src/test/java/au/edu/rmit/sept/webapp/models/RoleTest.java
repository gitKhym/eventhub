package au.edu.rmit.sept.webapp.models;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RoleTest {

    @Test
    void descriptionsShouldMatch() {
        assertEquals("Can browse and use the app", Role.USER.getDescription());
        assertEquals("Can manage users and moderate content", Role.ADMIN.getDescription());
        assertEquals("Full system access and configuration control", Role.SUPERADMIN.getDescription());
    }

    @Test
    void userPermissions() {
        Role role = Role.USER;
        assertFalse(role.canBanUsers());
        assertFalse(role.canAccessAdminPanel());
        assertFalse(role.canModifyAdmins());
    }

    @Test
    void adminPermissions() {
        Role role = Role.ADMIN;
        assertTrue(role.canBanUsers());
        assertTrue(role.canAccessAdminPanel());
        assertFalse(role.canModifyAdmins());
    }

    @Test
    void superadminPermissions() {
        Role role = Role.SUPERADMIN;
        assertTrue(role.canBanUsers());
        assertTrue(role.canAccessAdminPanel());
        assertTrue(role.canModifyAdmins());
    }

    @Test
    void valueOfShouldReturnCorrectEnum() {
        assertEquals(Role.USER, Role.valueOf("USER"));
        assertEquals(Role.ADMIN, Role.valueOf("ADMIN"));
        assertEquals(Role.SUPERADMIN, Role.valueOf("SUPERADMIN"));
    }

    @Test
    void valuesShouldContainAllRoles() {
        Role[] roles = Role.values();
        assertEquals(4, roles.length);
        assertTrue(java.util.Arrays.asList(roles).contains(Role.USER));
        assertTrue(java.util.Arrays.asList(roles).contains(Role.ADMIN));
        assertTrue(java.util.Arrays.asList(roles).contains(Role.SUPERADMIN));
    }

    @Test
    void tempRoleShouldUseDefaultPermissions() {
        Role temp = Role.TEMP;
        assertFalse(temp.canBanUsers(), "TEMP should not be able to ban users by default");
        assertFalse(temp.canAccessAdminPanel(), "TEMP should not have admin panel access by default");
        assertFalse(temp.canModifyAdmins(), "TEMP should not be able to modify admins by default");
    }

}