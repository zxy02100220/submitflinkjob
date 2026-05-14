package com.example.submitflinkjob.controller;

import com.example.submitflinkjob.dto.ScriptExecuteRequest;
import com.example.submitflinkjob.dto.ScriptExecuteResponse;
import com.example.submitflinkjob.service.ScriptExecutorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@Tag(name = "Script Executor", description = "API for executing Flink job scripts")
public class ScriptExecutorController {

    private static final Logger logger = LoggerFactory.getLogger(ScriptExecutorController.class);

    @Autowired
    private ScriptExecutorService scriptExecutorService;

    @PostMapping("/exec")
    @Operation(summary = "Execute Flink job script", description = "Executes a specified script to submit a Flink job with provided parameters")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Script executed successfully",
                    content = @Content(schema = @Schema(implementation = ScriptExecuteResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request parameters",
                    content = @Content(schema = @Schema(implementation = ScriptExecuteResponse.class))),
            @ApiResponse(responseCode = "404", description = "Script not found",
                    content = @Content(schema = @Schema(implementation = ScriptExecuteResponse.class))),
            @ApiResponse(responseCode = "500", description = "Internal server error",
                    content = @Content(schema = @Schema(implementation = ScriptExecuteResponse.class)))
    })
    public ResponseEntity<ScriptExecuteResponse> executeScript(
            @Parameter(description = "Script execution request parameters", required = true)
            @Valid @RequestBody ScriptExecuteRequest request) {
        String requestId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        MDC.put("requestId", requestId);
        
        long startTime = System.currentTimeMillis();
        
        try {
            logger.info("[{}] ====== Script Execution Request Started ======", requestId);
            logger.info("[{}] Request Details: scriptName={}, jobName={}, dataModelIds={}, ys={}, ytm={}, yjm={}, yqu={}", 
                    requestId,
                    request.getScriptName(),
                    request.getJobName() != null ? request.getJobName() : "(will use dataModelIds)",
                    request.getDataModelIds() != null ? "[REDACTED]" : null,
                    request.getYs() != null ? request.getYs() : "(using default)",
                    request.getYtm() != null ? request.getYtm() : "(using default)",
                    request.getYjm() != null ? request.getYjm() : "(using default)",
                    request.getYqu() != null ? request.getYqu() : "(using default)");
            
            ScriptExecuteResponse response = scriptExecutorService.executeScript(request);
            
            long duration = System.currentTimeMillis() - startTime;
            
            if (response.isSuccess()) {
                logger.info("[{}] ====== Script Execution Completed Successfully ======", requestId);
                logger.info("[{}] Execution Summary: scriptName={}, exitCode={}, duration={}ms", 
                        requestId, request.getScriptName(), response.getExitCode(), duration);
                
                if (response.getStdout() != null && !response.getStdout().isEmpty()) {
                    logger.info("[{}] Script stdout:\n{}", requestId, response.getStdout());
                }
                if (response.getStderr() != null && !response.getStderr().isEmpty()) {
                    logger.info("[{}] Script stderr:\n{}", requestId, response.getStderr());
                }
                
                return ResponseEntity.ok(response);
            } else {
                logger.error("[{}] ====== Script Execution Failed ======", requestId);
                logger.error("[{}] Execution Summary: scriptName={}, duration={}ms", 
                        requestId, request.getScriptName(), duration);
                
                if (response.getError() != null && response.getError().contains("not found")) {
                    logger.error("[{}] Error: Script not found - {}", requestId, request.getScriptName());
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
                }
                
                if (response.getExitCode() != 0) {
                    logger.error("[{}] Error: Exit code={}", requestId, response.getExitCode());
                }
                if (response.getError() != null) {
                    logger.error("[{}] Error Message: {}", requestId, response.getError());
                }
                if (response.getStdout() != null && !response.getStdout().isEmpty()) {
                    logger.error("[{}] Script stdout:\n{}", requestId, response.getStdout());
                }
                if (response.getStderr() != null && !response.getStderr().isEmpty()) {
                    logger.error("[{}] Script stderr:\n{}", requestId, response.getStderr());
                }
                
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
            }
        } finally {
            MDC.remove("requestId");
        }
    }
    
    private String truncateLog(String logContent) {
        int maxLength = 4000;
        if (logContent != null && logContent.length() > maxLength) {
            return logContent.substring(0, maxLength) + "\n[TRUNCATED - remaining " + (logContent.length() - maxLength) + " characters]";
        }
        return logContent;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ScriptExecuteResponse> handleValidationExceptions(
            MethodArgumentNotValidException ex) {
        String requestId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        MDC.put("requestId", requestId);
        
        try {
            Map<String, String> errors = new HashMap<>();
            ex.getBindingResult().getAllErrors().forEach((error) -> {
                String fieldName = ((FieldError) error).getField();
                String errorMessage = error.getDefaultMessage();
                errors.put(fieldName, errorMessage);
            });
            
            String errorMsg = errors.values().stream().findFirst().orElse("Validation failed");
            logger.warn("[{}] Validation error: {} - Details: {}", requestId, errorMsg, errors);
            
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ScriptExecuteResponse.failure(errorMsg));
        } finally {
            MDC.remove("requestId");
        }
    }
    
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ScriptExecuteResponse> handleGenericException(Exception ex) {
        String requestId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        MDC.put("requestId", requestId);
        
        try {
            logger.error("[{}] ====== Unexpected Exception ======", requestId);
            logger.error("[{}] Exception Type: {}", requestId, ex.getClass().getName());
            logger.error("[{}] Exception Message: {}", requestId, ex.getMessage());
            logger.error("[{}] Stack Trace:", requestId, ex);
            
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ScriptExecuteResponse.failure("Internal server error"));
        } finally {
            MDC.remove("requestId");
        }
    }
}