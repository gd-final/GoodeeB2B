package com.goodee.b2b.utils.exception;

import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import com.goodee.b2b.utils.exception.exs.ProductException;
import com.goodee.b2b.utils.exception.exs.ProductNotFoundException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice(annotations = Controller.class)
@Slf4j
public class ControllerExceptionHandler {

    // 상품 비즈니스 예외 (400)
    @ExceptionHandler(ProductException.class)
    public Object handleProductException(ProductException e,
                                         HttpServletRequest request,
                                         RedirectAttributes ra) {
        return respond(e.getMessage(), 400, request, ra);
    }

    // 상품 없음 (404)
    @ExceptionHandler(ProductNotFoundException.class)
    public Object handleProductNotFound(ProductNotFoundException e,
                                        HttpServletRequest request,
                                        RedirectAttributes ra) {
        return respond(e.getMessage(), 404, request, ra);
    }


    // ──────── 헬퍼 ────────

    private Object respond(String message, int status,
                           HttpServletRequest request,
                           RedirectAttributes ra) {
        log.warn("[{}] {}", status, message);

        if (isAjaxRequest(request)) {
            return ResponseEntity.status(status).body(ApiResponseDto.builder()
                    .success(false)
                    .message(message)
                    .build());
        }
        ra.addFlashAttribute("errorMessage", message);
        return "redirect:" + getReferer(request);
    }

    private boolean isAjaxRequest(HttpServletRequest request) {
        String xhr = request.getHeader("X-Requested-With");
        String accept = request.getHeader("Accept");
        return "XMLHttpRequest".equals(xhr)
                || (accept != null && accept.contains("application/json"));
    }

    private String getReferer(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        return (referer != null && !referer.isBlank()) ? referer : "/";
    }



}
