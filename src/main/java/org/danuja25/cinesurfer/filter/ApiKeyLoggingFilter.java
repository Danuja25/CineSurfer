package org.danuja25.cinesurfer.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Slf4j
@Component
public class ApiKeyLoggingFilter extends OncePerRequestFilter {

  private static final Set<String> SENSITIVE = Set.of("x-subscription-token", "authorization", "api_key");

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    if (log.isDebugEnabled()) {
      Map<String,String> headers = Collections.list(request.getHeaderNames()).stream()
          .collect(Collectors.toMap(h -> h, h -> SENSITIVE.contains(h.toLowerCase()) ? "[REDACTED]" : request.getHeader(h)));
      log.debug("Request {} headers {}", request.getRequestURI(), headers);
    }
    filterChain.doFilter(request, response);
  }
}
