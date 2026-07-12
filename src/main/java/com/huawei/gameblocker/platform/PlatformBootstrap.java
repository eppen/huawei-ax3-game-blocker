package com.huawei.gameblocker.platform;

import com.huawei.gameblocker.api.ApiRequestHandler;
import org.osgi.framework.BundleContext;

import java.util.logging.Logger;

/**
 * 平台服务启动器：HiLink REST + HttpService。
 */
public class PlatformBootstrap {

    private static final Logger LOG = Logger.getLogger(PlatformBootstrap.class.getName());
    public static final String H5_ALIAS = "/gameblocker";

    private final HiLinkRestRegistrar hiLinkRestRegistrar;
    private final OsgiHttpServiceRegistrar httpServiceRegistrar;

    private boolean hiLinkRestRegistered;
    private boolean httpServiceRegistered;

    public PlatformBootstrap(ApiRequestHandler apiHandler, BundleContext context) {
        this.hiLinkRestRegistrar = new HiLinkRestRegistrar(apiHandler);
        this.httpServiceRegistrar = new OsgiHttpServiceRegistrar(getClass().getClassLoader());
    }

    public void start(BundleContext context) {
        hiLinkRestRegistered = hiLinkRestRegistrar.register(context);
        httpServiceRegistered = httpServiceRegistrar.register(context, H5_ALIAS);

        LOG.info("HiLink REST: " + (hiLinkRestRegistered ? "已注册" : "未注册")
                + ", HttpService H5: " + (httpServiceRegistered ? "已注册" : "未注册"));
    }

    public void stop() {
        hiLinkRestRegistrar.unregister();
        httpServiceRegistrar.unregister();
    }

    public boolean isHiLinkRestRegistered() {
        return hiLinkRestRegistered;
    }

    public boolean isHttpServiceRegistered() {
        return httpServiceRegistered;
    }
}
