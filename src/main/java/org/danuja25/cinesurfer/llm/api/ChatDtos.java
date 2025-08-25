package org.danuja25.cinesurfer.llm.api;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
class ChatRequest {
  @NotBlank String message;
  List<String> movieTitles;
  List<String> personNames;
}

@Data
@AllArgsConstructor
class SourceLink {
  String title;
  String url;
}

@Data
@AllArgsConstructor
class ChatResponse {
  String answer;
  List<SourceLink> sources;
}
