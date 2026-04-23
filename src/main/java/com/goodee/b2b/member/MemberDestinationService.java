package com.goodee.b2b.member;

import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import com.goodee.b2b.utils.exception.exs.DuplicatedException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class MemberDestinationService {

    private final MemberHistoryService historyS;

    private final MemberDestinationRepository destR;
    private final MemberDestinationSettingRepository settingR;
    private final MemberRepository memberR;

    @Transactional
    public List<MemberDestinationResponseDto> findAllByMember(Member member){

        List<Long> memberIds = new ArrayList<>();
        memberIds.add(member.getId());

        if(member.getParentsEmail() != null && member.getParentsEmail().contains("@")){
            memberR.findByEmail(member.getParentsEmail()).ifPresent(parents -> memberIds.add(parents.getId()));
        }
        return destR.getMyDestination(memberIds, memberIds.getFirst());
    }

    @Transactional
    public List<MemberDestinationResponseDto> findAllByEmail(String email){

        Member member = memberR.findByEmail(email).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 계정으로 접근했습니다."));
        List<Long> memberIds = new ArrayList<>();
        memberIds.add(member.getId());

        if(member.getParentsEmail() != null && member.getParentsEmail().contains("@")){
            memberR.findByEmail(member.getParentsEmail()).ifPresent(parents -> memberIds.add(parents.getId()));
        }
        return destR.getMyDestination(memberIds, memberIds.getFirst());
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> createDestination(MemberDestinationRequestDto requestDto, Long memberId){

        // 제어자 확인
        Member member = memberR.findById(memberId).orElseThrow(() -> new EntityNotFoundException("계정 정보를 찾을 수 없습니다."));
        // false면 부모, true면 자식
        boolean hasParents = member.getParentsEmail() != null && member.getParentsEmail().contains("@");

        // 자식 계정 관리 페이지에서 온 요청인가?(제어자가 본인인지 부모인지 확인)
        Long conditionId = memberId;
        Member targetMember = member;
        if(requestDto.getTargetEmail() != null && requestDto.getControllerEmail() != null){
            // 제어자가 올바른 부모인지 확인
            if(!requestDto.getControllerEmail().equals(member.getEmail())) throw new AccessDeniedException("접근 권한이 없습니다.");
            Member child = memberR.findByEmail(requestDto.getTargetEmail()).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 자식 계정입니다."));
            targetMember = child;
            conditionId = child.getId();
        }

        // 개수 제한 확인
        // 변경 대상 아이디 담아서 변경 대상 제한 수 확인
        List<Long> memberIds = new ArrayList<>();
        memberIds.add(conditionId);
        List<MemberDestinationResponseDto> myDestination = destR.getMyDestination(memberIds, conditionId);
        int size = myDestination.size();

        // 자식은 3개까지, 부모는 1개만
        int limit = conditionId.equals(memberId) && !hasParents ? 1 : 3;
        if(size >= limit) throw new AccessDeniedException("등록 된 배송지 개수가 최대치입니다.");

        // 자식 계정은 부모 계정 배송지까지 포함하여 기본 배송지 존재 여부를 판단
        if(hasParents || !targetMember.equals(member)){
            myDestination = null;
            memberR.findByEmail(targetMember.getParentsEmail()).ifPresent(parents -> memberIds.add(parents.getId()));
            myDestination = destR.getMyDestination(memberIds, conditionId);
        }

        log.error("배송지 생성: {}", myDestination);
        // 기본 배송지로 넣을지 확인
        boolean isDefault = true;
        if(myDestination.size() > 0){
            for(MemberDestinationResponseDto dto : myDestination){
                if(dto.isPrimary()){
                    isDefault = false;
                    break;
                }
            }
        }

        // 배송지 등록
        MemberDestination dest = MemberDestination.builder()
                .owner(targetMember)
                .title(requestDto.getTitle())
                .zipCode(requestDto.getZipCode())
                .address(requestDto.getAddress())
                .detail(requestDto.getAddressDetail())
                .build();

        // 개인 설정 등록
        MemberDestinationSetting setting = MemberDestinationSetting.builder()
                .destination(dest)
                .owner(targetMember)
                .addressPrimary(isDefault)
                .build();

        destR.save(dest);
        settingR.save(setting);

        historyS.createHistory(targetMember, "destination", "-",
                requestDto.getAddress()+", "+requestDto.getAddressDetail(), !conditionId.equals(memberId) && !hasParents ? "신규 배송지 등록(부모 -> 자식)" : "신규 배송지 등록");
        if(isDefault) historyS.createHistory(targetMember, "destination", "-", "SetDefault", !conditionId.equals(memberId) && !hasParents ? "기본 배송지 등록(부모 -> 자식)" : "기본 배송지 등록");

        return ResponseEntity.ok().body(ApiResponseDto.builder().success(true).message("배송지가 성공적으로 등록되었습니다.").build());
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> deleteAddress(String email, MemberDestinationRequestDto requestDto){

        Long id = requestDto.getId();
        MemberDestination destination = destR.findById(id).orElseThrow(() -> new EntityNotFoundException("삭제할 배송지가 존재하지 않습니다."));

        Member targetMember = null;
        if(requestDto.getTargetEmail() != null && requestDto.getControllerEmail() != null){
            targetMember = memberR.findByEmail(requestDto.getTargetEmail()).orElseThrow(() -> new EntityNotFoundException("배송지 변경 대상 계정을 찾을 수 없습니다."));
        }
        else targetMember = memberR.findByEmail(email).orElseThrow(() -> new EntityNotFoundException("배송지 변경 대상 계정을 찾을 수 없습니다."));

        boolean isParent = targetMember.getParentsEmail() == null;
        // 부모이면서 배송지의 등록자의 부모 아이디가 나랑 일치하면 -> 내 자식 계정이면 권한 인정
        // 내가 이 배송지 등록자면 -> 권한 인정
        // 즉, 내가 등록자 부모도 아니고 내 것도 아닌데 접근하면 예외
        if(!(isParent && targetMember.getEmail().equals(destination.getOwner().getParentsEmail()))
                && !targetMember.equals(destination.getOwner())) throw new AccessDeniedException("삭제 권한이 없는 배송지입니다.");


        // 여기까지 왔다는 건 내가 배송지 등록자이거나 부모라는 의미
        // 부모일 수 있으니 owner를 얻어서 작업
        Member owner = destination.getOwner();
        MemberDestinationSetting setting = settingR.findByOwnerAndDestination(owner, destination).orElseThrow(() -> new EntityNotFoundException("나의 배송지가 아닙니다."));

        // 배송지가 기본 배송지일 때 삭제 불가
        if(setting.isAddressPrimary()) throw new AccessDeniedException("기본 배송지는 삭제할 수 없습니다.");

        destination.setDeleted(true);
        destR.save(destination);

        // 자식이 직접 하든 부모가 자식 배송지를 삭제하든 삭제처리
        settingR.delete(setting);

        historyS.createHistory(targetMember, "destination", destination.getAddress()+", "+destination.getDetail(), "DELETED", targetMember.equals(owner) ? "배송지 삭제" : "배송지 삭제(부모 -> 자식)" );

        return ResponseEntity.ok().body(ApiResponseDto.builder().success(true).message("배송지가 삭제되었습니다.").build());
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> updateParentAddress(Member member, MemberDestinationRequestDto dto){

        if(member.getParentsEmail() != null) throw new AccessDeniedException("해당 기능에 접근할 수 없습니다.");

        MemberDestination destination = destR.findById(dto.getId()).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 배송지입니다."));

        if(!destination.getOwner().equals(member)) throw new AccessDeniedException("내 계정의 배송지가 아닙니다.");

        String beforeAddress = destination.getAddress() +", "+ destination.getDetail();

        destination.setTitle(dto.getTitle());
        destination.setZipCode(dto.getZipCode());
        destination.setAddress(dto.getAddress());
        destination.setDetail(dto.getAddressDetail());

        destR.save(destination);

        historyS.createHistory(member, "destination", beforeAddress, destination.getAddress() +", "+ destination.getDetail(), "배송지 변경");
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("배송지가 변경되었습니다.").build());
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> primaryAddress(String email, MemberDestinationRequestDto requestDto){

        Long id = requestDto.getId();

        Member targetMember = null;
        if(requestDto.getTargetEmail() != null && requestDto.getControllerEmail() != null){
            targetMember = memberR.findByEmail(requestDto.getTargetEmail()).orElseThrow(() -> new EntityNotFoundException("배송지 변경 대상 계정을 찾을 수 없습니다."));
        }
        else targetMember = memberR.findByEmail(email).orElseThrow(() -> new EntityNotFoundException("배송지 변경 대상 계정을 찾을 수 없습니다."));

        MemberDestinationSetting beforePrimary = settingR.findByOwnerAndAddressPrimaryTrue(targetMember).orElseThrow(() -> new EntityNotFoundException("기존 기본 배송지를 찾을 수 없습니다."));
        MemberDestination destination = destR.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException("기본 배송지로 설정할 배송지를 찾을 수 없습니다."));

        // 배송지 주인이 나 또는 내 부모인 것만 기본 배송지로 등록 가능
        boolean isChild = targetMember.getParentsEmail() != null && targetMember.getParentsEmail().contains("@");
        boolean canSetting = destination.getOwner().equals(targetMember) || (isChild && targetMember.getParentsEmail().equals(destination.getOwner().getEmail()));
        if(!canSetting) throw new AccessDeniedException("해당 배송지를 기본 배송지로 등록할 수 없는 권한 사용자입니다.");

        if(beforePrimary.getDestination().getId().equals(destination.getId())) throw new DuplicatedException("이미 기본 배송지로 등록되어있습니다.");

        MemberDestinationSetting afterPrimary = settingR.findByOwnerAndDestination(targetMember, destination)
                .orElseThrow(() -> new EntityNotFoundException("사용자에게 등록되지 않은 배송지에 접근했습니다."));

        beforePrimary.setAddressPrimary(false);
        afterPrimary.setAddressPrimary(true);

        historyS.createHistory(targetMember, "destination", beforePrimary.getDestination().getAddress() +", "+ beforePrimary.getDestination().getDetail(),
                destination.getAddress() +", "+ destination.getDetail(), targetMember.getEmail() != email ? "기본 배송지 변경(부모 -> 자식)" : "기본 배송지 변경");

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("기본 배송지가 변경되었습니다.").build());
    }

    // 자식 계정 생성 시 기본 배송지 만들어주기
    @Transactional
    public ResponseEntity<ApiResponseDto> createPrimaryToChild(Member parents, Member child, String addressId){
        if(child.getParentsEmail() == null || child.getParentsEmail().isBlank()) throw new AccessDeniedException("잘못 된 접근입니다.");

        if(settingR.findByOwnerAndAddressPrimaryTrue(child).isPresent()) throw new DuplicatedException("이미 기본 배송지가 존재하는 계정입니다.");

        Long id = Long.parseLong(addressId);

        MemberDestination destination = destR.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException("자식 계정에 할당 할 기본 배송지 조회 실패"));

        if(!destination.getOwner().equals(parents)) throw new AccessDeniedException("부모의 배송지가 아닙니다.");

        MemberDestinationSetting parentsPrimary = settingR.findByOwnerAndAddressPrimaryTrue(parents).orElseThrow(() -> new EntityNotFoundException("부모의 기본 배송지가 존재하지 않습니다."));
        if(!parentsPrimary.getDestination().equals(destination)) throw new AccessDeniedException("부모의 기본 배송지가 아닙니다.");

        if(settingR.findByOwnerAndDestination(child, destination).isPresent()) throw new DuplicatedException("자식 계정에 이미 해당 배송지가 등록되어 있습니다.");

        MemberDestinationSetting setting = MemberDestinationSetting.builder()
                .destination(destination)
                .owner(child)
                .addressPrimary(true)
                .build();
        settingR.save(setting);

        historyS.createHistory(child, "destination", "-", destination.getAddress() +", "+ destination.getDetail(), "기본 배송지 설정(부모 -> 자식)");
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("자식 계정 기본 배송지 등록 성공").build());
    }

    public MemberDestinationResponseDto mappingFromDestination(MemberDestination destination){
        return MemberDestinationResponseDto.builder()
                .id(destination.getId())
                .title(destination.getTitle())
                .zipCode(destination.getZipCode())
                .address(destination.getAddress())
                .build();
    }
}
