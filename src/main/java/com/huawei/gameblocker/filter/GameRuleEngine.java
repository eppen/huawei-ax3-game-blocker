package com.huawei.gameblocker.filter;

import com.huawei.gameblocker.config.GameBlockerConfig;
import com.huawei.gameblocker.data.GameBlockList;
import com.huawei.gameblocker.util.ShellExecutor;

import java.util.*;
import java.util.logging.Logger;

/**
 * 游戏拦截规则引擎
 */
public class GameRuleEngine {

    private static final Logger LOG = Logger.getLogger(GameRuleEngine.class.getName());
    private static final String DNSMASQ_CONF = "/data/gameblocker/dnsmasq-gameblocker.conf";
    private static final String IPTABLES_CHAIN = "GAMEBLOCKER";

    private final GameBlockList blockList;
    private final ShellExecutor shell;

    public GameRuleEngine(GameBlockerConfig config) {
        this.blockList = GameBlockList.load();
        this.shell = new ShellExecutor();
    }

    /**
     * 根据当前配置计算需要拦截的域名列表
     */
    public Set<String> computeBlockedDomains(GameBlockerConfig config) {
        Set<String> domains = new LinkedHashSet<>();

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

    /**
     * 应用 DNS 黑名单规则（dnsmasq address 指向 0.0.0.0）
     */
    public boolean applyDnsRules(Set<String> domains) {
        StringBuilder conf = new StringBuilder();
        conf.append("# Game Blocker DNS rules - auto generated\n");
        conf.append("# Generated at: ").append(new Date()).append("\n\n");

        for (String domain : domains) {
            conf.append("address=/").append(domain).append("/0.0.0.0\n");
            conf.append("address=/").append(domain).append("/::\n");
        }

        try {
            java.io.File confFile = new java.io.File(DNSMASQ_CONF);
            confFile.getParentFile().mkdirs();
            java.nio.file.Files.write(confFile.toPath(), conf.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));

            shell.execute(
                    "grep -q 'conf-file=" + DNSMASQ_CONF + "' /etc/dnsmasq.conf 2>/dev/null || " +
                            "echo 'conf-file=" + DNSMASQ_CONF + "' >> /etc/dnsmasq.conf",
                    "killall -HUP dnsmasq 2>/dev/null || /etc/init.d/dnsmasq restart 2>/dev/null || true"
            );

            LOG.info("DNS 黑名单已应用，共 " + domains.size() + " 个域名");
            return true;
        } catch (Exception e) {
            LOG.warning("应用 DNS 规则失败: " + e.getMessage());
            return false;
        }
    }

    /**
     * 应用 iptables 规则（按 MAC 地址定向拦截）
     */
    public boolean applyIptablesRules(GameBlockerConfig config, Set<String> domains) {
        shell.execute(
                "iptables -N " + IPTABLES_CHAIN + " 2>/dev/null || true",
                "iptables -F " + IPTABLES_CHAIN + " 2>/dev/null || true"
        );

        if (config.isBlockAllDevices()) {
            shell.execute(
                    "iptables -C FORWARD -j " + IPTABLES_CHAIN + " 2>/dev/null || " +
                            "iptables -I FORWARD 1 -j " + IPTABLES_CHAIN
            );
        } else {
            for (String mac : config.getTargetMacs()) {
                String normalizedMac = mac.toLowerCase().replace("-", ":");
                shell.execute(
                        "iptables -A " + IPTABLES_CHAIN + " -m mac --mac-source " + normalizedMac + " -j DROP"
                );
            }
        }

        LOG.info("iptables 规则已应用");
        return true;
    }

    /**
     * 清除所有拦截规则
     */
    public void removeAllRules() {
        shell.execute(
                "iptables -D FORWARD -j " + IPTABLES_CHAIN + " 2>/dev/null || true",
                "iptables -F " + IPTABLES_CHAIN + " 2>/dev/null || true",
                "iptables -X " + IPTABLES_CHAIN + " 2>/dev/null || true",
                "sed -i '/conf-file=" + DNSMASQ_CONF.replace("/", "\\/") + "/d' /etc/dnsmasq.conf 2>/dev/null || true",
                "rm -f " + DNSMASQ_CONF,
                "killall -HUP dnsmasq 2>/dev/null || true"
        );
        LOG.info("所有拦截规则已清除");
    }

    public GameBlockList getBlockList() {
        return blockList;
    }

    public int getBlockedDomainCount(GameBlockerConfig config) {
        return computeBlockedDomains(config).size();
    }
}
