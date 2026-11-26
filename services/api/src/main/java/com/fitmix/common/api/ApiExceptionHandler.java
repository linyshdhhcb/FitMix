package com.fitmix.common.api;

import com.fitmix.analysis.application.AnalysisTaskNotFoundException;
import com.fitmix.analysis.application.InvalidAnalysisImageException;
import com.fitmix.generation.application.InvalidOutfitGenerationException;
import com.fitmix.generation.application.OutfitWorkNotFoundException;
import com.fitmix.catalog.application.MaterialCatalogException;
import com.fitmix.auth.application.AuthRateLimitException;
import com.fitmix.auth.application.EmailDeliveryException;
import com.fitmix.auth.application.InvalidVerificationCodeException;
import com.fitmix.auth.application.InvalidRefreshTokenException;
import com.fitmix.wardrobe.application.InvalidWardrobeImageException;
import com.fitmix.wardrobe.application.WardrobeItemNotFoundException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.Clock;

@RestControllerAdvice
public class ApiExceptionHandler {
    private final Clock clock;

    public ApiExceptionHandler(Clock clock) {
        this.clock = clock;
    }

    @ExceptionHandler(AuthRateLimitException.class)
    ResponseEntity<ApiError> handleRateLimit(AuthRateLimitException exception) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.RETRY_AFTER, Long.toString(Math.max(1, exception.retryAfter().toSeconds())));
        return new ResponseEntity<>(
                error("AUTH_RATE_LIMITED", "请稍后再获取验证码"),
                headers,
                HttpStatus.TOO_MANY_REQUESTS
        );
    }

    @ExceptionHandler(EmailDeliveryException.class)
    ResponseEntity<ApiError> handleDeliveryFailure() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(error("EMAIL_DELIVERY_FAILED", "验证码暂时无法发送，请稍后重试"));
    }

    @ExceptionHandler(InvalidVerificationCodeException.class)
    ResponseEntity<ApiError> handleInvalidVerificationCode() {
        return ResponseEntity.badRequest()
                .body(error("AUTH_CODE_INVALID", "验证码错误、已过期或已使用"));
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    ResponseEntity<ApiError> handleInvalidRefreshToken() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(error("AUTH_REFRESH_TOKEN_INVALID", "登录状态已失效，请重新登录"));
    }

    @ExceptionHandler({InvalidWardrobeImageException.class, MaxUploadSizeExceededException.class})
    ResponseEntity<ApiError> handleInvalidWardrobeImage() {
        return ResponseEntity.badRequest()
                .body(error("WARDROBE_IMAGE_INVALID", "图片格式不支持、为空或超过大小限制"));
    }

    @ExceptionHandler(WardrobeItemNotFoundException.class)
    ResponseEntity<ApiError> handleWardrobeItemNotFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(error("WARDROBE_ITEM_NOT_FOUND", "衣橱素材不存在"));
    }

    @ExceptionHandler(InvalidAnalysisImageException.class)
    ResponseEntity<ApiError> handleInvalidAnalysisImage() {
        return ResponseEntity.badRequest()
                .body(error("ANALYSIS_IMAGE_INVALID", "图片格式不支持、为空或超过大小限制"));
    }

    @ExceptionHandler(AnalysisTaskNotFoundException.class)
    ResponseEntity<ApiError> handleAnalysisTaskNotFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(error("ANALYSIS_TASK_NOT_FOUND", "图片解析任务或结果不存在"));
    }

    @ExceptionHandler(InvalidOutfitGenerationException.class)
    ResponseEntity<ApiError> handleInvalidOutfitGeneration(InvalidOutfitGenerationException exception) {
        return ResponseEntity.badRequest().body(error("OUTFIT_GENERATION_INVALID", exception.getMessage()));
    }

    @ExceptionHandler(OutfitWorkNotFoundException.class)
    ResponseEntity<ApiError> handleOutfitWorkNotFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(error("OUTFIT_WORK_NOT_FOUND", "作品不存在"));
    }

    @ExceptionHandler(MaterialCatalogException.class)
    ResponseEntity<ApiError> handleMaterialCatalog(MaterialCatalogException exception) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(error("MATERIAL_CATALOG_UNAVAILABLE", exception.getMessage()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class,
            org.springframework.web.method.annotation.HandlerMethodValidationException.class})
    ResponseEntity<ApiError> handleValidationFailure() {
        return ResponseEntity.badRequest()
                .body(error("INVALID_REQUEST", "请求参数不正确"));
    }

    private ApiError error(String code, String message) {
        return new ApiError(code, message, clock.instant());
    }
}
