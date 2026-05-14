package com.example.submitflinkjob.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
@ConfigurationProperties(prefix = "script")
public class ScriptExecutorConfig {

    private String scriptDir = "./scripts";
    private long timeout = 300000;
    private int port = 3000;
    
    private Map<String, String> defaultParams = new HashMap<String, String>() {{
        put("ys", "4");
        put("ytm", "650m");
        put("yjm", "600m");
        put("yqu", "default");
    }};

    public String getScriptDir() {
        return scriptDir;
    }

    public void setScriptDir(String scriptDir) {
        this.scriptDir = scriptDir;
    }

    public long getTimeout() {
        return timeout;
    }

    public void setTimeout(long timeout) {
        this.timeout = timeout;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public Map<String, String> getDefaultParams() {
        return defaultParams;
    }

    public void setDefaultParams(Map<String, String> defaultParams) {
        this.defaultParams = defaultParams;
    }
}