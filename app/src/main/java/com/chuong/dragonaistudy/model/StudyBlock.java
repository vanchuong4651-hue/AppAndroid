package com.chuong.dragonaistudy.model;

import java.util.Map;

public class StudyBlock {
    private StudyBlockType type;
    private Map<String, Object> metadata;
    private String content; // The primary payload (text/markdown/json)

    public StudyBlock(StudyBlockType type, String content) {
        this.type = type;
        this.content = content;
    }

    public StudyBlockType getType() { return type; }
    public void setType(StudyBlockType type) { this.type = type; }

    public Map<String, Object> getMetadata() { return metadata; }
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}
