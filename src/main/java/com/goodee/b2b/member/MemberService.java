package com.goodee.b2b.member;

import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import com.goodee.b2b.file.FileService;
import com.goodee.b2b.sms.JavaMailService;
import com.goodee.b2b.wishlist.WishlistService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.FileSystemException;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class MemberService {

    private final FileService fileS;
    private final JavaMailService mailS;
    private final WishlistService wishlistS;
    private final MemberDestinationService destS;
    private final MemberHistoryService historyS;

    private final MemberRepository memberR;
    private final AuthorityRepository authR;
    private final MemberAuthorityRepository memberAuthR;
    private final DecideSellerAuthRepository sellerAuthR;
    private final BuyerGradeRepository buyerGradeR;
    private final SellerGradeRepository sellerGradeR;

    private final PasswordEncoder passwordEncoder;

    public Optional<Member> findByEmail(String email) {
        log.info("findByEmail에서 호출됨");
        return memberR.findByEmail(email);
    }

    public boolean isDuplicatedEmail(String email){
        return memberR.existsByEmail(email);
    }

    public boolean isDuplicatedBizNo(String bizNo){
        return memberR.existsByBizNo(bizNo);
    }

    public Optional<Member> findByBizNo(String bizNo) {
        log.info("findByBizNo에서 호출됨");
        return memberR.findByBizNo(bizNo);
    }

    public Optional<Member> findVerifyCode(String code){
        log.info("findVerifyCode에서 호출됨");
        return  memberR.findByVerifyCode(code);
    }

    public MemberResponseDto getMemberResponseDtoByEmail(String email){
        Member member = findByEmail(email).orElseThrow(() -> new EntityNotFoundException("계정을 찾을 수 없습니다."));
        return mappingFromMember(member);
    }

    public List<Member> findAllAdmins() {
        return memberR.findAllAdmins();
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> changePassword(String email, String newPassword){
        Member member = memberR.findByEmail(email).orElseThrow(() -> new UsernameNotFoundException("User Not Found"));

        ApiResponseDto dto = ApiResponseDto.builder().success(false).message("현재 비밀번호와 같은 비밀번호로 설정할 수 없습니다.").build();
        if(isEqualsPassword(member, newPassword)) return ResponseEntity.status(409).body(dto);
        member.setPassword(passwordEncoder.encode(newPassword));
        member.setMissMatchCount(0);

        memberR.save(member);

        dto.setMessage("비밀번호 변경에 실패했습니다. 다시 시도해주세요.");
        if(!passwordEncoder.matches(newPassword, member.getPassword())) return ResponseEntity.status(500).body(dto);

        dto.setSuccess(true);
        dto.setMessage("비밀번호 변경에 성공했습니다.");

        historyS.createHistory(member, "password", "MASKED", "MASKED", "비밀번호 변경");
        return ResponseEntity.ok(dto);
    }

    public boolean isEqualsPassword(Member member, String password){
        return passwordEncoder.matches(password, member.getPassword());
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> createMember(MemberSignupRequestDto requestDto, List<MultipartFile> files) {
        // catch에서 삭제하기 위해 생성
        List<String> savedPaths = new ArrayList<>();
        try{
            // 가입 이메일 중복 확인
            if (isDuplicatedEmail(requestDto.getEmail())) throw new IllegalArgumentException("Duplicate Email");
            // 비밀번호 확인 잘 됐는지 한번 더 확인
            if (!requestDto.getPassword().equals(requestDto.getPasswordConfirm()))
                throw new IllegalArgumentException("Password MissMatch");

            boolean isChild = requestDto.getParentsEmail() != null && isDuplicatedEmail(requestDto.getParentsEmail());
            // 부모계정일 때, 이미 가입 된 사업자번호인지 확인
            if (!isChild && memberR.existsByBizNo(requestDto.getBizNo())) {
                throw new IllegalArgumentException("Duplicate BizNo");
            }

            // 부모계정일 때, 서류 제출 여부 확인
            if(!isChild && (files == null ||files.size() < 2)) throw new FileSystemException("파일을 모두 업로드 해야 합니다.");
            if(!isChild){
                savedPaths = fileS.saveFiles(files, "SIGNUP", null);
                if(savedPaths == null || savedPaths.size() == 0) throw new FileSystemException("Fail Saved File");
            }

            // 이메일 인증 UUID 생성
            String uuid = UUID.randomUUID().toString().replaceAll("-","");
            // 비밀번호 해시화
            requestDto.setPassword(passwordEncoder.encode(requestDto.getPassword()));
            Member member = Member.create(requestDto);
            member.setBuyerGrade(buyerGradeR.findById(1L).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 멤버십입니다.")));
            member.setSellerGrade(sellerGradeR.findById(1L).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 멤버십입니다.")));
            member.setVerifyCode(uuid);

            // 멤버 데이터 저장
            memberR.save(member);
            // 권한 가져오기
            Authority authority = authR.findByauthorityName("VIEWER").orElseThrow(() -> new UsernameNotFoundException("Not Found"));

            MemberAuthority memberA = MemberAuthority.builder()
                    .authority(authority)
                    .member(member)
                    .build();
            // 멤버 권한 저장
            memberAuthR.save(memberA);

            historyS.createHistory(member, "member", "-", member.getEmail(), "신규 회원가입");
            // 기본 배송지 저장
            MemberDestinationRequestDto destinationRequestDto = MemberDestinationRequestDto.builder()
                    .title("본사")
                    .zipCode(requestDto.getZipCode())
                    .address(requestDto.getAddress())
                    .addressDetail(requestDto.getAddressDetail())
                    .build();
            destS.createDestination(destinationRequestDto, member.getId());

            mailS.sendVerifyMail(member.getEmail(), "GoodeeB2B 서비스 이용을 위한 회원가입 메일 인증 전송입니다.", uuid);

            // 본 계정 찜 폴더
            wishlistS.createDefaultFolder(member.getId());

            // 부모계정일 때, 첨부파일 DB에 반영
            if(!isChild) {
                fileS.saveFilesToDb(files, savedPaths, "SIGNUP", member.getId(), null);
            }


            ApiResponseDto dto = ApiResponseDto.builder().success(true).message("회원가입에 성공했습니다.").data(mappingFromMember(member)).build();
            return ResponseEntity.ok(dto);

        }
        catch (Exception e){
            log.error(e.getMessage());
            if(savedPaths.size() > 0) fileS.deleteFiles(savedPaths);

            ApiResponseDto dto = ApiResponseDto.builder().success(false).message(e.getMessage()).build();
            return ResponseEntity.badRequest().body(dto);
        }
    }


    @Transactional
    public ResponseEntity<ApiResponseDto> sendVerifyEmail(String email){
        ApiResponseDto dto = ApiResponseDto.builder().success(true).message("메일 전송을 완료했습니다.").build();
        try{

            String uuid = UUID.randomUUID().toString().replaceAll("-", "");
            mailS.sendVerifyMail(email, "GoodeeB2B 서비스 이용을 위한 메일 인증 전송입니다.", uuid);
            return ResponseEntity.ok(dto);
        } catch (Exception e) {
            dto.setSuccess(false);
            dto.setMessage("메일 전송을 실패했습니다. 잠시 후 다시 시도해주세요.");
            return ResponseEntity.status(500).body(dto);
        }
    }

    @Transactional
    public boolean checkVerifyCode(String code){
        Optional<Member> option = findVerifyCode(code);
        if(option.isEmpty()) return false;

        Member member = option.orElseThrow(() -> new EntityNotFoundException("해당 계정을 찾을 수 없습니다."));
        if(member.getStatus() == null || !member.getStatus().equals(MemberStatus.PENDING_EMAIL)) return false;

        member.setVerifyCode(null);
        member.setStatus(MemberStatus.PENDING_APPROVAL);
        memberR.save(member);

        historyS.createHistory(member, "mailVerified", "Not Verified", "Verified", "이메일 인증");
        return true;
    }

    @Transactional
    public int increaseLoginFailureCount(String email){
        Optional<Member> optional = memberR.findByEmail(email);

        // 아이디 없으면 무시
        if(optional.isEmpty()) return 0;

        log.info("increaseLoginFailureCount Target: {}",optional );
        Member member = optional.orElseThrow(() -> new UsernameNotFoundException("User Not Found"));

        Integer count = member.getMissMatchCount();
        count = (count == null || count == 0) ? 1 : count+1;
        if (count >= 5) member.setStatus(MemberStatus.LOCKED);
        member.setMissMatchCount(count);

        memberR.save(member);

        return count;
    }

    @Transactional
    public void resetLoginFailureCount(String email){
        Member member = memberR.findByEmail(email).orElseThrow(() -> new UsernameNotFoundException("User Not Found"));

        if(member.getStatus() == MemberStatus.LOCKED) member.setStatus(MemberStatus.ACTIVE);
        if(member.getMissMatchCount() != null && member.getMissMatchCount() > 0) member.setMissMatchCount(0);
    }

    public List<Member> getAllSimpleChilds(Long id){
        Member member = memberR.findById(id).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 계정입니다."));
        return memberR.findAllByParentsEmail(member.getEmail());
    }

    public ResponseEntity<ApiResponseDto> getChildApi(String parentsEmail){
        Member member = memberR.findByEmail(parentsEmail).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 계정입니다."));
        if(member.getParentsEmail() != null) throw new AccessDeniedException("접근 권한이 없는 기능입니다.");

        List<MemberResponseDto> childWithRole = memberR.getChildWithRole(parentsEmail).stream()
                .map(child -> {
                    child.setAddresses(destS.findAllByEmail(child.getEmail()));
                    return child;
                }).toList();
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("자식 계정을 성공적으로 조회했습니다.").data(childWithRole).build());
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> createChild(Long id, MemberChildSignupRequestDto requestDto){

        Member member = memberR.findById(id).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 계정의 요청입니다."));
        if(member.getParentsEmail() != null) throw new AccessDeniedException("잘못 된 접근입니다");

        if(!requestDto.getPassword().equals(requestDto.getPasswordConfirm())) throw new AccessDeniedException("잘못 된 접근입니다.");

        MemberSignupRequestDto dto = MemberSignupRequestDto.builder()
                .name(member.getName())
                .email(requestDto.getEmail())
                .password(passwordEncoder.encode(requestDto.getPassword()))
                .bizNo(member.getBizNo())
                .bizName(member.getBizName())
                .bizSector(member.getBizSector())
                .bizCeo(member.getBizCeo())
                .bizAddress(member.getBizAddress())
                .bizTel(member.getBizTel())
                .managerName(requestDto.getManagerName())
                .managerPhone(requestDto.getManagerPhone())
                .parentsEmail(requestDto.getParentsEmail())
                .build();

        Member child = Member.create(dto);
        child.setSellerGrade(sellerGradeR.findById(1L).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 멤버십입니다.")));
        child.setBuyerGrade(buyerGradeR.findById(1L).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 멤버십입니다.")));
        child.setStatus(MemberStatus.ACTIVE);
        child.setCreated(LocalDateTime.now());
        memberR.save(child);
        Long authCode = requestDto.isBuyer() && requestDto.isSeller() ? 4L : requestDto.isSeller() ? 3L : 2L;
        if(!requestDto.isSeller() && !requestDto.isBuyer()) authCode = 1L;
        Authority authority = authR.findById(authCode).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 권한 요청"));
        MemberAuthority memberAuth = MemberAuthority.builder()
                .authority(authority)
                .member(child)
                .build();

        memberAuthR.save(memberAuth);

        List<MemberDestinationResponseDto> parentsAddr = destS.findAllByMember(member);
        if(parentsAddr.size() != 1) log.error("부모 배송지가 1개가 아닙니다.");

        // 자식 계정 찜 폴더
        wishlistS.createDefaultFolder(child.getId());

        // 계정 관리 이력 생성
        historyS.createHistory(child, "member", "-", child.getEmail(), "자식계정 신규 생성");
        historyS.createHistory(child, "authority", "-", authToDisplayName(authority.getAuthorityName()), "자식계정 신규 생성");
        destS.createPrimaryToChild(member, child, parentsAddr.getFirst().getId().toString());

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("자식계정 생성을 완료했습니다.").build());
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> updateChild(Long id, MemberChildManageRequestDto manageDto){

        Member member = memberR.findById(id).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 계정의 요청입니다."));
        if(member.getParentsEmail() != null) throw new AccessDeniedException("잘못 된 접근입니다");

        Member child = memberR.findByEmail(manageDto.getEmail()).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 자식 계정입니다."));

        MemberStatus newStatus = manageDto.isStatus() ? MemberStatus.ACTIVE : MemberStatus.SUSPENDED;
        String statusChanged = null;
        if(!child.getStatus().equals(newStatus)){
            child.setStatus(newStatus);
            statusChanged = newStatus.name();
            memberR.save(child);
        }
        // 변경 이력 저장
        // 상태 값 변경 -> 소프트 삭제
        if(statusChanged != null){
            historyS.createHistory(child, "memberStatus", statusChanged, newStatus.name(), "자식계정 상태 변경");
        }

        MemberAuthority childAuth = memberAuthR.findByMember(child).getFirst();

        Authority beforeAuth = childAuth.getAuthority();
        Long authCode = manageDto.isBuyer() && manageDto.isSeller() ? 4L : manageDto.isSeller() ? 3L : 2L;
        if(!manageDto.isSeller() && !manageDto.isBuyer()) authCode = 1L;
        Authority newAuthority = authR.findById(authCode).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 권한 요청"));
        if(!beforeAuth.equals(newAuthority)){
            childAuth.setAuthority(newAuthority);
            memberAuthR.save(childAuth);
            historyS.createHistory(child, "authority", authToDisplayName(beforeAuth.getAuthorityName()), authToDisplayName(newAuthority.getAuthorityName()), "자식계정 권한 변경");
        }


        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("자식계정 상태/권한 변경 완료했습니다.").build());
    }

    private String authToDisplayName(String authorityName){
        String displayName = authorityName;
        switch (authorityName){
            case "VIEWER":
                displayName = "권한 없음";
                break;
            case "BUYER":
                displayName = "구매자";
                break;
            case "SELLER":
                displayName = "판매자";
                break;
            case "FULL_RIGHT":
                displayName = "구매자+판매자";
                break;
            default: displayName = "권한 없음";
        }
        return displayName;
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> deleteChild(Long id, String childEmail){

        Member member = memberR.findById(id).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 계정의 요청입니다."));
        if(member.getParentsEmail() != null) throw new AccessDeniedException("잘못 된 접근입니다");

        Member child = memberR.findByEmail(childEmail).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 자식 계정입니다."));
        MemberStatus beforeStatus = child.getStatus();
        child.setStatus(MemberStatus.DORMANT);
        memberR.save(child);

        MemberAuthority childAuth = memberAuthR.findByMember(child).getFirst();
        Authority beforeAuth = childAuth.getAuthority();
        Authority newAuthority = authR.findById(1L).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 권한 요청"));
        childAuth.setAuthority(newAuthority);

        memberAuthR.save(childAuth);

        // 변경 이력 저장
        // 상태 값 변경 -> 소프트 삭제
        historyS.createHistory(child, "memberStatus", beforeStatus.name(), child.getStatus().name(), "자식계정 삭제");
        // 권한 변경 -> 방어
        historyS.createHistory(child, "authority", beforeAuth.getAuthorityName(), newAuthority.getAuthorityName(), "자식계정 삭제");

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("자식계정을 삭제했습니다.").build());
    }


    public MemberResponseDto mappingFromMember(Member member){
        return MemberResponseDto.builder()
                .email(member.getEmail())
                .name(member.getName())
                .bizNo(member.getBizNo())
                .bizName(member.getBizName())
                .bizCeo(member.getBizCeo())
                .bizSector(member.getBizSector())
                .bizAddress(member.getBizAddress())
                .bizTel(member.getBizTel())
                .managerName(member.getManagerName())
                .managerPhone(member.getManagerPhone())
                .status(member.getStatus())
                .buyerGrade(member.getBuyerGrade())
                .sellerGrade(member.getSellerGrade())
                .parentsEmail(member.getParentsEmail())
                .build();
    }











}
