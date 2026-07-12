package com.huawei.gameblocker.platform;

import com.huawei.gameblocker.util.ShellExecutor;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collection;
import java.util.Date;
import java.util.logging.Logger;

/**
 * Debug 固件下的 Shell 回退实现。
 */
public class ShellRouterServiceAdapter implements RouterServiceAdapter {

    private static final Logger LOG = Logger.getLogger(ShellRouterServiceAdapter.class.getName());
    static final String DNSMASQ_CONF = "/data/gameblocker/dnsmasq-gameblocker.conf";
    static final String IPTABLES_CHAIN = "GAMEBLOCKER";

    private final ShellExecutor shell = new ShellExecutor();

    @Override
    public String getBackendName() {
        return "shell";
    }

    @Override
    public boolean applyDnsBlocklist(Collection<String> domains) {
        StringBuilder conf = new StringBuilder();
        conf.append("# Game Blocker DNS rules - auto generated\n");
        conf.append("# Generated at: ").append(new Date()).append("\n\n");

        for (String domain : domains) {
            conf.append("address=/").append(domain).append("/0.0.0.0\n");
            conf.append("address=/").append(domain).append("/::\n");
        }

        try {
            java.io.File confFile = new java.io.File(DNSMASQ_CONF);
            if (confFile.getParentFile() != null) {
                confFile.getParentFile().mkdirs();
            }
            Files.write(confFile.toPath(), conf.toString().getBytes(StandardCharsets.UTF_8));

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

    @Override
    public boolean applyDeviceFilter(boolean blockAllDevices, Collection<String> targetMacs) {
        shell.execute(
                "iptables -N " + IPTABLES_CHAIN + " 2>/dev/null || true",
                "iptables -F " + IPTABLES_CHAIN + " 2>/dev/null || true"
        );

        if (blockAllDevices) {
            shell.execute(
                    "iptables -C FORWARD -j " + IPTABLES_CHAIN + " 2>/dev/null || " +
                            "iptables -I FORWARD 1 -j " + IPTABLES_CHAIN
            );
        } else {
            for (String mac : targetMacs) {
                String normalizedMac = mac.toLowerCase().replace("-", ":");
                shell.execute(
                        "iptables -A " + IPTABLES_CHAIN + " -m mac --mac-source " + normalizedMac + " -j DROP"
                );
            }
        }

        LOG.info("iptables 规则已应用");
        return true;
    }

    @Override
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
}
