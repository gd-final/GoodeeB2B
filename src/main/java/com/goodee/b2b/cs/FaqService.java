package com.goodee.b2b.cs;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class FaqService {
    private final FaqRepository faqRepository;

    // faq 목록
    public Page<FaqListDto> findFaqList(String tag, String searchType, String keyword, Pageable pageable) {
        return faqRepository.findFaq(tag, searchType, keyword, pageable)
                .map(n -> FaqListDto.builder()
                        .faqId(n.getFaqId())
                        .tag(n.getTag())
                        .question(n.getQuestion())
                        .description(n.getDescription())
                        .build());

    }

    // faq 상세보기(어드민)
    public FaqListDto findById(Long id) {
        return faqRepository.findById(id)
                .filter(n -> !Boolean.TRUE.equals(n.getIsDeleted()))
                .map(n -> FaqListDto.builder()
                        .faqId(n.getFaqId())
                        .tag(n.getTag())
                        .question(n.getQuestion())
                        .description(n.getDescription())
                        .build()).orElse(null);
    }

    // faq 수정
    public void update(FaqListDto dto) {

        Faq faq = faqRepository.findById(dto.getFaqId())
                .orElseThrow(() -> new RuntimeException("없음"));

        faq.setTag(dto.getTag());
        faq.setQuestion(dto.getQuestion());
        faq.setDescription(dto.getDescription());

        faqRepository.save(faq);
    }


    public void delete(Long id) {
        Faq faq = faqRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("faq 없음"));

        faq.setIsDeleted(true);

        faqRepository.save(faq);
    }

    public void writeFaq(FaqDto dto, Long id) {
        Faq faq = Faq.builder()
                .memberId(id)
                .tag(dto.getTag())
                .question(dto.getQuestion())
                .description(dto.getDescription())
                .build();
        faqRepository.save(faq);
    }
}
