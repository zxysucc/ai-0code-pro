package com.zxy.aicodepro.monitor;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 一次 AI 调用对应的业务监控信息。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MonitorContext implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String userId;

    private String appId;
}
