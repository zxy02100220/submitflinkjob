package com.example.submitflinkjob.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.NotBlank;

@Schema(description = "Script execution request parameters")
public class ScriptExecuteRequest {

    @NotBlank(message = "scriptName is required")
    @Schema(description = "Name of the script to execute", example = "submit-flink-job.sh", required = true)
    private String scriptName;

    @NotBlank(message = "dataModelIds is required")
    @Schema(description = "Comma-separated list of data model IDs", example = "model1,model2,model3", required = true)
    private String dataModelIds;

    @Schema(description = "Custom job name (optional, defaults to dataModelIds)", example = "my-flink-job")
    private String jobName;

    @Schema(description = "Parallelism parameter (optional, defaults to 4)", example = "4")
    private String ys;
    
    @Schema(description = "Task manager memory (optional, defaults to 650m)", example = "650m")
    private String ytm;
    
    @Schema(description = "Job manager memory (optional, defaults to 600m)", example = "600m")
    private String yjm;
    
    @Schema(description = "Queue name (optional, defaults to default)", example = "default")
    private String yqu;

    public String getScriptName() {
        return scriptName;
    }

    public void setScriptName(String scriptName) {
        this.scriptName = scriptName;
    }

    public String getDataModelIds() {
        return dataModelIds;
    }

    public void setDataModelIds(String dataModelIds) {
        this.dataModelIds = dataModelIds;
    }

    public String getJobName() {
        return jobName;
    }

    public void setJobName(String jobName) {
        this.jobName = jobName;
    }

    public String getYs() {
        return ys;
    }

    public void setYs(String ys) {
        this.ys = ys;
    }

    public String getYtm() {
        return ytm;
    }

    public void setYtm(String ytm) {
        this.ytm = ytm;
    }

    public String getYjm() {
        return yjm;
    }

    public void setYjm(String yjm) {
        this.yjm = yjm;
    }

    public String getYqu() {
        return yqu;
    }

    public void setYqu(String yqu) {
        this.yqu = yqu;
    }
}