package au.edu.rmit.sept.webapp.models;

public enum Role {
    USER("Can browse and use the app") {
        @Override
        public boolean canBanUsers() {
            return false;
        }

        @Override
        public boolean canAccessAdminPanel() {
            return false;
        }
    },

    ADMIN("Can manage users and moderate content") {
        @Override
        public boolean canBanUsers() {
            return true;
        }

        @Override
        public boolean canAccessAdminPanel() {
            return true;
        }
    },

    SUPERADMIN("Full system access and configuration control") {
        @Override
        public boolean canBanUsers() {
            return true;
        }

        @Override
        public boolean canAccessAdminPanel() {
            return true;
        }

        @Override
        public boolean canModifyAdmins() {
            return true;
        }
    },

    TEMP("Temporary role for testing defaults");

    private final String description;

    Role(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public boolean canBanUsers() {
        return false;
    }

    public boolean canAccessAdminPanel() {
        return false;
    }

    public boolean canModifyAdmins() {
        return false;
    }
}
