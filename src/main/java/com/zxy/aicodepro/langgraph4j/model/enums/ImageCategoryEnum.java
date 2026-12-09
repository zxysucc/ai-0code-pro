package com.zxy.aicodepro.langgraph4j.model.enums;

import lombok.Getter;

@Getter
public enum ImageCategoryEnum {

    CONTENT("内容图片"),
    ILLUSTRATION("插画图片"),
    ARCHITECTURE("架构图片"),
    LOGO("Logo 图片");

    private final String text;

    ImageCategoryEnum(String text) {
        this.text = text;
    }
}
