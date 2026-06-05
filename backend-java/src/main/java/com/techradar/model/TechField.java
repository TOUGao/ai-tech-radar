package com.techradar.model;

public enum TechField {
    LLM("大语言模型"),
    MULTIMODAL("多模态"),
    DIFFUSION_VIDEO("文生图/视频"),
    AI_AGENT("AI Agent"),
    AI_INFRA("算力与推理优化");

    private final String label;

    TechField(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
