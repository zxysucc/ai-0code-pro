package com.zxy.aicodepro.model.dto;

import lombok.Data;

import java.io.Serializable;

@Data
public class AppDeployRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long appId;
}
