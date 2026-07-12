package com.huawei.gameblocker.platform;

import java.util.Collection;

/**
 * 路由器原生能力抽象，优先通过 OpenEE RouterService 调用，不可用时回退 Shell。
 */
public interface RouterServiceAdapter {

    String getBackendName();

    boolean applyDnsBlocklist(Collection<String> domains);

    boolean applyDeviceFilter(boolean blockAllDevices, Collection<String> targetMacs);

    void removeAllRules();
}
