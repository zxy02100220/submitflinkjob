package com.example.submitflinkjob.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Script execution response")
public class ScriptExecuteResponse {

    @Schema(description = "Whether the execution was successful", example = "true")
    private boolean success;
    
    @Schema(description = "Exit code from script execution", example = "0")
    private int exitCode;
    
    @Schema(description = "Standard output from the script", example = "Job submitted successfully")
    private String stdout;
    
    @Schema(description = "Standard error from the script", example = "")
    private String stderr;
    
    @Schema(description = "Error message if execution failed", example = "Script not found")
    private String error;

    public static ScriptExecuteResponse success(int exitCode, String stdout, String stderr) {
        ScriptExecuteResponse response = new ScriptExecuteResponse();
        response.setSuccess(true);
        response.setExitCode(exitCode);
        response.setStdout(stdout);
        response.setStderr(stderr);
        return response;
    }

    public static ScriptExecuteResponse failure(String error) {
        ScriptExecuteResponse response = new ScriptExecuteResponse();
        response.setSuccess(false);
        response.setError(error);
        return response;
    }

    public static ScriptExecuteResponse failure(int exitCode, String stdout, String stderr) {
        ScriptExecuteResponse response = new ScriptExecuteResponse();
        response.setSuccess(false);
        response.setExitCode(exitCode);
        response.setStdout(stdout);
        response.setStderr(stderr);
        return response;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public int getExitCode() {
        return exitCode;
    }

    public void setExitCode(int exitCode) {
        this.exitCode = exitCode;
    }

    public String getStdout() {
        return stdout;
    }

    public void setStdout(String stdout) {
        this.stdout = stdout;
    }

    public String getStderr() {
        return stderr;
    }

    public void setStderr(String stderr) {
        this.stderr = stderr;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}