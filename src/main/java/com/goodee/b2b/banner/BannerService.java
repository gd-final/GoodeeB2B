package com.goodee.b2b.banner;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.utils.exception.BusinessException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class BannerService {

    private final BannerRepository bannerRepository;
    private final MemberRepository memberRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String ACTIVE_BANNER_CACHE_KEY = "banner:active:index";

    // 배너 전체 조회, 상태값별
    public List<BannerResponseDto> getBanners(String state) {
        List<Banner> banners;
        if (state == null || state.equals("ALL")) {
            banners = bannerRepository.findAllByOrderByUpdatedDesc();
        } else {
            BannerState bannerState = BannerState.valueOf(state);

            if (bannerState == BannerState.ACTIVE) {
                banners = bannerRepository.findAllByStateOrderBySortNoAsc(BannerState.ACTIVE);
            } else {
                banners = bannerRepository.findAllByStateOrderByUpdatedDesc(bannerState);
            }
        }

        return banners.stream()
                .map(this::mapToBannerResponseDto)
                .toList();
    }

    // 배너 상세조회
    public BannerResponseDto getBanner(Long bannerId) {
        Banner banner = bannerRepository.findById(bannerId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 배너입니다."));

        return mapToBannerResponseDto(banner);
    }


    // 배너순서페이지 활성화 조회
    public List<BannerOrderResponseDto> getBannersByActive() {
        List<Banner> banners = bannerRepository.findAllByStateOrderBySortNoAsc(BannerState.ACTIVE);

        return banners.stream()
                .map(this::mapToBannerOrderResponseDto)
                .toList();
    }

    // 배너 삭제페이지 NotActive 조회
    public List<BannerDeleteListResponseDto> getBannersByNotActive() {
        List<BannerState> states = List.of(BannerState.STOPPED, BannerState.EXPIRED);
        List<Banner> banners = bannerRepository.findAllByStateInOrderByUpdatedDesc(states);

        return banners.stream()
                .map(this::mapToBannerDeleteListResponseDto)
                .toList();
    }



    // 배너 등록
    public ApiResponseDto createBanner(Long memberId, BannerCreateRequestDto request) {
        Member member = memberRepository.findById(memberId).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 관리자입니다."));
        bannerRepository.save(Banner.builder()
                .member(member)
                .title(request.getTitle())
                .mainImg(request.getMainImg())
                .linkUrl(request.getLinkUrl())
                .startAt(request.getStartAt())
                .endAt(request.getEndAt())
                .description(request.getDescription())
                .sortNo(0)
                .state(BannerState.PENDING)
                .build());

        return ApiResponseDto.builder()
                .success(true)
                .message("배너가 성공적으로 생성되었습니다.")
                .build();
    }

    // 배너 삭제
    public ApiResponseDto deleteBanner(Long bannerId) {
        Banner banner =  bannerRepository.findById(bannerId).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 배너입니다."));
        if (banner.getState().equals(BannerState.ACTIVE) || banner.getState().equals(BannerState.PENDING)) {

            return ApiResponseDto.builder()
                    .success(false)
                    .message("중지,만료 상태만 삭제 가능합니다. 먼저 배너를 중지해주세요.")
                    .build();
        }
        bannerRepository.delete(banner);

        return ApiResponseDto.builder()
                .success(true)
                .message("배너가 성공적으로 삭제되었습니다.")
                .build();
    }

    public ApiResponseDto deleteBanners(List<Long> bannerIds) {
        if (bannerIds == null || bannerIds.isEmpty()) {
            throw new EntityNotFoundException("삭제할 배너가 없습니다.");
        }
        List<Banner> banners =  bannerRepository.findAllByIdIn(bannerIds);
        if (banners.size() != bannerIds.size()) {
            throw new EntityNotFoundException("존재하지 않는 배너가 포함되어 있습니다.");
        }
        // ACTIVE인지 확인
        boolean hasActiveBanner = banners.stream()
                .anyMatch(banner -> banner.getState() == BannerState.ACTIVE || banner.getState() == BannerState.PENDING);
        if (hasActiveBanner) {
            return ApiResponseDto.builder()
                    .success(false)
                    .message("활성화된 배너는 삭제할 수 없습니다. 먼저 배너를 중지해주세요.")
                    .build();
        }
        bannerRepository.deleteAll(banners);

        return ApiResponseDto.builder()
                .success(true)
                .message("배너가 성공적으로 삭제되었습니다.")
                .build();
    }
    // 배너 순서 수정
    public ApiResponseDto updateBannerOrder(BannerOrderRequestDto request) {
        List<Long> bannerIds = request.getBannerIds();

        if (bannerIds == null || bannerIds.isEmpty()) {
            throw new EntityNotFoundException("순서 변경 대상이 없습니다.");
        }

        if (bannerIds.size() != new HashSet<>(bannerIds).size()) {
            throw new EntityNotFoundException("중복된 배너가 포함되어 있습니다.");
        }

        List<Banner> banners = bannerRepository.findAllByIdInAndState(bannerIds, BannerState.ACTIVE);

        if (banners.size() != bannerIds.size()) {
            throw new BusinessException("활성 배너만 순서 변경할 수 있습니다.");
        }

        Map<Long, Banner> bannerMap = banners.stream()
                .collect(Collectors.toMap(Banner::getId, Function.identity()));

        for (int i = 0; i < bannerIds.size(); i++) {
            Banner banner = bannerMap.get(bannerIds.get(i));
            if (banner == null) {
                throw new BusinessException("잘못된 배너 요청입니다.");
            }
            banner.setSortNo(i + 1);
        }

        refreshActiveBannerCache();

        return ApiResponseDto.builder()
                .success(true)
                .message("배너 순서가 성공적으로 변경되었습니다.")
                .build();
    }

    // 배너 수정
    public ApiResponseDto updateBanner(Long bannerId, BannerUpdateRequestDto request) {
        Banner banner = bannerRepository.findById(bannerId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 배너입니다."));

        BannerState oldState = banner.getState();
        BannerState newState = BannerState.valueOf(request.getState());

        if (oldState != BannerState.ACTIVE && newState == BannerState.ACTIVE) {
            throw new BusinessException("기본 수정에서는 노출중 상태로 변경할 수 없습니다.");
        }

        if (oldState == BannerState.ACTIVE && newState != BannerState.ACTIVE) {
            int currentSortNo = banner.getSortNo();
            bannerRepository.decreaseSortNoGreaterThan(BannerState.ACTIVE, currentSortNo);
            banner.setSortNo(0);
        }


        banner.setState(newState);
        banner.setTitle(request.getTitle());
        banner.setMainImg(request.getMainImg());
        banner.setLinkUrl(request.getLinkUrl());
        banner.setStartAt(request.getStartAt());
        banner.setEndAt(request.getEndAt());
        banner.setDescription(request.getDescription());
        bannerRepository.save(banner);

        return ApiResponseDto.builder()
                .success(true)
                .message("배너 상태가 성공적으로 업데이트되었습니다.")
                .build();
    }

    // 배너 긴급 수정
    public ApiResponseDto urgentUpdateBanner(Long bannerId, BannerUrgentUpdateRequestDto request) {
        Banner banner = bannerRepository.findById(bannerId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 배너입니다."));

        BannerState oldState = banner.getState();
        BannerState newState = BannerState.valueOf(request.getState());

        if (oldState != BannerState.ACTIVE && newState == BannerState.ACTIVE) {
            int maxNo = bannerRepository.findMaxSortNoByState(BannerState.ACTIVE);
            banner.setSortNo(maxNo + 1);
        } else if (oldState == BannerState.ACTIVE && newState != BannerState.ACTIVE) {
            int currentSortNo = banner.getSortNo();
            bannerRepository.decreaseSortNoGreaterThan(BannerState.ACTIVE, currentSortNo);
            banner.setSortNo(0);
        }

        banner.setState(newState);
        banner.setTitle(request.getTitle());
        banner.setMainImg(request.getMainImg());
        banner.setLinkUrl(request.getLinkUrl());
        banner.setStartAt(request.getStartAt());
        banner.setEndAt(request.getEndAt());
        banner.setDescription(request.getDescription());
        bannerRepository.save(banner);
        //Redis 재호출
        refreshActiveBannerCache();

        return ApiResponseDto.builder()
                .success(true)
                .message("배너 상태가 성공적으로 업데이트되었습니다.")
                .build();
    }

    // 스케줄러 대기 -> 노출중 순번은 가장 마지막
    public void activatePendingBanners() {
        LocalDate today = LocalDate.now();

        List<Banner> banners = bannerRepository
                .findAllByStateAndStartAtLessThanEqualOrderByStartAtAsc(BannerState.PENDING, today);

        if (banners.isEmpty()) {
            return;
        }

        int nextSortNo = bannerRepository.findMaxSortNoByState(BannerState.ACTIVE);

        for (Banner banner : banners) {
            banner.setState(BannerState.ACTIVE);
            banner.setSortNo(++nextSortNo);
        }
    }

    // 노출중 -> 만료일 만료상태로 변경 해당 sortNo 전부 -1하기
    public void expireActiveBanners() {
        LocalDate today = LocalDate.now();

        List<Banner> banners = bannerRepository
                .findAllByStateAndEndAtLessThanOrderBySortNoAsc(BannerState.ACTIVE, today);

        for (Banner banner : banners) {
            int currentSortNo = banner.getSortNo();

            bannerRepository.decreaseSortNoGreaterThan(BannerState.ACTIVE, currentSortNo);
            banner.setState(BannerState.EXPIRED);
            banner.setSortNo(0);
        }
    }

    // Redis 활성화배너 메인페이지 리스트용
    public List<BannerActiveResponseDto> getActiveBanners() {
        return bannerRepository.findAllByStateOrderBySortNoAsc(BannerState.ACTIVE)
                .stream()
                .map(this::mapToBannerActiveResponseDto)
                .toList();
    }

    // Redis
    public void refreshActiveBannerCache() {
        List<BannerActiveResponseDto> banners = getActiveBanners();

        try {
            String json = objectMapper.writeValueAsString(banners);
            redisTemplate.opsForValue().set(ACTIVE_BANNER_CACHE_KEY, json);
        } catch (DataAccessException e) {
            log.warn("Redis unavailable. skip active banner cache refresh.", e);
        } catch (JsonProcessingException e) {
            throw new BusinessException("배너 캐시 갱신에 실패했습니다.");
        }
    }

    public List<BannerActiveResponseDto> getCachedActiveBanners() {
        try {
            return getCachedActiveBannersFromRedis();
        } catch (DataAccessException e) {
            log.warn("Redis unavailable. fallback active banners to DB.", e);
            return getActiveBanners();
        }
    }


    private List<BannerActiveResponseDto> getCachedActiveBannersFromRedis() {
        String json = redisTemplate.opsForValue().get(ACTIVE_BANNER_CACHE_KEY);

        if (json == null || json.isBlank()) {
            return List.of();
        }

        try {
            return objectMapper.readValue(
                    json,
                    new TypeReference<List<BannerActiveResponseDto>>() {}
            );
        } catch (JsonProcessingException e) {
            throw new BusinessException("배너 캐시 조회에 실패했습니다.");
        }
    }



    private BannerActiveResponseDto mapToBannerActiveResponseDto(Banner banner) {
        return BannerActiveResponseDto.builder()
                .id(banner.getId())
                .title(banner.getTitle())
                .mainImg(banner.getMainImg())
                .linkUrl(banner.getLinkUrl())
                .sortNo(banner.getSortNo())
                .build();
    }


    private BannerResponseDto mapToBannerResponseDto(Banner banner) {
        return BannerResponseDto.builder()
                    .id(banner.getId())
                    .title(banner.getTitle())
                    .mainImg(banner.getMainImg())
                    .linkUrl(banner.getLinkUrl())
                    .startAt(banner.getStartAt())
                    .endAt(banner.getEndAt())
                    .state(banner.getState())
                    .sortNo(banner.getSortNo())
                    .description(banner.getDescription())
                    .created(banner.getCreated())
                    .updated(banner.getUpdated())
                    .build();

    }

    private BannerOrderResponseDto mapToBannerOrderResponseDto(Banner banner) {
        return BannerOrderResponseDto.builder()
                .id(banner.getId())
                .title(banner.getTitle())
                .startAt(banner.getStartAt())
                .endAt(banner.getEndAt())
                .state(banner.getState())
                .sortNo(banner.getSortNo())
                .build();
    }

    private BannerDeleteListResponseDto mapToBannerDeleteListResponseDto(Banner banner) {
        return BannerDeleteListResponseDto.builder()
                .id(banner.getId())
                .title(banner.getTitle())
                .startAt(banner.getStartAt())
                .endAt(banner.getEndAt())
                .state(banner.getState())
                .sortNo(banner.getSortNo())
                .build();
    }











}
