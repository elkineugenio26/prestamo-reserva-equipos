package edu.unit5.labloans.adapters.out.persistence;

import edu.unit5.labloans.domain.model.Role;
import edu.unit5.labloans.domain.model.UserAccount;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "app_user")
class UserAccountEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    protected UserAccountEntity() {
    }

    static UserAccountEntity from(UserAccount a) {
        UserAccountEntity e = new UserAccountEntity();
        e.id = a.id();
        e.username = a.username();
        e.passwordHash = a.passwordHash();
        e.role = a.role();
        return e;
    }

    UserAccount toDomain() {
        return new UserAccount(id, username, passwordHash, role);
    }
}
