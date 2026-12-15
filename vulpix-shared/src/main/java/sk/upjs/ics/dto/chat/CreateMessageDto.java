package sk.upjs.ics.dto.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateMessageDto(@NotBlank @Size(max = 1000) String content) {}
