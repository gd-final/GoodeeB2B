package com.goodee.b2b.member;

import com.goodee.b2b.utils.ApiResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MemberHistoryService {

    private final MemberHistoryRepository historyR;
    private final MemberRepository memberR;

    public ResponseEntity<ApiResponseDto> getHistory(Long memberId, int page, int size){
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));

        Page<MemberHistoryResponseDto> histories = historyR.findAllByTargetId(memberId, pageable)
                .map(this::mappingFromMemberHistory);

        return ResponseEntity.ok(
                ApiResponseDto.builder()
                        .success(true)
                        .message("이력 조회 성공")
                        .data(histories)
                        .build()
        );
    }

    public ResponseEntity<ApiResponseDto> getHistories(List<Member> members){
        List<MemberHistoryResponseDto> histories = historyR.findByTargetInOrderByIdDesc(members).stream()
                .map(history -> mappingFromMemberHistory(history))
                .toList();

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("멤버 기록 조회 성공").data(histories).build());
    }

    public ResponseEntity<ApiResponseDto> createHistory(Member member, MemberHistoryRequestDto requestDto){
        MemberHistory history = MemberHistory.builder()
                .target(member)
                .targetColumn(requestDto.getTargetColumn())
                .beforeValue(requestDto.getBeforeValue())
                .afterValue(requestDto.getAfterValue())
                .propose(requestDto.getPropose())
                .description(requestDto.getDescription())
                .build();
        historyR.save(history);

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("계정 변경 이력 작성 성공").build());
    }



    public ResponseEntity<ApiResponseDto> createHistory(Member member, String column, String before, String after, String description){
        MemberHistoryRequestDto HistoryDto = MemberHistoryRequestDto.builder()
                .targetColumn(column)
                .beforeValue(before)
                .afterValue(after)
                .description(description)
                .build();

        return createHistory(member, HistoryDto);
    }

    public MemberHistoryResponseDto mappingFromMemberHistory(MemberHistory history){
        return MemberHistoryResponseDto.builder()
                .memberEmail(history.getTarget().getEmail())
                .target(history.getTargetColumn())
                .beforeValue(history.getBeforeValue())
                .afterValue(history.getAfterValue())
                .propose(history.getPropose().name())
                .description(history.getDescription())
                .created(history.getCreated())
                .build();
    }

}
