package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.response.BaseResponseDTO;

import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // // Helper untuk format tanggal
    // private String getCurrentTimestamp() {
    //     return LocalDateTime.now().format(DateTimeFormatter.ISO_DATE_TIME);
    // }

    // Menangani error Security/Authorization -> Jadi 403 Forbidden
    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<BaseResponseDTO<Object>> handleSecurityException(SecurityException ex) {
        
        BaseResponseDTO<Object> response = BaseResponseDTO.builder()
                .status(HttpStatus.FORBIDDEN.value())   // 403
                .message(ex.getMessage())               // Pesan seperti "Anda tidak memiliki akses..."
                .timestamp(new java.util.Date())
                .data(null)
                .build();

        return new ResponseEntity<>(response, HttpStatus.FORBIDDEN);
    }
    
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<BaseResponseDTO<Object>> handleDtoValidation(MethodArgumentNotValidException ex) {
        
        // 1. Ambil pesan error dari anotasi DTO (contoh: "Capacity minimal 1")
        // Jika ada banyak error, kita gabungkan pakai koma.
        String errorMessage = ex.getBindingResult().getFieldErrors().stream()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .collect(Collectors.joining(", "));

        // 2. Bungkus ke format BaseResponseDTO yang rapi
        BaseResponseDTO<Object> response = BaseResponseDTO.builder()
                .status(HttpStatus.BAD_REQUEST.value()) // 400
                .message(errorMessage)                  // Pesan dari DTO masuk ke sini
                .timestamp(new java.util.Date()) // Sesuaikan tipe data (String/Date)
                .data(null)
                .build();

        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    // Menangani error Validasi (IllegalArgument & IllegalState) -> Jadi 400 Bad Request
    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ResponseEntity<BaseResponseDTO<Object>> handleBadRequest(RuntimeException ex) {
        
        BaseResponseDTO<Object> response = BaseResponseDTO.builder()
                .status(HttpStatus.BAD_REQUEST.value()) // 400
                .message(ex.getMessage())               // Pesan error custom kamu ("Quota must be...")
                .timestamp(new java.util.Date())
                .data(null)
                .build();

        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    // Menangani error Data Tidak Ditemukan -> Jadi 404 Not Found
    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<BaseResponseDTO<Object>> handleNotFound(NoSuchElementException ex) {
        
        BaseResponseDTO<Object> response = BaseResponseDTO.builder()
                .status(HttpStatus.NOT_FOUND.value())   // 404
                .message(ex.getMessage())
                .timestamp(new java.util.Date())
                .data(null)
                .build();

        return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<BaseResponseDTO<Object>> handleMissingParams(MissingServletRequestParameterException ex) {
        
        String message = "Parameter '" + ex.getParameterName() + "' is required.";

        BaseResponseDTO<Object> response = BaseResponseDTO.builder()
                .status(HttpStatus.BAD_REQUEST.value())
                .message(message)
                .timestamp(new java.util.Date()) 
                .data(null)
                .build();

        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }
}