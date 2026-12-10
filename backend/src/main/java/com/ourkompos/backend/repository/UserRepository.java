package com.ourkompos.backend.repository;

import com.ourkompos.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Integer> {
    Optional<User> findByNoHp(String noHp);
    Optional<User> findByQrToken(String qrToken);
    boolean existsByNoHp(String noHp);
    boolean existsByNoRumah(String noRumah);

    @Query("SELECT u FROM User u WHERE u.role = com.ourkompos.backend.entity.Role.WARGA " +
           "AND NOT EXISTS (SELECT 1 FROM WasteDeposit wd WHERE wd.warga = u) " +
           "ORDER BY u.noRumah ASC")
    List<User> findUnreachedWarga();
}
