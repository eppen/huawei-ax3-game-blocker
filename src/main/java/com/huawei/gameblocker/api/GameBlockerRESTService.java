package com.huawei.gameblocker.api;

import com.huawei.gameblocker.config.GameBlockerConfig;
import com.huawei.gameblocker.service.BlockerService;

/**
 * REST API 门面，委托给 {@link ApiRequestHandler}。
 */
public class GameBlockerRESTService {

    private final ApiRequestHandler apiHandler;

    public GameBlockerRESTService(BlockerService blockerService, GameBlockerConfig config) {
        this.apiHandler = new ApiRequestHandler(blockerService, config);
    }

    public ApiRequestHandler getApiHandler() {
        return apiHandler;
    }

    public String handleRequest(String method, String path, String body) {
        return apiHandler.handleRequest(method, path, body);
    }
}
