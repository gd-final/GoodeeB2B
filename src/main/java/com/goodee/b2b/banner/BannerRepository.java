package com.goodee.b2b.banner;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;


public interface BannerRepository extends JpaRepository<Banner, Long> {

    @Query("""
    select coalesce(max(b.sortNo), 0)
    from Banner b
    where b.state = :state
    """)
    Integer findMaxSortNoByState(@Param("state") BannerState state);

    @Modifying
    @Query("""
    update Banner b
    set b.sortNo = b.sortNo - 1
    where b.state = :state
    and b.sortNo > :currentSortNo
    """)
    void decreaseSortNoGreaterThan(@Param("state") BannerState state,
                                   @Param("currentSortNo") Integer currentSortNo);


    List<Banner> findAllByIdInAndState(List<Long> ids, BannerState state);

    // 대기중 액티브로
    List<Banner> findAllByStateAndStartAtLessThanEqualOrderByStartAtAsc(BannerState state, LocalDate date);

    // 노출중 -> 만료일 ,만료상태로 변환
    List<Banner> findAllByStateAndEndAtLessThanOrderBySortNoAsc(BannerState state, LocalDate endAt);

    List<Banner> findAllByIdIn(List<Long> ids);
    // 전체
    List<Banner> findAllByOrderByUpdatedDesc();
    // ACTIVE 활성화 전체
    List<Banner> findAllByStateOrderBySortNoAsc(BannerState state);
    // STOPPED 비활성화, EXPIRED 만료 전체
    List<Banner> findAllByStateOrderByUpdatedDesc(BannerState state);
    // 중지,만료 전체
    List<Banner> findAllByStateInOrderByUpdatedDesc(List<BannerState> states);
}
