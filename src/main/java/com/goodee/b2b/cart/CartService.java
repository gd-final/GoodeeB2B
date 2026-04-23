package com.goodee.b2b.cart;

import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.product.ProductMapper;
import com.goodee.b2b.product.ProductStatus;
import com.goodee.b2b.product.dto.QuantityPriceTierDto;
import com.goodee.b2b.product.entity.OptionGroup;
import com.goodee.b2b.product.entity.Product;
import com.goodee.b2b.product.entity.ProductOption;
import com.goodee.b2b.product.repository.OptionGroupRepository;
import com.goodee.b2b.product.repository.ProductOptionRepository;
import com.goodee.b2b.product.repository.ProductRepository;
import com.goodee.b2b.utils.ApiResponseDto;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final ProductOptionRepository productOptionRepository;
    private final MemberRepository memberRepository;
    private final OptionGroupRepository optionGroupRepository;
    private final ProductMapper productMapper;

    /* ── 장바구니 담기 ── */
    public ApiResponseDto addToCart(Long memberId, CartAddRequestDto dto) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new EntityNotFoundException("회원 없음"));

        Product product = productRepository.findById(dto.getProductId())
                .orElseThrow(() -> new EntityNotFoundException("상품이 존재하지 않습니다."));
        if (!ProductStatus.SALE.equals(product.getProductStatus())) {
            return ApiResponseDto.builder()
                    .success(false)
                    .message("판매 종료된 상품입니다.")
                    .build();
        }

        ProductOption productOption = null;
        if (dto.getProductOptionId() != null) {
            productOption = productOptionRepository.findById(dto.getProductOptionId())
                    .orElseThrow(() -> new EntityNotFoundException("옵션이 존재하지 않습니다."));
        }

        Cart cart = cartRepository.findByMember_Id(memberId)
                .orElseGet(() -> cartRepository.save(Cart.builder().member(member).build()));

        boolean isDuplicate = (productOption != null)
                ? cartItemRepository.existsByCart_IdAndProduct_IdAndProductOption_Id(
                cart.getId(), product.getId(), productOption.getId())
                : cartItemRepository.existsByCart_IdAndProduct_IdAndProductOptionIsNull(
                cart.getId(), product.getId());

        if (isDuplicate) {
            return ApiResponseDto.builder()
                    .message("이미 담긴 상품입니다.")
                    .data(cartItemRepository.countDistinctProductByCart_Id(cart.getId()))
                    .success(false)
                    .build();
        }

        cartItemRepository.save(CartItem.builder()
                .cart(cart)
                .product(product)
                .productOption(productOption)
                .quantity(dto.getQuantity())
                .build());

        return ApiResponseDto.builder()
                .message("장바구니에 담았습니다.")
                .data(cartItemRepository.countDistinctProductByCart_Id(cart.getId()))
                .success(true)
                .build();
    }

    /* ── 장바구니 목록 조회 ── */
    @Transactional(readOnly = true)
    public List<CartProductGroupResponseDto> getCartItems(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new EntityNotFoundException("회원이 아닙니다."));

        Cart cart = cartRepository.findByMember_Id(memberId).orElse(null);
        if (cart == null) return List.of();

        int discountRate = member.getBuyerGrade() != null
                ? member.getBuyerGrade().getBenefit() : 0;

        List<CartItem> cartItems = cartItemRepository.findAllByCart_IdWithProduct(cart.getId());
        if (cartItems.isEmpty()) return List.of();

        Set<Long> optionProductIds = cartItems.stream()
                .map(CartItem::getProduct)
                .filter(p -> Boolean.TRUE.equals(p.getIsOption()))
                .map(Product::getId)
                .collect(Collectors.toSet());

        Map<Long, Map<Long, String>> optionValueLabelMapByProduct = optionProductIds.isEmpty()
                ? Collections.emptyMap()
                : buildOptionValueLabelMapByProduct(optionProductIds);

        Map<Long, List<CartItem>> groupedByProduct = cartItems.stream()
                .collect(Collectors.groupingBy(
                        item -> item.getProduct().getId(),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        List<CartProductGroupResponseDto> result = new ArrayList<>();

        for (List<CartItem> items : groupedByProduct.values()) {
            CartItem firstItem = items.get(0);
            Product product = firstItem.getProduct();

            int totalQuantity = items.stream()
                    .mapToInt(CartItem::getQuantity)
                    .sum();

            List<QuantityPriceTierDto> quantityPriceTiers =
                    productMapper.parseTiers(product.getQuantityPriceTier());

            int appliedPrice = resolveAppliedUnitPrice(product, quantityPriceTiers, totalQuantity);

            int finalPrice = (int) Math.round(
                    appliedPrice * (1 - discountRate / 100.0)
            );

            List<CartItemOptionRowDto> optionRows = items.stream()
                    .map(item -> toOptionRowDto(
                            item,
                            optionValueLabelMapByProduct.getOrDefault(product.getId(), Map.of())
                    ))
                    .toList();

            int optionSubtotalPrice = optionRows.stream()
                    .mapToInt(CartItemOptionRowDto::getRowSubtotalPrice)
                    .sum();

            int baseSubtotalPrice = finalPrice * totalQuantity;
            int saleTotalPrice = (appliedPrice * totalQuantity) - baseSubtotalPrice;

            int subtotalPrice = baseSubtotalPrice + optionSubtotalPrice;

            int totalPrice = (int) Math.round(subtotalPrice * 1.1);

            result.add(CartProductGroupResponseDto.builder()
                    .productId(product.getId())
                    .productName(product.getDisplayName())
                    .categoryName(product.getCategory() != null
                            ? product.getCategory().getCategoryName()
                            : null)
                    .mainImg(product.getMainImg())
                    .price(appliedPrice)
                    .discountRate(discountRate)
                    .finalPrice(finalPrice)
                    .moq(product.getMoq())
                    .subtotalPrice(subtotalPrice)
                    .totalPrice(totalPrice)
                    .saleTotalPrice(saleTotalPrice)
                    .baseSubtotalPrice(baseSubtotalPrice)
                    .quantityPriceTiers(quantityPriceTiers)
                    .totalQuantity(totalQuantity)
                    .items(optionRows)
                    .build());
        }

        return result;
    }

    /* 장바구니 선택 삭제 */
    public ApiResponseDto deleteCartItems(Long memberId, List<Long> cartItemIds) {
        List<Long> ids = cartItemIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (ids.isEmpty()) {
            return ApiResponseDto.builder()
                    .message("삭제할 상품이 없습니다.")
                    .success(false)
                    .build();
        }
        int deletedCount = cartItemRepository.deleteByCartItemIdsAndMember_Id(ids, memberId);

        if (deletedCount != ids.size()) {
            return ApiResponseDto.builder()
                    .message("일부 상품은 삭제되지 않았습니다.")
                    .success(false)
                    .build();
        }

        return ApiResponseDto.builder()
                .message("선택한 상품을 삭제했습니다.")
                .success(true)
                .data(deletedCount)
                .build();
    }

    // 장바구니 옵션별 수량 변경
    public void updateCartItems(Long memberId, Long cartItemId, Integer quantity) {

        cartItemRepository.updateQuantityByCartItem_IdAndMember_Id(memberId, cartItemId, quantity);
    }

    private CartItemOptionRowDto toOptionRowDto(CartItem item,
                                                Map<Long, String> optionValueLabelMap) {
        Long productOptionId = null;
        String optionLabel = null;
        int optionAddPrice = 0;

        if (item.getProductOption() != null) {
            ProductOption po = item.getProductOption();
            productOptionId = po.getId();
            optionAddPrice = po.getAddPrice() != null ? po.getAddPrice() : 0;
            optionLabel = buildOptionLabel(po.getOptionValueIds(), optionValueLabelMap);
        }

        int rowSubtotalPrice = optionAddPrice * item.getQuantity();

        return CartItemOptionRowDto.builder()
                .cartItemId(item.getId())
                .productOptionId(productOptionId)
                .optionLabel(optionLabel)
                .optionAddPrice(optionAddPrice)
                .quantity(item.getQuantity())
                .rowSubtotalPrice(rowSubtotalPrice)
                .build();
    }

    private Map<Long, Map<Long, String>> buildOptionValueLabelMapByProduct(Set<Long> productIds) {
        List<OptionGroup> optionGroups = optionGroupRepository
                .findByProduct_IdInAndIsAvailableTrueOrderByProduct_IdAscSortNoAsc(productIds);

        Map<Long, Map<Long, String>> result = new HashMap<>();

        for (OptionGroup group : optionGroups) {
            Long productId = group.getProduct().getId();
            Map<Long, String> valueMap = result.computeIfAbsent(productId, k -> new LinkedHashMap<>());

            if (group.getValues() == null || group.getValues().isEmpty()) continue;

            group.getValues().stream()
                    .filter(v -> Boolean.TRUE.equals(v.getIsAvailable()))
                    .sorted(Comparator.comparing(v -> v.getSortNo() != null ? v.getSortNo() : 0))
                    .forEach(v -> valueMap.put(v.getId(), v.getValue()));
        }

        return result;
    }

    private String buildOptionLabel(List<Long> optionValueIds,
                                    Map<Long, String> optionValueLabelMap) {
        if (optionValueIds == null || optionValueIds.isEmpty()) return "";

        return optionValueIds.stream()
                .map(optionValueLabelMap::get)
                .filter(Objects::nonNull)
                .filter(s -> !s.isBlank())
                .collect(Collectors.joining(" / "));
    }

    private boolean isMatchedTier(QuantityPriceTierDto tier, int totalQuantity) {
        if (tier.getMinQty() == null) return false;
        if (totalQuantity < tier.getMinQty()) return false;
        return tier.getMaxQty() == null || totalQuantity <= tier.getMaxQty();
    }

    private int resolveAppliedUnitPrice(Product product,
                                        List<QuantityPriceTierDto> tiers,
                                        int totalQuantity) {
        if (tiers == null || tiers.isEmpty()) {
            return product.getPrice() != null ? product.getPrice() : 0;
        }

        return tiers.stream()
                .sorted(Comparator.comparing(
                        t -> t.getMinQty() != null ? t.getMinQty() : 0
                ))
                .filter(t -> isMatchedTier(t, totalQuantity))
                .findFirst()
                .map(QuantityPriceTierDto::getUnitPrice)
                .orElse(product.getPrice() != null ? product.getPrice() : 0);
    }

    @Transactional(readOnly = true)
    public int getCartItemCount(Long memberId) {
        return cartRepository.findByMember_Id(memberId)
                .map(cart -> cartItemRepository.countDistinctProductByCart_Id(cart.getId()))
                .orElse(0);
    }


    // -현호 멤버 모달
    public MemberModalDto memberModalDto(Long memberId) {
        Member member = memberRepository.findById(memberId).orElseThrow(() -> new EntityNotFoundException("회원이 존재하지 않습니다.."));

        return MemberModalDto.builder()
                .bizName(member.getBizName())
                .name(member.getManagerName())
                .email(member.getEmail())
                .bizTel(member.getManagerPhone())
                .build();

    }




}