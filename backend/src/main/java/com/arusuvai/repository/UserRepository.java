package com.arusuvai.repository;

import com.arusuvai.entity.RoleName;
import com.arusuvai.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    long countByRole_Name(RoleName name);

    List<User> findTop8ByOrderByCreatedAtDesc();

    List<User> findByCreatedAtGreaterThanEqual(LocalDateTime since);

    @Query("select u from User u where lower(u.fullName) like :q or lower(u.email) like :q")
    Page<User> searchAll(@Param("q") String q, Pageable pageable);

    @Query("select u from User u where u.role.name = :role and (lower(u.fullName) like :q or lower(u.email) like :q)")
    Page<User> searchByRole(@Param("role") RoleName role, @Param("q") String q, Pageable pageable);

    /** Owners that do not have a restaurant yet (used by the admin "add restaurant" form). */
    @Query("select u from User u where u.role.name = com.arusuvai.entity.RoleName.ROLE_OWNER "
            + "and u.active = true and not exists (select r.id from Restaurant r where r.owner = u) order by u.fullName")
    List<User> findOwnersWithoutRestaurant();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);
}
