package com.zxy.aicodepro.langgraph4j.model;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Data
public class ImageCollectionPlan implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private List<ImageSearchTask> contentImageTasks = List.of();

    private List<IllustrationTask> illustrationTasks = List.of();

    private List<DiagramTask> diagramTasks = List.of();

    private List<LogoTask> logoTasks = List.of();

    public record ImageSearchTask(String query) implements Serializable {
    }

    public record IllustrationTask(String query) implements Serializable {
    }

    public record DiagramTask(String mermaidCode, String description) implements Serializable {
    }

    public record LogoTask(String description) implements Serializable {
    }
}
