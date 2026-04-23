package com.goodee.b2b.delivery.dto;

import com.goodee.b2b.delivery.enums.DeliveryItemStatus;
import com.goodee.b2b.delivery.enums.DeliveryStatus;
import com.goodee.b2b.delivery.enums.DeliveryType;
import com.goodee.b2b.delivery.entity.Delivery;
import com.goodee.b2b.delivery.entity.DeliveryHistory;
import com.goodee.b2b.delivery.entity.DeliveryItem;
import com.goodee.b2b.estimate.EstimateItem;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Getter
@Builder
public class DeliveryStatusDto {
    private Long deliveryId;
    private Long ordermentId;
    private Integer seq;
    private DeliveryType deliveryType;
    private String trackingNumber;
    private String carrier;
    private DeliveryStatus statusCode;
    private String receiverName;
    private String receiverZipcode;
    private String receiveAddress;
    private String deliveryMemo;
    private String senderName;
    private String sendAddress;
    private LocalDateTime confirmedAt;
    private LocalDateTime created;
    private Integer finalTotalPrice;
    private List<HistoryDto> histories;
    private List<ItemDto> items;

    @Getter
    @Builder
    public static class HistoryDto {
        private DeliveryStatus statusCode;
        private String location;
        private String failReason;
        private LocalDateTime created;

        public static HistoryDto from(DeliveryHistory history) {
            return HistoryDto.builder()
                    .statusCode(history.getStatusCode())
                    .location(history.getLocation())
                    .failReason(history.getFailReason())
                    .created(history.getCreated() != null
                            ? history.getCreated().toLocalDateTime() : null)
                    .build();
        }
    }

    @Getter
    @Builder
    public static class ItemDto {
        private Long deliveryItemId;
        private Long estimateItemId;
        private Integer quantity;
        private DeliveryItemStatus deliveryItemStatus;
        private Boolean isPartial;
        private String productName;
        private String productDisplayName;
        private String snapshotOption;
        private String formattedOption;

        public static ItemDto from(DeliveryItem item, EstimateItem estimateItem) {
            String snapshot = estimateItem != null ? estimateItem.getSnapshotOption() : null;

            return ItemDto.builder()
                    .deliveryItemId(item.getId())
                    .estimateItemId(item.getEstimateItemId())
                    .quantity(item.getQuantity())
                    .deliveryItemStatus(item.getDeliveryItemStatus())
                    .isPartial(item.getIsPartial())
                    .productName(estimateItem != null ? estimateItem.getProductName() : null)
                    .productDisplayName(estimateItem != null ? estimateItem.getProductDisplayName() : null)
                    .snapshotOption(snapshot)
                    .formattedOption(parseOption(snapshot))
                    .build();
        }

        private static String parseOption(String snapshot) {
            if (snapshot == null || snapshot.isBlank()) return null;
            try {
                com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                com.fasterxml.jackson.databind.JsonNode node = mapper.readTree(snapshot);

                com.fasterxml.jackson.databind.JsonNode arr = node.isTextual()
                        ? mapper.readTree(node.asText())
                        : node;

                if (!arr.isArray()) return null;
                StringBuilder sb = new StringBuilder();
                for (com.fasterxml.jackson.databind.JsonNode item : arr) {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(item.get("optionGroupName").asText())
                            .append(": ")
                            .append(item.get("optionValueName").asText());
                }
                return sb.toString();
            } catch (Exception e) {
                return null;
            }
        }
    }

    public static DeliveryStatusDto from(Delivery delivery,
                                         List<DeliveryHistory> histories,
                                         Map<Long, EstimateItem> estimateItemMap,
                                         Integer finalTotalPrice) {
        return DeliveryStatusDto.builder()
                .deliveryId(delivery.getId())
                .ordermentId(delivery.getOrdermentId())
                .seq(delivery.getSeq())
                .deliveryType(delivery.getDeliveryType())
                .trackingNumber(delivery.getTrackingNumber())
                .carrier(delivery.getCarrier())
                .statusCode(delivery.getStatusCode())
                .receiverName(delivery.getReceiverName())
                .receiverZipcode(delivery.getReceiverZipcode())
                .receiveAddress(delivery.getReceiveAddress())
                .deliveryMemo(delivery.getDeliveryMemo())
                .senderName(delivery.getSenderName())
                .sendAddress(delivery.getSendAddress())
                .confirmedAt(delivery.getConfirmedAt() != null
                        ? delivery.getConfirmedAt().toLocalDateTime() : null)
                .created(delivery.getCreated() != null
                        ? delivery.getCreated().toLocalDateTime() : null)
                .finalTotalPrice(finalTotalPrice)
                .histories(histories.stream()
                        .map(HistoryDto::from)
                        .toList())
                .items(delivery.getItems().stream()
                        .map(item -> ItemDto.from(item, estimateItemMap.get(item.getEstimateItemId())))
                        .toList())
                .build();
    }
}