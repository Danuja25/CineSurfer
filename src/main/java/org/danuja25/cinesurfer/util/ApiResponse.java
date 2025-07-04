package org.danuja25.cinesurfer.util;

import java.util.List;

public record ApiResponse<T>(boolean success, String message, T data, List<ApiError> errors, int status, String path, String timestamp) {
}

