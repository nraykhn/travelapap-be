package apap.ti._5.tour_package_2306275701_be.restcontroller;

import apap.ti._5.tour_package_2306275701_be.restdto.response.BaseResponseDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;

import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Kelas unit test untuk {GlobalExceptionHandler}.
 * Menguji semua metode Exception Handler untuk memverifikasi format response (BaseResponseDTO)
 * dan status HTTP yang dikembalikan sesuai spesifikasi.
 */
@DisplayName("Global Exception Handler Tests")
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    // ==================== 1. SecurityException (403 Forbidden) ====================
    
    @Test
    @DisplayName("Should handle SecurityException and return 403 Forbidden")
    void testHandleSecurityException() {
        String message = "Anda tidak memiliki izin untuk menambahkan Plan.";
        SecurityException exception = new SecurityException(message);
        
        ResponseEntity<BaseResponseDTO<Object>> response = handler.handleSecurityException(exception);
        
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals(403, response.getBody().getStatus());
        assertEquals(message, response.getBody().getMessage());
        assertNull(response.getBody().getData());
    }

    // ==================== 2. MethodArgumentNotValidException (400 Bad Request - DTO Validation) ====================

    @Test
    @DisplayName("Should handle MethodArgumentNotValidException and return concatenated error message (400)")
    void testHandleDtoValidation() {
        // Mock Field Errors
        FieldError error1 = new FieldError("dto", "name", "Nama tidak boleh kosong");
        FieldError error2 = new FieldError("dto", "quota", "Quota minimal 1");
        
        // Mock BindingResult
        BindingResult bindingResult = mock(BindingResult.class);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(error1, error2));
        
        // Mock Exception
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        when(exception.getBindingResult()).thenReturn(bindingResult);
        
        ResponseEntity<BaseResponseDTO<Object>> response = handler.handleDtoValidation(exception);
        
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().getStatus());
        
        String expectedMessage = "Nama tidak boleh kosong, Quota minimal 1";
        assertEquals(expectedMessage, response.getBody().getMessage());
        assertNull(response.getBody().getData());
    }

    // ==================== 3. IllegalArgument/IllegalStateException (400 Bad Request - Business Logic) ====================

    @Test
    @DisplayName("Should handle IllegalArgumentException and return 400 Bad Request")
    void testHandleBadRequest_IllegalArgument() {
        String message = "Plan end date cannot be earlier than plan start date.";
        IllegalArgumentException exception = new IllegalArgumentException(message);
        
        ResponseEntity<BaseResponseDTO<Object>> response = handler.handleBadRequest(exception);
        
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().getStatus());
        assertEquals(message, response.getBody().getMessage());
        assertNull(response.getBody().getData());
    }
    
    @Test
    @DisplayName("Should handle IllegalStateException and return 400 Bad Request")
    void testHandleBadRequest_IllegalState() {
        String message = "Package status must be 'Pending'.";
        IllegalStateException exception = new IllegalStateException(message);
        
        ResponseEntity<BaseResponseDTO<Object>> response = handler.handleBadRequest(exception);
        
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().getStatus());
        assertEquals(message, response.getBody().getMessage());
        assertNull(response.getBody().getData());
    }


    // ==================== 4. NoSuchElementException (404 Not Found) ====================

    @Test
    @DisplayName("Should handle NoSuchElementException and return 404 Not Found")
    void testHandleNotFound() {
        String message = "Package not found with id: X";
        NoSuchElementException exception = new NoSuchElementException(message);
        
        ResponseEntity<BaseResponseDTO<Object>> response = handler.handleNotFound(exception);
        
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().getStatus());
        assertEquals(message, response.getBody().getMessage());
        assertNull(response.getBody().getData());
    }

    // ==================== 5. MissingServletRequestParameterException (400 Bad Request - Missing Params) ====================
    
    @Test
    @DisplayName("Should handle MissingServletRequestParameterException and return 400 Bad Request")
    void testHandleMissingParams() {
        // Mock Exception
        MissingServletRequestParameterException exception = mock(MissingServletRequestParameterException.class);
        when(exception.getParameterName()).thenReturn("customerId");
        
        ResponseEntity<BaseResponseDTO<Object>> response = handler.handleMissingParams(exception);
        
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().getStatus());
        
        String expectedMessage = "Parameter 'customerId' is required.";
        assertEquals(expectedMessage, response.getBody().getMessage());
        assertNull(response.getBody().getData());
    }
}