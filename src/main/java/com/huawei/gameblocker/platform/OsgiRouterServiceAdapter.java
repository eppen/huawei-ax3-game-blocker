package com.huawei.gameblocker.platform;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 通过 OSGi 查找 RouterService，可用时优先调用官方接口，否则回退 Shell。
 */
public class OsgiRouterServiceAdapter implements RouterServiceAdapter {

    private static final Logger LOG = Logger.getLogger(OsgiRouterServiceAdapter.class.getName());

    private static final String[] ROUTER_SERVICE_CLASSES = {
            "com.huawei.hilink.routerservice.RouterService",
            "com.huawei.hilink.coreapi.routerservice.RouterService",
            "com.huawei.routerservice.RouterService"
    };

    private final RouterServiceAdapter fallback;
    private final Object routerService;
    private final String serviceClassName;

    public OsgiRouterServiceAdapter(BundleContext context) {
        this.fallback = new ShellRouterServiceAdapter();
        Object service = null;
        String resolvedClass = null;

        for (String className : ROUTER_SERVICE_CLASSES) {
            try {
                ServiceReference<?> reference = context.getServiceReference(className);
                if (reference != null) {
                    service = context.getService(reference);
                    if (service != null) {
                        resolvedClass = className;
                        break;
                    }
                }
            } catch (Exception ignored) {
                // 尝试下一个候选服务名
            }
        }

        this.routerService = service;
        this.serviceClassName = resolvedClass;

        if (service != null) {
            LOG.info("已绑定 RouterService: " + resolvedClass);
        } else {
            LOG.info("未找到 RouterService，使用 Shell 回退");
        }
    }

    @Override
    public String getBackendName() {
        return routerService != null ? "routerservice:" + serviceClassName : fallback.getBackendName();
    }

    @Override
    public boolean applyDnsBlocklist(Collection<String> domains) {
        if (tryInvokeBoolean("applyDnsBlocklist", domains)
                || tryInvokeBoolean("setDnsBlockList", domains)
                || tryInvokeBoolean("updateDnsFilter", domains)) {
            LOG.info("RouterService 已应用 DNS 规则");
            return true;
        }
        return fallback.applyDnsBlocklist(domains);
    }

    @Override
    public boolean applyDeviceFilter(boolean blockAllDevices, Collection<String> targetMacs) {
        if (tryInvokeBoolean("applyDeviceFilter", blockAllDevices, targetMacs)
                || tryInvokeBoolean("setMacFilter", blockAllDevices, targetMacs)) {
            LOG.info("RouterService 已应用设备过滤规则");
            return true;
        }
        return fallback.applyDeviceFilter(blockAllDevices, targetMacs);
    }

    @Override
    public void removeAllRules() {
        if (tryInvokeVoid("removeAllRules") || tryInvokeVoid("clearDnsBlocklist")) {
            LOG.info("RouterService 已清除规则");
            return;
        }
        fallback.removeAllRules();
    }

    private boolean tryInvokeBoolean(String methodName, Object... args) {
        if (routerService == null) {
            return false;
        }
        try {
            Method method = findMethod(methodName, args);
            if (method == null) {
                return false;
            }
            Object result = method.invoke(routerService, args);
            return !(result instanceof Boolean) || (Boolean) result;
        } catch (Exception e) {
            LOG.log(Level.FINE, "RouterService." + methodName + " 不可用: " + e.getMessage());
            return false;
        }
    }

    private boolean tryInvokeVoid(String methodName) {
        if (routerService == null) {
            return false;
        }
        try {
            Method method = routerService.getClass().getMethod(methodName);
            method.invoke(routerService);
            return true;
        } catch (Exception e) {
            LOG.log(Level.FINE, "RouterService." + methodName + " 不可用: " + e.getMessage());
            return false;
        }
    }

    private Method findMethod(String methodName, Object... args) {
        Method[] methods = routerService.getClass().getMethods();
        for (Method method : methods) {
            if (!method.getName().equals(methodName)) {
                continue;
            }
            if (method.getParameterTypes().length == args.length) {
                return method;
            }
        }
        return null;
    }
}
