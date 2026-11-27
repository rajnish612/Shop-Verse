package com.server.server.repository;

import com.server.server.entity.EmailChangeToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EmailChangeTokenRepo
        extends JpaRepository<EmailChangeToken, Long> {

    Optional<EmailChangeToken> findByUserId(Long userId);

    void deleteByUserId(Long userId);
}