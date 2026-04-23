package com.goodee.b2b.member;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MemberAccountRepository extends JpaRepository<MemberAccount, Long> {

    Optional<MemberAccount> findByOwnerAndDeletedFalse(Member member);

    long countByOwner(Member member);

    boolean existsByAccountNumber(String accountNumber);

    Optional<MemberAccount> findByAccountNumber(String accountNumber);

    Optional<MemberAccount> findByOwnerAndAccountPrimaryTrue(Member member);

    @Modifying
    @Query("UPDATE MemberAccount acc SET acc.deleted = true WHERE acc.owner = :owner AND acc.deleted = false")
    void softDeletedByOwner(@Param("owner") Member owner);
}
