package com.jian.hobbyadventure.common.exception;

import com.jian.hobbyadventure.common.response.ApiErrorResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ApiResponse(responseCode = "400", description = "입력값 검증 실패")
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String message = ex.getBindingResult().getAllErrors().get(0).getDefaultMessage();
        return handleExceptionInternal(ex, ApiErrorResponse.of(message), headers, status, request);
    }

    @ApiResponse(responseCode = "401", description = "로그인이 필요함")
    @Override
    protected ResponseEntity<Object> handleServletRequestBindingException(
            ServletRequestBindingException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (ex instanceof MissingRequestHeaderException) {
            ErrorCode errorCode = ErrorCode.LOGIN_REQUIRED;
            return handleExceptionInternal(ex, ApiErrorResponse.of(errorCode.getMessage()), headers, errorCode.getStatus(), request);
        }
        return super.handleServletRequestBindingException(ex, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (statusCode.is5xxServerError()) {
            log.error("Unexpected error", ex);
        } else {
            log.warn("잘못된 요청 {}: {}", statusCode.value(), ex.getMessage());
        }
        Object apiBody = (body instanceof ApiErrorResponse) ? body : ApiErrorResponse.of(messageOf(statusCode));
        return super.handleExceptionInternal(ex, apiBody, headers, statusCode, request);
    }

    private String messageOf(HttpStatusCode statusCode) {
        if (statusCode.value() == 404) {
            return ErrorCode.NOT_FOUND.getMessage();
        }
        if (statusCode.is4xxClientError()) {
            return ErrorCode.INVALID_REQUEST.getMessage();
        }
        return ErrorCode.INTERNAL_ERROR.getMessage();
    }

    @ApiResponse(responseCode = "401", description = "인증 실패")
    @ApiResponse(responseCode = "403", description = "접근 권한 없음")
    @ApiResponse(responseCode = "404", description = "존재하지 않는 리소스")
    @ApiResponse(responseCode = "409", description = "요청 충돌 (중복 또는 잘못된 상태)")
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiErrorResponse> handleBusinessException(BusinessException e) {
        return ResponseEntity.status(e.getErrorCode().getStatus()).body(ApiErrorResponse.of(e.getMessage()));
    }

    @ApiResponse(responseCode = "500", description = "서버 오류")
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleException(Exception e) {
        log.error("Unexpected error", e);
        return ResponseEntity.status(ErrorCode.INTERNAL_ERROR.getStatus()).body(ApiErrorResponse.of(ErrorCode.INTERNAL_ERROR.getMessage()));
    }
}
