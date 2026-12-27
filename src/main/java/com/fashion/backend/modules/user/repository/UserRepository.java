package com.fashion.backend.modules.user.repository;

import com.fashion.backend.modules.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.fashion.backend.common.constant.RoleType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    @Query(value = "select * from users where id = :id and role = 'ROLE_CUSTOMER' for update", nativeQuery = true)
    Optional<User> lockCustomer(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.email = :email")
    Optional<User> findByEmailForUpdate(@Param("email") String email);
    boolean existsByEmail(String email);
    boolean existsByEmailIgnoreCase(String email);

    @Query("select u from User u where u.role = :role and "
            + "(:query = '' or lower(u.email) like lower(concat('%', :query, '%')) "
            + "or lower(u.fullName) like lower(concat('%', :query, '%')))")
    Page<User> searchByRole(@Param("role") RoleType role,
                            @Param("query") String query,
                            Pageable pageable);
}
