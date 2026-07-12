package com.huawei.gameblocker.filter;

import com.huawei.gameblocker.config.GameBlockerConfig;
import com.huawei.gameblocker.data.GameBlockList;
import com.huawei.gameblocker.platform.RouterServiceAdapter;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/**
 * 游戏拦截规则引擎，通过 RouterServiceAdapter 应用 DNS/防火墙规则。
 */
public class GameRuleEngine {

    private static final Logger LOG = Logger.getLogger(GameRuleEngine.class.getName());

    private final GameBlockList blockList;
    private final RouterServiceAdapter routerService;

    public GameRuleEngine(RouterServiceAdapter routerService) {
        this.blockList = GameBlockList.load();
        this.routerService = routerService;
    }

    public Set<String> computeBlockedDomains(GameBlockerConfig config) {
        Set<String> domains = new LinkedHashSet<String>();

        if (config.isBlockWebsites()) {
            for (Map.Entry<String, GameBlockList.CategoryInfo> entry : blockList.getCategories().entrySet()) {
                if (!config.getDisabledCategories().contains(entry.getKey())) {
                    domains.addAll(entry.getValue().domains);
                }
            }
        }

        if (config.isBlockApps()) {
            for (GameBlockList.AppInfo app : blockList.getApps()) {
                if (!config.getDisabledApps().contains(app.id)) {
                    domains.addAll(app.domains);
                }
            }
        }

        domains.addAll(config.getCustomDomains());
        return domains;
    }

    public boolean applyDnsRules(Set<String> domains) {
        return routerService.applyDnsBlocklist(domains);
    }

    public boolean applyIptablesRules(GameBlockerConfig config, Set<String> domains) {
        return routerService.applyDeviceFilter(config.isBlockAllDevices(), config.getTargetMacs());
    }

    public void removeAllRules() {
        routerService.removeAllRules();
    }

    public GameBlockList getBlockList() {
        return blockList;
    }

    public String getRouterBackend() {
        return routerService.getBackendName();
    }

    public int getBlockedDomainCount(GameBlockerConfig config) {
        return computeBlockedDomains(config).size();
    }
}
