package org.danuja25.cinesurfer.llm.api;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
public class ChatRequest {
  @NotBlank String message;
  List<String> movieTitles;
  List<String> personNames;
}

@Data
@AllArgsConstructor
public class SourceLink {
  String title;
  String url;
}

@Data
@AllArgsConstructor
public class ChatResponse {
  String answer;
  List<SourceLink> sources;
}
