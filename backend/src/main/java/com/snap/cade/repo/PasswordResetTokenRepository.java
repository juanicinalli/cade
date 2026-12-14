package com.snap.cade.repo;

import com.snap.cade.domain.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    /** Invalida (marca como usados) todos los tokens sin usar de un usuario. */
    @Modifying(flushAutomatically = true)
    @Query("update PasswordResetToken t set t.usadoEn = :ahora where t.usuarioId = :usuarioId and t.usadoEn is null")
    int invalidarPendientes(@Param("usuarioId") Long usuarioId, @Param("ahora") LocalDateTime ahora);

    /**
     * Consume el token de forma atomica: devuelve 1 solo si seguia sin usar. Dos pedidos
     * simultaneos con el mismo enlace no pueden ganar los dos.
     */
    @Modifying(flushAutomatically = true)
    @Query("update PasswordResetToken t set t.usadoEn = :ahora where t.id = :id and t.usadoEn is null")
    int marcarUsado(@Param("id") Long id, @Param("ahora") LocalDateTime ahora);
}
