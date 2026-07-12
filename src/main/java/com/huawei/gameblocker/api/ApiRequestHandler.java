package com.huawei.gameblocker.api;

import com.huawei.gameblocker.config.GameBlockerConfig;
import com.huawei.gameblocker.service.BlockerService;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * 统一 REST API 处理器，供 HiLink REST、HttpService 与本地 HttpServer 共用。
 */
public class ApiRequestHandler {

    public static final String HILINK_API_PREFIX = "/api/gameblocker";

    private final BlockerService blockerService;
    private final GameBlockerConfig config;

    public ApiRequestHandler(BlockerService blockerService, GameBlockerConfig config) {
        this.blockerService = blockerService;
        this.config = config;
    }

    public String handleRequest(String method, String path, String body) {
        try {
            String normalizedPath = normalizePath(path);
            if ("GET".equalsIgnoreCase(method)) {
                return handleGet(normalizedPath);
            }
            if ("POST".equalsIgnoreCase(method)) {
                return handlePost(normalizedPath, body);
            }
            if ("DELETE".equalsIgnoreCase(method)) {
                return handleDelete(normalizedPath);
            }
            if ("OPTIONS".equalsIgnoreCase(method)) {
                return jsonOk(null);
            }
            return jsonError(405, "Method Not Allowed");
        } catch (Exception e) {
            return jsonError(500, e.getMessage());
        }
    }

    String normalizePath(String path) {
        if (path == null || path.isEmpty()) {
            return "/";
        }
        int queryIndex = path.indexOf('?');
        if (queryIndex >= 0) {
            path = path.substring(0, queryIndex);
        }
        if (path.startsWith(HILINK_API_PREFIX)) {
            return "/api" + path.substring(HILINK_API_PREFIX.length());
        }
        return path;
    }

    private String handleGet(String path) {
        if ("/api/status".equals(path)) {
            return jsonOk(blockerService.getStatus());
        }
        if ("/api/apps".equals(path)) {
            return jsonOk(blockerService.getAppList());
        }
        if ("/api/categories".equals(path)) {
            return jsonOk(blockerService.getCategoryList());
        }
        if ("/api/config".equals(path)) {
            return jsonOk(config.toMap());
        }
        if ("/api/domains".equals(path)) {
            return jsonOk(config.getCustomDomains());
        }
        return jsonError(404, "Not Found");
    }

    private String handlePost(String path, String body) {
        Map<String, String> params = parseJson(body);

        if ("/api/toggle".equals(path)) {
            boolean enabled = Boolean.parseBoolean(params.getOrDefault("enabled", "true"));
            blockerService.toggleEnabled(enabled);
            return jsonOk(blockerService.getStatus());
        }
        if ("/api/config".equals(path)) {
            blockerService.updateConfig(params);
            return jsonOk(blockerService.getStatus());
        }
        if ("/api/app/toggle".equals(path)) {
            String appId = params.get("appId");
            boolean block = Boolean.parseBoolean(params.getOrDefault("block", "true"));
            blockerService.toggleApp(appId, block);
            return jsonOk(blockerService.getAppList());
        }
        if ("/api/category/toggle".equals(path)) {
            String categoryId = params.get("categoryId");
            boolean block = Boolean.parseBoolean(params.getOrDefault("block", "true"));
            blockerService.toggleCategory(categoryId, block);
            return jsonOk(blockerService.getCategoryList());
        }
        if ("/api/domain/add".equals(path)) {
            String domain = params.get("domain");
            blockerService.addCustomDomain(domain);
            return jsonOk(config.getCustomDomains());
        }
        return jsonError(404, "Not Found");
    }

    private String handleDelete(String path) {
        if (path.startsWith("/api/domain/")) {
            String domain = path.substring(path.lastIndexOf('/') + 1);
            blockerService.removeCustomDomain(domain);
            return jsonOk(config.getCustomDomains());
        }
        return jsonError(404, "Not Found");
    }

    private Map<String, String> parseJson(String json) {
        Map<String, String> map = new HashMap<String, String>();
        if (json == null || json.trim().isEmpty()) {
            return map;
        }
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("\"(\\w+)\"\\s*:\\s*\"?([^\",}\\]]+)\"?");
        java.util.regex.Matcher matcher = pattern.matcher(json);
        while (matcher.find()) {
            map.put(matcher.group(1), matcher.group(2));
        }
        return map;
    }

    private String jsonOk(Object data) {
        return "{\"code\":0,\"data\":" + toJson(data) + "}";
    }

    private String jsonError(int code, String message) {
        return "{\"code\":" + code + ",\"message\":\"" + escapeJson(message) + "\"}";
    }

    private String toJson(Object obj) {
        if (obj == null) {
            return "null";
        }
        if (obj instanceof String) {
            return "\"" + escapeJson((String) obj) + "\"";
        }
        if (obj instanceof Boolean || obj instanceof Number) {
            return obj.toString();
        }
        if (obj instanceof Map) {
            StringBuilder sb = new StringBuilder("{");
            Map<?, ?> map = (Map<?, ?>) obj;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (sb.length() > 1) {
                    sb.append(",");
                }
                sb.append("\"").append(entry.getKey()).append("\":").append(toJson(entry.getValue()));
            }
            return sb.append("}").toString();
        }
        if (obj instanceof Collection) {
            StringBuilder sb = new StringBuilder("[");
            for (Object item : (Collection<?>) obj) {
                if (sb.length() > 1) {
                    sb.append(",");
                }
                sb.append(toJson(item));
            }
            return sb.append("]").toString();
        }
        return "\"" + escapeJson(obj.toString()) + "\"";
    }

    private String escapeJson(String value) {
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n");
    }
}
