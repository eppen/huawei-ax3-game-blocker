package com.huawei.gameblocker.data;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 游戏黑名单数据加载器
 */
public class GameBlockList {

    private static final Logger LOG = Logger.getLogger(GameBlockList.class.getName());
    private static final Pattern CATEGORY_PATTERN = Pattern.compile(
            "\"(\\w+)\"\\s*:\\s*\\{[^}]*\"name\"\\s*:\\s*\"([^\"]+)\"[^}]*\"domains\"\\s*:\\s*\\[([^\\]]*)\\]",
            Pattern.DOTALL
    );
    private static final Pattern APP_PATTERN = Pattern.compile(
            "\\{[^}]*\"id\"\\s*:\\s*\"([^\"]+)\"[^}]*\"name\"\\s*:\\s*\"([^\"]+)\"[^}]*\"package\"\\s*:\\s*\"([^\"]+)\"[^}]*\"domains\"\\s*:\\s*\\[([^\\]]*)\\][^}]*\\}",
            Pattern.DOTALL
    );
    private static final Pattern STRING_PATTERN = Pattern.compile("\"([^\"]+)\"");

    private final Map<String, CategoryInfo> categories = new LinkedHashMap<>();
    private final List<AppInfo> apps = new ArrayList<>();

    public static GameBlockList load() {
        GameBlockList list = new GameBlockList();
        list.loadDomains();
        list.loadApps();
        return list;
    }

    private void loadDomains() {
        String json = readResource("/blocklist/domains.json");
        if (json == null) {
            return;
        }

        Matcher matcher = CATEGORY_PATTERN.matcher(json);
        while (matcher.find()) {
            String id = matcher.group(1);
            String name = matcher.group(2);
            List<String> domains = extractStrings(matcher.group(3));
            categories.put(id, new CategoryInfo(id, name, domains));
        }
    }

    private void loadApps() {
        String json = readResource("/blocklist/apps.json");
        if (json == null) {
            return;
        }

        Matcher matcher = APP_PATTERN.matcher(json);
        while (matcher.find()) {
            apps.add(new AppInfo(
                    matcher.group(1),
                    matcher.group(2),
                    matcher.group(3),
                    extractStrings(matcher.group(4))
            ));
        }
    }

    private List<String> extractStrings(String arrayContent) {
        List<String> result = new ArrayList<>();
        Matcher m = STRING_PATTERN.matcher(arrayContent);
        while (m.find()) {
            result.add(m.group(1));
        }
        return result;
    }

    private String readResource(String path) {
        try (InputStream in = getClass().getResourceAsStream(path)) {
            if (in == null) {
                LOG.warning("资源文件不存在: " + path);
                return null;
            }
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] tmp = new byte[4096];
            int len;
            while ((len = in.read(tmp)) != -1) {
                buf.write(tmp, 0, len);
            }
            return new String(buf.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOG.warning("读取资源失败: " + path + " - " + e.getMessage());
            return null;
        }
    }

    public Map<String, CategoryInfo> getCategories() {
        return Collections.unmodifiableMap(categories);
    }

    public List<AppInfo> getApps() {
        return Collections.unmodifiableList(apps);
    }

    public Set<String> getAllDomains() {
        Set<String> domains = new LinkedHashSet<>();
        for (CategoryInfo cat : categories.values()) {
            domains.addAll(cat.domains);
        }
        for (AppInfo app : apps) {
            domains.addAll(app.domains);
        }
        return domains;
    }

    public static class CategoryInfo {
        public final String id;
        public final String name;
        public final List<String> domains;

        public CategoryInfo(String id, String name, List<String> domains) {
            this.id = id;
            this.name = name;
            this.domains = domains;
        }
    }

    public static class AppInfo {
        public final String id;
        public final String name;
        public final String packageName;
        public final List<String> domains;

        public AppInfo(String id, String name, String packageName, List<String> domains) {
            this.id = id;
            this.name = name;
            this.packageName = packageName;
            this.domains = domains;
        }
    }
}
