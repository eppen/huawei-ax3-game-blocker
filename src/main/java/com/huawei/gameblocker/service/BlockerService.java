package com.huawei.gameblocker.service;

import com.huawei.gameblocker.config.GameBlockerConfig;
import com.huawei.gameblocker.data.GameBlockList;
import com.huawei.gameblocker.filter.GameRuleEngine;

import java.util.*;
import java.util.logging.Logger;

/**
 * 游戏拦截核心服务
 */
public class BlockerService {

    private static final Logger LOG = Logger.getLogger(BlockerService.class.getName());

    private final GameBlockerConfig config;
    private final GameRuleEngine ruleEngine;
    private boolean rulesApplied = false;

    public BlockerService(GameBlockerConfig config, GameRuleEngine ruleEngine) {
        this.config = config;
        this.ruleEngine = ruleEngine;
    }

    public void applyRules() {
        if (!config.isEnabled()) {
            removeRules();
            return;
        }

        Set<String> domains = ruleEngine.computeBlockedDomains(config);
        if (domains.isEmpty()) {
            LOG.warning("没有需要拦截的域名");
            return;
        }

        ruleEngine.applyDnsRules(domains);
        ruleEngine.applyIptablesRules(config, domains);
        rulesApplied = true;
        LOG.info("游戏拦截规则已生效，拦截 " + domains.size() + " 个域名");
    }

    public void removeRules() {
        ruleEngine.removeAllRules();
        rulesApplied = false;
    }

    public void toggleEnabled(boolean enabled) {
        config.setEnabled(enabled);
        config.save();
        if (enabled) {
            applyRules();
        } else {
            removeRules();
        }
    }

    public void updateConfig(Map<String, String> updates) {
        if (updates.containsKey("enabled")) {
            config.setEnabled(Boolean.parseBoolean(updates.get("enabled")));
        }
        if (updates.containsKey("blockWebsites")) {
            config.setBlockWebsites(Boolean.parseBoolean(updates.get("blockWebsites")));
        }
        if (updates.containsKey("blockApps")) {
            config.setBlockApps(Boolean.parseBoolean(updates.get("blockApps")));
        }
        if (updates.containsKey("blockAllDevices")) {
            config.setBlockAllDevices(Boolean.parseBoolean(updates.get("blockAllDevices")));
        }
        config.save();
        applyRules();
    }

    public void toggleApp(String appId, boolean block) {
        config.toggleApp(appId, !block);
        config.save();
        applyRules();
    }

    public void toggleCategory(String categoryId, boolean block) {
        config.toggleCategory(categoryId, !block);
        config.save();
        applyRules();
    }

    public void addCustomDomain(String domain) {
        String cleaned = domain.trim().toLowerCase()
                .replace("http://", "")
                .replace("https://", "")
                .replaceAll("/.*", "");
        if (!cleaned.isEmpty()) {
            config.addCustomDomain(cleaned);
            config.save();
            applyRules();
        }
    }

    public void removeCustomDomain(String domain) {
        config.removeCustomDomain(domain);
        config.save();
        applyRules();
    }

    public Map<String, Object> getStatus() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("enabled", config.isEnabled());
        status.put("rulesApplied", rulesApplied);
        status.put("blockWebsites", config.isBlockWebsites());
        status.put("blockApps", config.isBlockApps());
        status.put("blockAllDevices", config.isBlockAllDevices());
        status.put("blockedDomainCount", ruleEngine.getBlockedDomainCount(config));
        status.put("customDomainCount", config.getCustomDomains().size());
        status.put("routerBackend", ruleEngine.getRouterBackend());
        return status;
    }

    public List<Map<String, Object>> getAppList() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (GameBlockList.AppInfo app : ruleEngine.getBlockList().getApps()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", app.id);
            item.put("name", app.name);
            item.put("package", app.packageName);
            item.put("domainCount", app.domains.size());
            item.put("blocked", !config.getDisabledApps().contains(app.id));
            list.add(item);
        }
        return list;
    }

    public List<Map<String, Object>> getCategoryList() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (GameBlockList.CategoryInfo cat : ruleEngine.getBlockList().getCategories().values()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", cat.id);
            item.put("name", cat.name);
            item.put("domainCount", cat.domains.size());
            item.put("blocked", !config.getDisabledCategories().contains(cat.id));
            list.add(item);
        }
        return list;
    }

    public GameBlockerConfig getConfig() {
        return config;
    }
}
