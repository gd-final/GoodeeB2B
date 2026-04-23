package com.goodee.b2b.utils.exception;

import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.utils.exception.exs.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(annotations = RestController.class)
@Slf4j
public class RestControllerExceptionHandler {

    // 엔티티 없을 때(404)
    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ApiResponseDto> handleNotFound(EntityNotFoundException e) {
        return ResponseEntity.status(404).body(buildResponse(e));
    }

    // 권한이 없거나 로직상 금지된 경우 (403)
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponseDto> handleAccessDenied(AccessDeniedException e) {
        return ResponseEntity.status(403).body(buildResponse(e));
    }

    // 중복 결과 잡을 때(409)
    @ExceptionHandler(DuplicatedException.class)
    public ResponseEntity<ApiResponseDto> handleDuplicatedException(DuplicatedException e) {
        return ResponseEntity.status(409).body(buildResponse(e));
    }

    // 숫자가 아닌 형식이 들어왔을 때 (400 Bad Request)
    @ExceptionHandler(NumberFormatException.class)
    public ResponseEntity<ApiResponseDto> handleNumberFormat(NumberFormatException e) {
        return ResponseEntity.badRequest().body(
                ApiResponseDto.builder().success(false).message("유효하지 않은 형식입니다. 숫자만 입력해주세요.").build()
        );
    }

    // 암호화, 복호화 처리 중 오류
    @ExceptionHandler(EncryptException.class)
    public ResponseEntity<ApiResponseDto> handleEncryptException(EncryptException e){
        return ResponseEntity.badRequest().body(buildResponse(e));
    }

    // Quartz 스케줄러 관련 오류
    @ExceptionHandler(ScheduleException.class)
    public ResponseEntity<ApiResponseDto> handleScheduleException(ScheduleException e){
        return ResponseEntity.badRequest().body(buildResponse(e));
    }

    // 상품 없음 - 404
    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<ApiResponseDto> handleProductNotFoundException(ProductNotFoundException e) {
        return ResponseEntity.status(404).body(buildResponse(e));
    }

    // 상품 비즈니스 예외
    @ExceptionHandler(ProductException.class)
    public ResponseEntity<ApiResponseDto> handleProductException(ProductException e) {
        return ResponseEntity.badRequest().body(buildResponse(e));
    }

    // 그 외 일반적인 비즈니스 에러 (400)
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponseDto> handleBusinessException(BusinessException e) {
        return ResponseEntity.badRequest().body(buildResponse(e));
    }

    // 예상치 못한 모든 에러 처리 (500 Internal Server Error)
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponseDto> handleAll(Exception e) {
        log.error("Unexpected Error: ", e);
        return ResponseEntity.status(500).body(
                ApiResponseDto.builder().success(false).message("서버 내부 오류가 발생했습니다.").build()
        );
    }


    // 공통 응답 객체 생성 메서드
    private ApiResponseDto buildResponse(Exception e) {
        return ApiResponseDto.builder()
                .success(false)
                .message(e.getMessage())
                .build();
    }
}


