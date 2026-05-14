package com.example.submitflinkjob.service;

import com.example.submitflinkjob.config.ScriptExecutorConfig;
import com.example.submitflinkjob.dto.ScriptExecuteRequest;
import com.example.submitflinkjob.dto.ScriptExecuteResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.concurrent.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ScriptExecutorService {

    private static final Logger logger = LoggerFactory.getLogger(ScriptExecutorService.class);

    @Autowired
    private ScriptExecutorConfig config;

    public ScriptExecuteResponse executeScript(ScriptExecuteRequest request) {
        String scriptName = request.getScriptName();
        String scriptPath = Paths.get(config.getScriptDir(), scriptName).toString();

        Path path = Paths.get(scriptPath);
        if (!Files.exists(path)) {
            logger.error("Script not found: {}", scriptName);
            return ScriptExecuteResponse.failure("Script '" + scriptName + "' not found");
        }

        if (!isExecutable(path)) {
            logger.error("Script does not have execute permission: {}", scriptName);
            return ScriptExecuteResponse.failure("Script '" + scriptName + "' does not have execute permission. Please run: chmod +x " + scriptPath);
        }


        boolean isJobRunning = isJobAlreadySubmitted(request.getDataModelIds());
        logger.info("isJobRunning: {}", isJobRunning);
        
        if (isJobRunning) {
            logger.warn("Job already running with dataModelIds: {}", request.getDataModelIds());
            return ScriptExecuteResponse.failure("Job with dataModelIds '" + request.getDataModelIds() + "' is already running");
        }

        try {
            byte[] bytes = Files.readAllBytes(path);
            
            int offset = 0;
            if (bytes.length >= 3 && bytes[0] == (byte) 0xEF && bytes[1] == (byte) 0xBB && bytes[2] == (byte) 0xBF) {
                logger.info("Detected UTF-8 BOM, skipping first 3 bytes");
                offset = 3;
            }
            
            String scriptContent = new String(bytes, offset, bytes.length - offset, StandardCharsets.UTF_8);
            
            String modifiedContent = replacePlaceholders(scriptContent, request);
            
            logger.info("========== Modified Script Content (Full) ==========");
            logger.info("{}", modifiedContent);
            logger.info("========== End of Modified Script ==========");
            
            String tempScriptPath = createTempScript(modifiedContent);
            
            return executeShellScript(tempScriptPath);
            
        } catch (IOException e) {
            logger.error("Failed to read script file: {}", e.getMessage());
            return ScriptExecuteResponse.failure("Failed to read script file: " + e.getMessage());
        }
    }
    
    private boolean isExecutable(Path path) {
        File file = path.toFile();
        return file.canExecute();
    }
    
    public boolean isJobAlreadySubmitted(String dataModelIds) {
        logger.info("[isJobAlreadySubmitted] Step 1: Checking if job is already submitted for dataModelIds: {}", dataModelIds);
        
        try {
            logger.info("[isJobAlreadySubmitted] Step 2: Creating ProcessBuilder for yarn application -list");
            ProcessBuilder pb = new ProcessBuilder("yarn", "application", "-list");
            pb.redirectErrorStream(true);
            
            logger.info("[isJobAlreadySubmitted] Step 3: Starting yarn process");
            Process process = pb.start();
            logger.info("[isJobAlreadySubmitted] Step 4: Yarn process started");
            
            StringBuilder output = new StringBuilder();
            logger.info("[isJobAlreadySubmitted] Step 5: Reading yarn command output");
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                    logger.debug("[isJobAlreadySubmitted] Yarn output line: {}", line);
                }
            }
            logger.info("[isJobAlreadySubmitted] Step 6: Finished reading yarn output. Total lines: {}", output.toString().split("\n").length);
            logger.info("[isJobAlreadySubmitted] Step 6a: Yarn output content:\n{}", output.toString());
            
            logger.info("[isJobAlreadySubmitted] Step 7: Waiting for yarn process to complete");
            int exitCode = process.waitFor();
            logger.info("[isJobAlreadySubmitted] Step 8: Yarn process completed with exit code: {}", exitCode);
            
            if (exitCode != 0) {
                logger.warn("[isJobAlreadySubmitted] Step 9: Failed to execute yarn application -list, exit code: {}. Output:\n{}", exitCode, output.toString());
                return false;
            }
            
            String jobNamePattern = dataModelIds.replace(",", "-");
            logger.info("[isJobAlreadySubmitted] Step 10: Job name pattern to search: {}", jobNamePattern);
            
            String[] lines = output.toString().split("\n");
            logger.info("[isJobAlreadySubmitted] Step 11: Parsing {} lines of output", lines.length);
            
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i].trim();
                logger.info("[isJobAlreadySubmitted] Line {}: '{}'", i, line);
                
                if (line.isEmpty() || line.startsWith("WARNING") || line.startsWith("Total") || line.startsWith("Application-Id")) {
                    logger.info("[isJobAlreadySubmitted] Line {} skipped (empty or header)", i);
                    continue;
                }
                
                String[] parts = line.split("\\s+");
                logger.info("[isJobAlreadySubmitted] Line {} split into {} parts: {}", i, parts.length, java.util.Arrays.toString(parts));
                
                if (parts.length >= 9) {
                    String applicationName = parts[1];
                    String state = parts[6];
                    logger.info("[isJobAlreadySubmitted] Line {}: Application-Name='{}', State='{}'", i, applicationName, state);
                    
                    if ("RUNNING".equals(state) && applicationName.contains(jobNamePattern)) {
                        logger.info("[isJobAlreadySubmitted] Step 12: Found running job with dataModelIds '{}' (pattern '{}') in Application-Name '{}'", dataModelIds, jobNamePattern, applicationName);
                        return true;
                    }
                } else {
                    logger.info("[isJobAlreadySubmitted] Line {} has only {} parts, skipping", i, parts.length);
                }
            }
            
            logger.info("[isJobAlreadySubmitted] Step 13: No running job found for dataModelIds: {}", dataModelIds);
            return false;
            
        } catch (IOException | InterruptedException e) {
            logger.error("[isJobAlreadySubmitted] Exception occurred: {} - {}", e.getClass().getSimpleName(), e.getMessage());
            return false;
        }
    }

    private String replacePlaceholders(String scriptContent, ScriptExecuteRequest request) {
        Map<String, String> defaults = config.getDefaultParams();
        
        String ys = request.getYs() != null ? request.getYs() : defaults.get("ys");
        String ytm = request.getYtm() != null ? request.getYtm() : defaults.get("ytm");
        String yjm = request.getYjm() != null ? request.getYjm() : defaults.get("yjm");
        String yqu = request.getYqu() != null ? request.getYqu() : defaults.get("yqu");

        String content = scriptContent;
        
        content = content.replaceAll("DATA_MODEL_IDS=\\S+", "DATA_MODEL_IDS=" + request.getDataModelIds());
        
        String jobName = request.getJobName();
        if (jobName == null || jobName.trim().isEmpty()) {
            jobName = request.getDataModelIds().replace(",", "-");
        }
        content = content.replaceAll("JOB_NAME=\\S+", "JOB_NAME=" + jobName);
        
        content = content.replace("${YS}", ys);
        content = content.replace("${YTM}", ytm);
        content = content.replace("${YJM}", yjm);
        content = content.replace("${YQU}", yqu);
        
        return content;
    }

    private String createTempScript(String content) throws IOException {
        logger.info("[createTempScript] Step 1: Generating temp script path");
        String tempScriptPath = Paths.get(config.getScriptDir(), "_temp_" + System.currentTimeMillis() + ".sh").toString();
        logger.info("[createTempScript] Step 2: Temp script path generated: {}", tempScriptPath);
        
        logger.info("[createTempScript] Step 3: Writing content to temp script");
        Files.write(Paths.get(tempScriptPath), content.getBytes(StandardCharsets.UTF_8));
        logger.info("[createTempScript] Step 4: Content written successfully");
        
        logger.info("[createTempScript] Step 5: Creating File object");
        File tempFile = new File(tempScriptPath);
        logger.info("[createTempScript] Step 6: File object created");
        
        logger.info("[createTempScript] Step 7: Setting execute permission (owner)");
        boolean executableSet = tempFile.setExecutable(true, false);
        logger.info("[createTempScript] Step 8: Execute permission (owner) set: {}", executableSet);
        if (!executableSet) {
            logger.warn("[createTempScript] Failed to set execute permission for temp script: {}", tempScriptPath);
        }
        
        logger.info("[createTempScript] Step 9: Setting execute permission (all)");
        tempFile.setExecutable(true, true);
        logger.info("[createTempScript] Step 10: Execute permission (all) set");
        
        logger.info("[createTempScript] Step 11: Returning temp script path: {}", tempScriptPath);
        return tempScriptPath;
    }

    private ScriptExecuteResponse executeShellScript(String scriptPath) {
        logger.info("[executeShellScript] Step 1: Creating ExecutorService");
        ExecutorService executor = Executors.newSingleThreadExecutor();
        logger.info("[executeShellScript] Step 2: ExecutorService created");
        
        Future<ScriptExecuteResponse> future = executor.submit(() -> {
            try {
                logger.info("[executeShellScript] Step 3: Creating ProcessBuilder");
                ProcessBuilder pb = new ProcessBuilder("/bin/bash", scriptPath);
                logger.info("[executeShellScript] Step 4: Setting working directory: {}", config.getScriptDir());
                pb.directory(new File(config.getScriptDir()));
                pb.redirectErrorStream(true);
                
                logger.info("[executeShellScript] Step 5: Starting process");
                Process process = pb.start();
                logger.info("[executeShellScript] Step 6: Process started with PID: {}", process);
                
                StringBuilder output = new StringBuilder();
                
                logger.info("[executeShellScript] Step 7: Creating reader for output stream");
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    
                    logger.info("[executeShellScript] Step 8: Starting to read output stream");
                    String line;
                    while ((line = reader.readLine()) != null) {
                        output.append(line).append("\n");
                        logger.info("[Script output] {}", line);
                    }
                    logger.info("[executeShellScript] Step 9: Finished reading output stream");
                }
                
                logger.info("[executeShellScript] Step 10: Waiting for process to complete");
                int exitCode = process.waitFor();
                logger.info("[executeShellScript] Step 11: Process completed with exit code: {}", exitCode);
                
                logger.info("[executeShellScript] Step 12: Deleting temp script");
                new File(scriptPath).delete();
                logger.info("[executeShellScript] Step 13: Temp script deleted");
                
                if (exitCode == 0) {
                    logger.info("[executeShellScript] Step 14: Returning success response");
                    return ScriptExecuteResponse.success(exitCode, output.toString().trim(), "");
                } else {
                    logger.info("[executeShellScript] Step 14: Returning failure response");
                    return ScriptExecuteResponse.failure(exitCode, output.toString().trim(), "");
                }
                
            } catch (IOException | InterruptedException e) {
                logger.error("[executeShellScript] Exception occurred: {} - {}", e.getClass().getSimpleName(), e.getMessage());
                new File(scriptPath).delete();
                logger.error("[executeShellScript] Temp script deleted after exception");
                return ScriptExecuteResponse.failure("Script execution error: " + e.getMessage());
            }
        });

        try {
            logger.info("[executeShellScript] Step 15: Waiting for future with timeout: {}ms", config.getTimeout());
            return future.get(config.getTimeout(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            logger.error("[executeShellScript] Script execution timed out");
            future.cancel(true);
            new File(scriptPath).delete();
            return ScriptExecuteResponse.failure("Script execution timed out");
        } catch (InterruptedException | ExecutionException e) {
            logger.error("[executeShellScript] Script execution failed: {}", e.getMessage());
            new File(scriptPath).delete();
            return ScriptExecuteResponse.failure("Script execution failed: " + e.getMessage());
        } finally {
            logger.info("[executeShellScript] Step 16: Shutting down executor");
            executor.shutdown();
            logger.info("[executeShellScript] Step 17: Executor shutdown complete");
        }
    }
}