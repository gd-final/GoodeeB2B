package com.goodee.b2b.category;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class CategoryService {
    private final CategoryRepository categoryRepository;

    public List<CategoryResponseDto> getCategories() {
        return categoryRepository.findAll().stream()
                .filter(c -> c.getCategoryCode().length() == 2)
                .filter(Category::getIsUse)
                .sorted(Comparator.comparing(Category::getSortNo))
                .map(c -> CategoryResponseDto.builder()
                        .categoryCode(c.getCategoryCode())
                        .categoryName(c.getCategoryName())
                        .build())
                .toList();
    }

    // 전체 카테고리 반환
    public List<CategoryResponseDto> getAllCategories() {
        return categoryRepository.findAll().stream()
                .filter(Category::getIsUse)
                .sorted(Comparator.comparing(Category::getSortNo))
                .map(c -> CategoryResponseDto.builder()
                        .id(c.getId())
                        .categoryCode(c.getCategoryCode())
                        .categoryName(c.getCategoryName())
                        .build())
                .toList();
    }

}
