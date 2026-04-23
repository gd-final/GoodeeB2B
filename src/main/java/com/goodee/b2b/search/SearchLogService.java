package com.goodee.b2b.search;


import com.goodee.b2b.product.ProductStatus;
import com.goodee.b2b.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class SearchLogService {

    private static final DateTimeFormatter DATE_KEY_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;

    private static final String DAILY_KEY_PREFIX = "search:stat:";
    private static final String COUNT_KEY_SUFFIX = ":count";
    private static final String ZERO_KEY_SUFFIX = ":zero";
    private static final String LABEL_KEY_SUFFIX = ":label";
    private static final String PREV_RANK_KEY = "search:popular:prev";
    private static final String PREV_LABEL_KEY = "search:popular:prev:label";
    private static final String PREV_RANK_TEMP_KEY = "search:popular:prev:tmp";
    private static final String PREV_LABEL_TEMP_KEY = "search:popular:prev:label:tmp";

    private final StringRedisTemplate redisTemplate;
    private final SearchLogRepository searchLogRepository;
    private final SearchKeywordNormalizer searchKeywordNormalizer;
    private final ProductRepository productRepository;


    public void recordProductSearch(String rawKeyword, long totalElements) {
        try {
            recordProductSearchToRedis(rawKeyword, totalElements);
        } catch (DataAccessException e) {
            log.warn("Redis unavailable. skip search log recording.", e);
        }
    }


    private void recordProductSearchToRedis(String rawKeyword, long totalElements) {
        String keywordNormalized = searchKeywordNormalizer.normalize(rawKeyword);
        String displayKeyword = searchKeywordNormalizer.toDisplayKeyword(rawKeyword);
        if (keywordNormalized == null || displayKeyword == null) {
            return;
        }

        LocalDate today = LocalDate.now();
        redisTemplate.opsForZSet().incrementScore(getDailyCountKey(today), keywordNormalized, 1D);
        redisTemplate.opsForHash().putIfAbsent(getDailyLabelKey(today), keywordNormalized, displayKeyword);

        // 검색 결과 요소가 없으면 zero_result_count 증가시키기
        if (totalElements <= 0) {
            redisTemplate.opsForHash().increment(getDailyZeroKey(today), keywordNormalized, 1L);
        }
    }

    public List<PopularSearchItem> getRealtimePopular() {
        try {
            return getRealtimePopularFromRedis();
        } catch (DataAccessException e) {
            log.warn("Redis unavailable. fallback realtime popular keywords to empty list.", e);
            return List.of();
        }
    }

    private List<PopularSearchItem> getRealtimePopularFromRedis() {
        int safeLimit = 10;
        LocalDate today = LocalDate.now();

        Map<Object, Object> prevRanks  = redisTemplate.opsForHash().entries(PREV_RANK_KEY);
        Map<Object, Object> labels     = redisTemplate.opsForHash().entries(getDailyLabelKey(today));
        Map<Object, Object> zeroCounts = redisTemplate.opsForHash().entries(getDailyZeroKey(today));

        List<PopularSearchItem> items = new ArrayList<>();
        int currentRank = 1;
        int offset = 0;
        int batchSize = 100;

        while (items.size() < safeLimit) {
            Set<ZSetOperations.TypedTuple<String>> tuples =
                    redisTemplate.opsForZSet().reverseRangeByScoreWithScores(
                            getDailyCountKey(today),
                            3,
                            Double.MAX_VALUE,
                            offset,    // offset + batchSize
                            batchSize
                    );

            // Redis에 필터링 결과 더이상 없으면 종료
            if (tuples == null || tuples.isEmpty()) break;

            for (ZSetOperations.TypedTuple<String> tuple : tuples) {
                if (items.size() >= safeLimit) break;

                String keywordNormalized = tuple.getValue();
                if (keywordNormalized == null || keywordNormalized.isBlank()) continue;

                long searchCount = tuple.getScore() == null ? 0L : Math.round(tuple.getScore());
                long zeroCount   = parseLong(zeroCounts.get(keywordNormalized));
                double zeroRate  = (double) zeroCount / searchCount;

                if (zeroRate >= 0.8) continue;

                int previousRank = parseRank(prevRanks.get(keywordNormalized));
                String trend = "same";
                int diff = 0;
                if (previousRank <= 0) {
                    trend = "new";
                } else if (currentRank < previousRank) {
                    trend = "up";
                    diff = previousRank - currentRank;
                } else if (currentRank > previousRank) {
                    trend = "down";
                    diff = currentRank - previousRank;
                }

                String displayKeyword = String.valueOf(labels.getOrDefault(keywordNormalized, keywordNormalized));
                items.add(new PopularSearchItem(displayKeyword, trend, diff, searchCount));
                currentRank++;
            }

            offset += batchSize;
        }

        return items;
    }

    public void snapshotCurrentRanks() {
        try {
            snapshotCurrentRanksToRedis();
        } catch (DataAccessException e) {
            log.warn("Redis unavailable. skip realtime rank snapshot.", e);
        }
    }

    private void snapshotCurrentRanksToRedis() {
        int safeLimit = 10;
        LocalDate today = LocalDate.now();

        Map<Object, Object> zeroCounts = redisTemplate.opsForHash().entries(getDailyZeroKey(today));
        Map<Object, Object> labels     = redisTemplate.opsForHash().entries(getDailyLabelKey(today));

        redisTemplate.delete(List.of(PREV_RANK_TEMP_KEY, PREV_LABEL_TEMP_KEY));

        Map<String, String> rankSnapshot  = new LinkedHashMap<>();
        Map<String, String> labelSnapshot = new LinkedHashMap<>();

        int rank = 1;
        int offset = 0;
        int batchSize = 100;

        while (rankSnapshot.size() < safeLimit) {
            Set<ZSetOperations.TypedTuple<String>> tuples =
                    redisTemplate.opsForZSet().reverseRangeByScoreWithScores(
                            getDailyCountKey(today),
                            3,
                            Double.MAX_VALUE,
                            offset,
                            batchSize
                    );

            if (tuples == null || tuples.isEmpty()) break;

            for (ZSetOperations.TypedTuple<String> tuple : tuples) {
                if (rankSnapshot.size() >= safeLimit) break;

                String keywordNormalized = tuple.getValue();
                if (keywordNormalized == null || keywordNormalized.isBlank()) continue;

                long searchCount = tuple.getScore() == null ? 0L : Math.round(tuple.getScore());
                long zeroCount   = parseLong(zeroCounts.get(keywordNormalized));
                double zeroRate  = (double) zeroCount / searchCount;

                if (zeroRate >= 0.8) continue;

                rankSnapshot.put(keywordNormalized, String.valueOf(rank));
                labelSnapshot.put(keywordNormalized,
                        String.valueOf(labels.getOrDefault(keywordNormalized, keywordNormalized)));
                rank++;
            }

            offset += batchSize;
        }

        if (!rankSnapshot.isEmpty()) {
            redisTemplate.opsForHash().putAll(PREV_RANK_TEMP_KEY, rankSnapshot);
            redisTemplate.opsForHash().putAll(PREV_LABEL_TEMP_KEY, labelSnapshot);
            redisTemplate.rename(PREV_RANK_TEMP_KEY, PREV_RANK_KEY);
            redisTemplate.rename(PREV_LABEL_TEMP_KEY, PREV_LABEL_KEY);
        }
    }

    public void flushDailySearchLogs(LocalDate searchDate) {
        try {
            flushDailySearchLogsFromRedis(searchDate);
        } catch (DataAccessException e) {
            log.warn("Redis unavailable. skip daily search log flush. date={}", searchDate, e);
        }
    }

    private void flushDailySearchLogsFromRedis(LocalDate searchDate) {
        Set<ZSetOperations.TypedTuple<String>> tuples =
                redisTemplate.opsForZSet().reverseRangeWithScores(getDailyCountKey(searchDate), 0, -1);
        if (tuples == null || tuples.isEmpty()) {
            return;
        }

        Map<Object, Object> zeroCounts = redisTemplate.opsForHash().entries(getDailyZeroKey(searchDate));
        Map<Object, Object> labels = redisTemplate.opsForHash().entries(getDailyLabelKey(searchDate));

        List<SearchLog> saveTargets = new ArrayList<>();
        for (ZSetOperations.TypedTuple<String> tuple : tuples) {
            String keywordNormalized = tuple.getValue();
            if (keywordNormalized == null || keywordNormalized.isBlank()) {
                continue;
            }

            saveTargets.add(
                    SearchLog.builder()
                            .searchDate(searchDate)
                            .keywordNormalized(keywordNormalized)
                            .displayKeyword(String.valueOf(labels.getOrDefault(keywordNormalized, keywordNormalized)))
                            .searchCount(tuple.getScore() == null ? 0L : Math.round(tuple.getScore()))
                            .zeroResultCount(parseLong(zeroCounts.get(keywordNormalized)))
                            .build()
            );
        }

        if (!saveTargets.isEmpty()) {
            searchLogRepository.bulkInsert(saveTargets);
        }
    }

    public void refreshWeeklyPopularKeywords() {
        try {
            refreshWeeklyPopularKeywordsToRedis();
        } catch (DataAccessException e) {
            log.warn("Redis unavailable. skip weekly popular keywords cache refresh.", e);
        }
    }

    // DB에서 주간 인기 검색어 50개 조회 -> 판매중 상품명 존재하는 것만 10개로 채우기
    private void refreshWeeklyPopularKeywordsToRedis() {
        LocalDate today = LocalDate.now();
        // 이번 주 월요일
        LocalDate thisWeekMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        // 직전 주 월요일 ~ 일요일
        LocalDate startDate = thisWeekMonday.minusWeeks(1);
        LocalDate endDate = thisWeekMonday.minusDays(1);

        List<WeeklyPopularSearchDto> weeklyTopKeywords =
                searchLogRepository.findWeeklyPopularKeywords(
                        startDate,
                        endDate,
                        PageRequest.of(0, 50)
                );
        List<WeeklyPopularSearchDto> finalTopKeywords = new ArrayList<>();

        for (WeeklyPopularSearchDto weeklyTopKeyword : weeklyTopKeywords) {
            boolean exists = productRepository.existsByNameContainingIgnoreCaseAndProductStatus(
                    weeklyTopKeyword.getKeywordNormalized(),
                    ProductStatus.SALE
            );
            if (!exists) continue;
            finalTopKeywords.add(weeklyTopKeyword);
            if (finalTopKeywords.size() == 10) {
                break;
            }
        }

        saveWeeklyPopularKeywordsToRedis(finalTopKeywords, startDate, endDate);
    }

    // Redis에 판매중 상품 검색되는 주간 인기 검색어 저장
    private void saveWeeklyPopularKeywordsToRedis(
            List<WeeklyPopularSearchDto> weeklyTopKeywords,
            LocalDate startDate,
            LocalDate endDate) {
        String listKey = "search:weekly:current";
        String metaKey = "search:weekly:meta";

        redisTemplate.delete(listKey);
        redisTemplate.delete(metaKey);

        for (WeeklyPopularSearchDto item : weeklyTopKeywords) {
            String value = item.getDisplayKeyword();
            if (value == null || value.isBlank()) {
                value = item.getKeywordNormalized();
            }

            redisTemplate.opsForList().rightPush(listKey, value);
        }

        redisTemplate.opsForHash().put(metaKey, "startDate", startDate.toString());
        redisTemplate.opsForHash().put(metaKey, "endDate", endDate.toString());
    }

    // 주간 인기 검색어 Redis에서 조회
    public List<String> getWeeklyPopularKeywords() {
        try {
            List<String> keywords = redisTemplate.opsForList().range("search:weekly:current", 0, -1);

            if (keywords == null || keywords.isEmpty()) {
                refreshWeeklyPopularKeywords();
                keywords = redisTemplate.opsForList().range("search:weekly:current", 0, -1);
            }

            return keywords == null ? List.of() : keywords;
        } catch (DataAccessException e) {
            log.warn("Redis unavailable. fallback weekly popular keywords to empty list.", e);
            return List.of();
        }
    }



    private String getDailyCountKey(LocalDate date) {
        return DAILY_KEY_PREFIX + date.format(DATE_KEY_FORMAT) + COUNT_KEY_SUFFIX;
    }

    private String getDailyZeroKey(LocalDate date) {
        return DAILY_KEY_PREFIX + date.format(DATE_KEY_FORMAT) + ZERO_KEY_SUFFIX;
    }

    private String getDailyLabelKey(LocalDate date) {
        return DAILY_KEY_PREFIX + date.format(DATE_KEY_FORMAT) + LABEL_KEY_SUFFIX;
    }

    private int parseRank(Object value) {
        if (value == null) {
            return -1;
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException e) {
            log.debug("Invalid previous rank value: {}", value);
            return -1;
        }
    }

    private long parseLong(Object value) {
        if (value == null) {
            return 0L;
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException e) {
            log.debug("Invalid long value: {}", value);
            return 0L;
        }
    }

    public record PopularSearchItem(
            String keyword,
            String trend,
            int count,
            long searchCount
    ) {
    }
}
