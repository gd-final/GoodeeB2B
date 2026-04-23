package com.goodee.b2b.member;

import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberAccountService {

    private final MemberHistoryService historyS;

    private final MemberAccountRepository accountR;
    private final MemberRepository memberR;

    public List<MemberAccountResponseDto> findByMember(Member member){

        boolean isParents = member.getParentsEmail() == null;

        Member owner = isParents ? member : memberR.findByEmail(member.getParentsEmail()).orElseThrow(() -> new EntityNotFoundException("부모 계정을 찾을 수 없습니다."));
        // 판매자 안할거면 등록 안해도 되니까 터트리면 안됨
        List<MemberAccountResponseDto> myList = new ArrayList<>();
        accountR.findByOwnerAndDeletedFalse(owner).ifPresent(account -> myList.add(mappingFromAccount(account)));

        return myList;
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> createAccount(MemberAccountRequestDto requestDto, Long ownerId){

        Member parents = memberR.findById(ownerId).orElseThrow(() -> new AccessDeniedException("어떻게 왔냐"));
        if(parents.getParentsEmail() != null) throw new AccessDeniedException("자식 계정은 계좌를 등록할 수 없습니다.");

        // 계좌 개수를 1개 유지하기 위해 삭제 후 재등록
        accountR.softDeletedByOwner(parents);

        MemberAccount account = MemberAccount.builder()
                .owner(parents)
                .bankName(requestDto.getBankName())
                .bankCode(requestDto.getBankCode())
                .ownerName(requestDto.getOwnerName())
                .accountNumber(requestDto.getAccountNumber())
                .accountPrimary(true)
                .parents(true)
                .parentsEmail(parents.getEmail())
                .deleted(false)
                .build();

        accountR.save(account);

        historyS.createHistory(parents, "account", "MASKED", "MASKED", "계좌번호 변경");
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("정산 계좌 변경에 성공했습니다.").build());
    }

    // 26.04.01 기준 현재 미사용
    @Transactional
    public ResponseEntity<ApiResponseDto> deleteAccount(Member member, String accountNumber) {
        // 1. 검증 및 데이터 조회 (Service 내부 로직으로 분리)
        MemberAccount account = findAndValidateAccount(member, accountNumber);

        // 2. 삭제 전용 비즈니스 검증
        if (account.isAccountPrimary()) {
            return ResponseEntity.status(403).body(new ApiResponseDto(false, "기본 계좌는 삭제할 수 없습니다.", null));
        }

        accountR.delete(account);
        return ResponseEntity.ok(new ApiResponseDto(true, "계좌가 삭제되었습니다.", null));
    }

    // 26.04.01 기준 현재 미사용
    @Transactional
    public ResponseEntity<ApiResponseDto> primaryAccount(Member member, String accountNumber) {
        // 1. 대상 계좌 검증
        MemberAccount afterAccount = findAndValidateAccount(member, accountNumber);

        // 2. 기존 기본 계좌 해제 (Optional 처리 개선)
        accountR.findByOwnerAndAccountPrimaryTrue(member)
                .ifPresent(before -> {
                    before.setAccountPrimary(false);
                    accountR.save(before);
                });

        // 3. 새로운 기본 계좌 설정
        afterAccount.setAccountPrimary(true);
        accountR.save(afterAccount);

        return ResponseEntity.ok(new ApiResponseDto(true, "기본 계좌가 변경되었습니다.", null));
    }

    // 공통 검증 로직 (ResponseEntity를 반환하지 않고 객체를 반환하거나 예외를 던짐)
    private MemberAccount findAndValidateAccount(Member member, String accountNumber) {
        MemberAccount account = accountR.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 계좌번호입니다."));

        if (!member.equals(account.getOwner())) {
            throw new AccessDeniedException("해당 계정에 등록된 계좌가 아닙니다.");
        }
        return account;
    }

    public MemberAccountResponseDto mappingFromAccount(MemberAccount memberAccount){
        return MemberAccountResponseDto.builder()
                .id(memberAccount.getId())
                .bankName(memberAccount.getBankName())
                .bankCode(memberAccount.getBankCode())
                .ownerName(memberAccount.getOwnerName())
                .accountNumber(memberAccount.getAccountNumber())
                .primary(memberAccount.isAccountPrimary())
                .build();
    }
}
