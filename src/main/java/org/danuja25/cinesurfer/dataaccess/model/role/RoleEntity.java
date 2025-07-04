package org.danuja25.cinesurfer.dataaccess.model.role;
import jakarta.persistence.*;

@Entity
@Table(name = "roles")
public class RoleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false, unique = true)
    private RoleName name;

    public RoleEntity() {}

    public RoleEntity(RoleName name) {
        this.name = name;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public RoleName getName() { return name; }
    public void setName(RoleName name) { this.name = name; }

    public enum RoleName {
        ROLE_ADMIN,      // Can manage movies, users, and comments
        ROLE_MODERATOR,  // Can manage movies and comments
        ROLE_USER        // Can view movies and add comments
    }
}
