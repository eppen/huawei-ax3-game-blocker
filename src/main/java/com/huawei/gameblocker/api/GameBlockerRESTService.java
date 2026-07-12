package com.huawei.gameblocker.api;

import com.huawei.gameblocker.config.GameBlockerConfig;
import com.huawei.gameblocker.service.BlockerService;
import org.osgi.framework.BundleContext;

import java.util.*;
import java.util.logging.Logger;

/**
 * REST API 服务
 * 注册为 OSGI 服务，供前端和 HiLink 平台调用
 */
public class GameBlockerRESTService {

    private static final Logger LOG = Logger.getLogger(GameBlockerRESTService.class.getName());

    private final BlockerService blockerService;
    private final GameBlockerConfig config;
    private Object registeredService;

    public GameBlockerRESTService(BlockerService blockerService, GameBlockerConfig config) {
        this.blockerService = blockerService;
        this.config = config;
    }

    public void register(BundleContext context) {
        try {
            Dictionary<String, Object> props = new Hashtable<>();
            props.put("service.name", "GameBlockerREST");
            props.put("service.path", "/api/gameblocker");

            registeredService = this;
            context.registerService(
                    GameBlockerRESTService.class.getName(),
                    this,
                    props
            );
            LOG.info("REST API 服务已注册");
        } catch (Exception e) {
            LOG.warning("REST API 注册失败（非 Debug 环境可忽略）: " + e.getMessage());
        }
    }

    public void unregister(BundleContext context) {
        if (registeredService != null) {
            LOG.info("REST API 服务已注销");
        }
    }

    /**
     * 处理 HTTP API 请求
     */
    public String handleRequest(String method, String path, String body) {
        try {
            if ("GET".equalsIgnoreCase(method)) {
                return handleGet(path);
            } else if ("POST".equalsIgnoreCase(method)) {
                return handlePost(path, body);
            } else if ("DELETE".equalsIgnoreCase(method)) {
                return handleDelete(path);
            }
            return jsonError(405, "Method Not Allowed");
        } catch (Exception e) {
            return jsonError(500, e.getMessage());
        }
    }

    private String handleGet(String path) {
        if ("/api/status".equals(path) || "/api/gameblocker/status".equals(path)) {
            return jsonOk(blockerService.getStatus());
        }
        if ("/api/apps".equals(path) || "/api/gameblocker/apps".equals(path)) {
            return jsonOk(blockerService.getAppList());
        }
        if ("/api/categories".equals(path) || "/api/gameblocker/categories".equals(path)) {
            return jsonOk(blockerService.getCategoryList());
        }
        if ("/api/config".equals(path) || "/api/gameblocker/config".equals(path)) {
            return jsonOk(config.toMap());
        }
        if ("/api/domains".equals(path) || "/api/gameblocker/domains".equals(path)) {
            return jsonOk(config.getCustomDomains());
        }
        return jsonError(404, "Not Found");
    }

    private String handlePost(String path, String body) {
        Map<String, String> params = parseJson(body);

        if ("/api/toggle".equals(path) || "/api/gameblocker/toggle".equals(path)) {
            boolean enabled = Boolean.parseBoolean(params.getOrDefault("enabled", "true"));
            blockerService.toggleEnabled(enabled);
            return jsonOk(blockerService.getStatus());
        }
        if ("/api/config".equals(path) || "/api/gameblocker/config".equals(path)) {
            blockerService.updateConfig(params);
            return jsonOk(blockerService.getStatus());
        }
        if ("/api/app/toggle".equals(path) || "/api/gameblocker/app/toggle".equals(path)) {
            String appId = params.get("appId");
            boolean block = Boolean.parseBoolean(params.getOrDefault("block", "true"));
            blockerService.toggleApp(appId, block);
            return jsonOk(blockerService.getAppList());
        }
        if ("/api/category/toggle".equals(path) || "/api/gameblocker/category/toggle".equals(path)) {
            String categoryId = params.get("categoryId");
            boolean block = Boolean.parseBoolean(params.getOrDefault("block", "true"));
            blockerService.toggleCategory(categoryId, block);
            return jsonOk(blockerService.getCategoryList());
        }
        if ("/api/domain/add".equals(path) || "/api/gameblocker/domain/add".equals(path)) {
            String domain = params.get("domain");
            blockerService.addCustomDomain(domain);
            return jsonOk(config.getCustomDomains());
        }
        return jsonError(404, "Not Found");
    }

    private String handleDelete(String path) {
        if (path.startsWith("/api/domain/") || path.startsWith("/api/gameblocker/domain/")) {
            String domain = path.substring(path.lastIndexOf('/') + 1);
            blockerService.removeCustomDomain(domain);
            return jsonOk(config.getCustomDomains());
        }
        return jsonError(404, "Not Found");
    }

    private Map<String, String> parseJson(String json) {
        Map<String, String> map = new HashMap<>();
        if (json == null || json.trim().isEmpty()) {
            return map;
        }
        java.util.regex.Pattern p = java.util.regex.Pattern.compile("\"(\\w+)\"\\s*:\\s*\"?([^\",}\\]]+)\"?");
        java.util.regex.Matcher m = p.matcher(json);
        while (m.find()) {
            map.put(m.group(1), m.group(2));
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
        if (obj == null) return "null";
        if (obj instanceof String) return "\"" + escapeJson((String) obj) + "\"";
        if (obj instanceof Boolean || obj instanceof Number) return obj.toString();
        if (obj instanceof Map) {
            StringBuilder sb = new StringBuilder("{");
            Map<?, ?> map = (Map<?, ?>) obj;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (sb.length() > 1) sb.append(",");
                sb.append("\"").append(entry.getKey()).append("\":").append(toJson(entry.getValue()));
            }
            return sb.append("}").toString();
        }
        if (obj instanceof Collection) {
            StringBuilder sb = new StringBuilder("[");
            for (Object item : (Collection<?>) obj) {
                if (sb.length() > 1) sb.append(",");
                sb.append(toJson(item));
            }
            return sb.append("]").toString();
        }
        return "\"" + escapeJson(obj.toString()) + "\"";
    }

    private String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }
}
