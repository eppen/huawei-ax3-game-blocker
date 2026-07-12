package com.huawei.gameblocker.config;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.logging.Logger;

/**
 * 插件配置管理
 */
public class GameBlockerConfig {

    private static final Logger LOG = Logger.getLogger(GameBlockerConfig.class.getName());
    private static final String CONFIG_PATH = "/data/gameblocker/config.properties";

    private boolean enabled = true;
    private boolean blockWebsites = true;
    private boolean blockApps = true;
    private boolean blockAllDevices = true;
    private final Set<String> targetMacs = new HashSet<>();
    private final Set<String> customDomains = new HashSet<>();
    private final Set<String> disabledApps = new HashSet<>();
    private final Set<String> disabledCategories = new HashSet<>();

    public static GameBlockerConfig load() {
        GameBlockerConfig config = new GameBlockerConfig();
        File file = new File(CONFIG_PATH);
        if (!file.exists()) {
            config.save();
            return config;
        }

        Properties props = new Properties();
        try (InputStream in = new FileInputStream(file)) {
            props.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            config.enabled = Boolean.parseBoolean(props.getProperty("enabled", "true"));
            config.blockWebsites = Boolean.parseBoolean(props.getProperty("blockWebsites", "true"));
            config.blockApps = Boolean.parseBoolean(props.getProperty("blockApps", "true"));
            config.blockAllDevices = Boolean.parseBoolean(props.getProperty("blockAllDevices", "true"));
            parseSet(props.getProperty("targetMacs", ""), config.targetMacs);
            parseSet(props.getProperty("customDomains", ""), config.customDomains);
            parseSet(props.getProperty("disabledApps", ""), config.disabledApps);
            parseSet(props.getProperty("disabledCategories", ""), config.disabledCategories);
        } catch (IOException e) {
            LOG.warning("加载配置失败，使用默认配置: " + e.getMessage());
        }
        return config;
    }

    public void save() {
        File file = new File(CONFIG_PATH);
        file.getParentFile().mkdirs();

        Properties props = new Properties();
        props.setProperty("enabled", String.valueOf(enabled));
        props.setProperty("blockWebsites", String.valueOf(blockWebsites));
        props.setProperty("blockApps", String.valueOf(blockApps));
        props.setProperty("blockAllDevices", String.valueOf(blockAllDevices));
        props.setProperty("targetMacs", joinSet(targetMacs));
        props.setProperty("customDomains", joinSet(customDomains));
        props.setProperty("disabledApps", joinSet(disabledApps));
        props.setProperty("disabledCategories", joinSet(disabledCategories));

        try (OutputStream out = new FileOutputStream(file)) {
            props.store(new OutputStreamWriter(out, StandardCharsets.UTF_8), "Game Blocker Config");
        } catch (IOException e) {
            LOG.warning("保存配置失败: " + e.getMessage());
        }
    }

    private static void parseSet(String value, Set<String> target) {
        if (value == null || value.trim().isEmpty()) {
            return;
        }
        for (String item : value.split(",")) {
            String trimmed = item.trim();
            if (!trimmed.isEmpty()) {
                target.add(trimmed);
            }
        }
    }

    private static String joinSet(Set<String> set) {
        StringBuilder sb = new StringBuilder();
        for (String item : set) {
            if (sb.length() > 0) {
                sb.append(",");
            }
            sb.append(item);
        }
        return sb.toString();
    }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public boolean isBlockWebsites() { return blockWebsites; }
    public void setBlockWebsites(boolean blockWebsites) { this.blockWebsites = blockWebsites; }

    public boolean isBlockApps() { return blockApps; }
    public void setBlockApps(boolean blockApps) { this.blockApps = blockApps; }

    public boolean isBlockAllDevices() { return blockAllDevices; }
    public void setBlockAllDevices(boolean blockAllDevices) { this.blockAllDevices = blockAllDevices; }

    public Set<String> getTargetMacs() { return Collections.unmodifiableSet(targetMacs); }
    public void setTargetMacs(Collection<String> macs) {
        targetMacs.clear();
        targetMacs.addAll(macs);
    }

    public Set<String> getCustomDomains() { return Collections.unmodifiableSet(customDomains); }
    public void addCustomDomain(String domain) { customDomains.add(domain); }
    public void removeCustomDomain(String domain) { customDomains.remove(domain); }

    public Set<String> getDisabledApps() { return Collections.unmodifiableSet(disabledApps); }
    public void toggleApp(String appId, boolean disabled) {
        if (disabled) {
            disabledApps.add(appId);
        } else {
            disabledApps.remove(appId);
        }
    }

    public Set<String> getDisabledCategories() { return Collections.unmodifiableSet(disabledCategories); }
    public void toggleCategory(String category, boolean disabled) {
        if (disabled) {
            disabledCategories.add(category);
        } else {
            disabledCategories.remove(category);
        }
    }

    public Map<String, String> toMap() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("enabled", String.valueOf(enabled));
        map.put("blockWebsites", String.valueOf(blockWebsites));
        map.put("blockApps", String.valueOf(blockApps));
        map.put("blockAllDevices", String.valueOf(blockAllDevices));
        map.put("targetMacs", joinSet(targetMacs));
        map.put("customDomains", joinSet(customDomains));
        map.put("disabledApps", joinSet(disabledApps));
        map.put("disabledCategories", joinSet(disabledCategories));
        return map;
    }
}
