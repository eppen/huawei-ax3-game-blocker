package com.huawei.gameblocker;

import com.huawei.gameblocker.api.GameBlockerRESTService;
import com.huawei.gameblocker.config.GameBlockerConfig;
import com.huawei.gameblocker.filter.GameRuleEngine;
import com.huawei.gameblocker.service.BlockerService;
import com.huawei.gameblocker.util.HttpServer;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 游戏拦截插件入口
 * 适配华为路由 AX3 Pro new (OpenEE + OSGI)
 */
public class Activator implements BundleActivator {

    private static final Logger LOG = Logger.getLogger(Activator.class.getName());
    private static final int WEB_PORT = 22880;

    private BlockerService blockerService;
    private HttpServer httpServer;
    private GameBlockerRESTService restService;

    @Override
    public void start(BundleContext context) {
        LOG.info("游戏拦截插件启动中...");

        try {
            GameBlockerConfig config = GameBlockerConfig.load();
            GameRuleEngine ruleEngine = new GameRuleEngine(config);
            blockerService = new BlockerService(config, ruleEngine);

            if (config.isEnabled()) {
                blockerService.applyRules();
            }

            restService = new GameBlockerRESTService(blockerService, config);
            restService.register(context);

            httpServer = new HttpServer(WEB_PORT, blockerService);
            httpServer.start();

            LOG.info("游戏拦截插件已启动，管理界面端口: " + WEB_PORT);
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
        if (restService != null) {
            restService.unregister(context);
        }
        if (blockerService != null) {
            blockerService.removeRules();
        }

        LOG.info("游戏拦截插件已停止");
    }
}
