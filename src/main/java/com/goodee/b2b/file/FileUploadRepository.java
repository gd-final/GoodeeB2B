package com.goodee.b2b.file;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FileUploadRepository extends JpaRepository<FileUpload, Long> {
    // SoftDeleted=false인 조건으로 (domainType,domainId) 넘겨서 파일 목록 조회
    List<FileUpload> findByDomainTypeAndDomainIdAndIsDeletedFalse(String domainType, Long domainId);

    @Modifying
    @Query("UPDATE FileUpload f SET f.isDeleted = true WHERE f.id IN :ids")
    void softDeleteByIds(@Param("ids") List<Long> ids);

    List<FileUpload> findByDomainTypeAndDomainIdAndFileRoleAndIsDeletedFalse(
            String domainType, Long domainId, String fileRole);

    List<FileUpload> findByDomainTypeAndDomainIdAndFileRoleAndIsDeletedFalseOrderBySortNoAsc(
            String domainType, Long domainId, String fileRole);

    List<FileUpload> findByDomainTypeAndDomainIdInAndFileRoleAndIsDeletedFalseOrderBySortNoAsc(
            String domainType, List<Long> domainIds, String fileRole);

    List<FileUpload> findByDomainTypeAndDomainIdInAndIsDeletedFalseOrderBySortNoAsc(
            String domainType, List<Long> domainIds);



    // 파일 UUID 이름으로 조회
    Optional<FileUpload> findByUuidNameAndIsDeletedFalse(String uuidName);

    @Query("SELECT MAX(f.sortNo) FROM FileUpload f " +
            "WHERE f.domainType = :domainType " +
            "AND f.domainId = :domainId " +
            "AND f.fileRole = :fileRole " +
            "AND f.isDeleted = false")
    Integer findMaxSortNo(@Param("domainType") String domainType,
                          @Param("domainId") Long domainId,
                          @Param("fileRole") String fileRole);




}
