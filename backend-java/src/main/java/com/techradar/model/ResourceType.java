package com.techradar.model;

public enum ResourceType {
    CODE("开源代码"),
    PAPER("学术论文"),
    BLOG("官方公告"),
    TUTORIAL("技术教程");

    private final String label;

    ResourceType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
