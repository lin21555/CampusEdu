package com.edu.course.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MessageSendRequest {
    /** 接收者 id（必填）；回复时可以不填，自动从 parent 取 */
    @NotNull(message = "接收者必填")
    private Long receiverId;
    /** 关联课程（可空） */
    private Long courseId;
    /** 父留言 id（可空，一级留言不传；回复时必填） */
    private Long parentId;
    @NotBlank(message = "留言内容必填")
    private String content;
}