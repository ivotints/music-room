package com.musicroom.common.error

import com.musicroom.playlist.PlaylistConflictException
import com.musicroom.playlist.PlaylistConflictResponse
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.orm.ObjectOptimisticLockingFailureException
import org.springframework.security.access.AccessDeniedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.time.Instant

@RestControllerAdvice
class GlobalExceptionHandler {
    private val log = LoggerFactory.getLogger(javaClass)

    data class ErrorResponse(
        val code: String,
        val message: String,
        val details: Map<String, String>? = null,
        val timestamp: Instant = Instant.now(),
    )

    @ExceptionHandler(ApiException::class)
    fun handleApiException(ex: ApiException): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(ex.status).body(
            ErrorResponse(
                code = ex.code,
                message = ex.message,
            ),
        )

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException): ResponseEntity<ErrorResponse> {
        val fieldErrors = ex.bindingResult.fieldErrors.associate { field ->
            field.field to (field.defaultMessage ?: "Invalid value")
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            ErrorResponse(
                code = "VALIDATION_ERROR",
                message = "Request validation failed",
                details = fieldErrors,
            ),
        )
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadableJson(): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            ErrorResponse(
                code = "INVALID_JSON",
                message = "Malformed request body",
            ),
        )

    @ExceptionHandler(AccessDeniedException::class)
    fun handleAccessDenied(): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(HttpStatus.FORBIDDEN).body(
            ErrorResponse(
                code = "FORBIDDEN",
                message = "You do not have permission to perform this action",
            ),
        )

    @ExceptionHandler(ObjectOptimisticLockingFailureException::class)
    fun handleConflict(): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(HttpStatus.CONFLICT).body(
            ErrorResponse(
                code = "CONFLICT",
                message = "Resource was modified concurrently, please retry with fresh state",
            ),
        )

    @ExceptionHandler(PlaylistConflictException::class)
    fun handlePlaylistConflict(ex: PlaylistConflictException): ResponseEntity<PlaylistConflictResponse> =
        ResponseEntity.status(HttpStatus.CONFLICT).body(
            PlaylistConflictResponse(
                playlist = ex.latest,
            ),
        )

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(ex: Exception): ResponseEntity<ErrorResponse> {
        log.error("Unhandled exception", ex)
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
            ErrorResponse(
                code = "INTERNAL_ERROR",
                message = "Internal server error",
            ),
        )
    }
}
