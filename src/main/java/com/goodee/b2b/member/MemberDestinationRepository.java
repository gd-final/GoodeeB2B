package com.goodee.b2b.member;

import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MemberDestinationRepository extends JpaRepository<MemberDestination, Long>, MemberDestinationRepositoryForDsl {

    @EntityGraph(attributePaths = {"owner"})
    Optional<MemberDestination> findByIdAndDeletedFalse(Long id);

}
