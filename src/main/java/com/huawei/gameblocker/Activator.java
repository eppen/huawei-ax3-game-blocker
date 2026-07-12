package com.huawei.gameblocker;

import com.huawei.gameblocker.api.ApiRequestHandler;
import com.huawei.gameblocker.config.GameBlockerConfig;
import com.huawei.gameblocker.filter.GameRuleEngine;
import com.huawei.gameblocker.platform.OsgiRouterServiceAdapter;
import com.huawei.gameblocker.platform.PlatformBootstrap;
import com.huawei.gameblocker.service.BlockerService;
import com.huawei.gameblocker.util.HttpServer;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 游戏拦截插件入口，按 OpenEE 规范接入 RouterService / HiLink REST / HttpService。
 */
public class Activator implements BundleActivator {

    private static final Logger LOG = Logger.getLogger(Activator.class.getName());
    private static final int WEB_PORT = 22880;

    private BlockerService blockerService;
    private HttpServer httpServer;
    private PlatformBootstrap platformBootstrap;

    @Override
    public void start(BundleContext context) {
        LOG.info("游戏拦截插件启动中...");

        try {
            GameBlockerConfig config = GameBlockerConfig.load();
            OsgiRouterServiceAdapter routerServiceAdapter = new OsgiRouterServiceAdapter(context);
            GameRuleEngine ruleEngine = new GameRuleEngine(routerServiceAdapter);
            blockerService = new BlockerService(config, ruleEngine);

            if (config.isEnabled()) {
                blockerService.applyRules();
            }

            ApiRequestHandler apiHandler = new ApiRequestHandler(blockerService, config);
            platformBootstrap = new PlatformBootstrap(apiHandler, context);
            platformBootstrap.start(context);

            httpServer = new HttpServer(WEB_PORT, apiHandler);
            httpServer.start();

            LOG.info("游戏拦截插件已启动"
                    + " | 后端: " + ruleEngine.getRouterBackend()
                    + " | 本地管理: http://<路由器IP>:" + WEB_PORT
                    + " | HiLink H5: " + PlatformBootstrap.H5_ALIAS);
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "游戏拦截插件启动失败", e);
        }
    }

    @Override
    public void stop(BundleContext context) {
        LOG.info("游戏拦截插件停止中...");

        if (httpServer != null) {
            httpServer.shutdown();
        }
        if (platformBootstrap != null) {
            platformBootstrap.stop();
        }
        if (blockerService != null) {
            blockerService.removeRules();
        }

        LOG.info("游戏拦截插件已停止");
    }
}
