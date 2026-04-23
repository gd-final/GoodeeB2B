package com.goodee.b2b.member;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MemberDestinationSettingRepository extends JpaRepository<MemberDestinationSetting, Long> {


    @EntityGraph(attributePaths = {"destination"})
    Optional<MemberDestinationSetting> findByOwnerAndAddressPrimaryTrue(Member member);

    // 일치 값 확인용
    Optional<MemberDestinationSetting> findByOwnerAndDestination(Member member, MemberDestination destination);

}
