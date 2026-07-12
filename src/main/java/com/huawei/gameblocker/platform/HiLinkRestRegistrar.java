package com.huawei.gameblocker.platform;

import com.huawei.gameblocker.api.ApiRequestHandler;
import org.osgi.framework.BundleContext;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 向 OpenEE 注册 HiLink RESTResource 服务。
 */
public class HiLinkRestRegistrar {

    private static final Logger LOG = Logger.getLogger(HiLinkRestRegistrar.class.getName());
    private static final String REST_RESOURCE_CLASS = "com.huawei.hilink.rest.RESTResource";

    private final ApiRequestHandler apiHandler;
    private Object registration;

    public HiLinkRestRegistrar(ApiRequestHandler apiHandler) {
        this.apiHandler = apiHandler;
    }

    public boolean register(BundleContext context) {
        try {
            Class<?> restResourceClass = Class.forName(REST_RESOURCE_CLASS);
            Object proxy = Proxy.newProxyInstance(
                    restResourceClass.getClassLoader(),
                    new Class<?>[]{restResourceClass},
                    new RestInvocationHandler(apiHandler)
            );

            Dictionary<String, Object> props = new Hashtable<String, Object>();
            props.put("service.name", "GameBlockerREST");
            props.put("service.path", ApiRequestHandler.HILINK_API_PREFIX);
            props.put("path", ApiRequestHandler.HILINK_API_PREFIX);
            props.put("alias", ApiRequestHandler.HILINK_API_PREFIX);

            registration = context.registerService(restResourceClass.getName(), proxy, props);
            LOG.info("HiLink RESTResource 已注册: " + ApiRequestHandler.HILINK_API_PREFIX);
            return true;
        } catch (ClassNotFoundException e) {
            LOG.info("HiLink REST SDK 不可用，跳过 RESTResource 注册");
            return false;
        } catch (Exception e) {
            LOG.log(Level.WARNING, "HiLink RESTResource 注册失败", e);
            return false;
        }
    }

    public void unregister() {
        if (registration != null) {
            try {
                Method unregister = registration.getClass().getMethod("unregister");
                unregister.invoke(registration);
                LOG.info("HiLink RESTResource 已注销");
            } catch (Exception e) {
                LOG.log(Level.FINE, "注销 RESTResource 失败", e);
            } finally {
                registration = null;
            }
        }
    }

    private static final class RestInvocationHandler implements InvocationHandler {

        private final ApiRequestHandler apiHandler;

        private RestInvocationHandler(ApiRequestHandler apiHandler) {
            this.apiHandler = apiHandler;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            String methodName = method.getName();

            if ("toString".equals(methodName)) {
                return "GameBlockerRESTResource";
            }
            if ("hashCode".equals(methodName)) {
                return System.identityHashCode(proxy);
            }
            if ("equals".equals(methodName)) {
                return proxy == args[0];
            }

            String httpMethod = mapHttpMethod(methodName);
            String path = extractPath(args);
            String body = extractBody(args);

            if (httpMethod != null) {
                return apiHandler.handleRequest(httpMethod, path, body);
            }

            if (methodName.equals("handle") || methodName.equals("service") || methodName.equals("execute")) {
                return apiHandler.handleRequest(
                        stringArg(args, 0, "GET"),
                        stringArg(args, 1, ApiRequestHandler.HILINK_API_PREFIX),
                        stringArg(args, 2, "")
                );
            }

            return jsonNotImplemented(methodName);
        }

        private String mapHttpMethod(String methodName) {
            if ("doGet".equals(methodName) || "get".equals(methodName)) {
                return "GET";
            }
            if ("doPost".equals(methodName) || "post".equals(methodName)) {
                return "POST";
            }
            if ("doDelete".equals(methodName) || "delete".equals(methodName)) {
                return "DELETE";
            }
            if ("doPut".equals(methodName) || "put".equals(methodName)) {
                return "POST";
            }
            return null;
        }

        private String extractPath(Object[] args) {
            if (args == null || args.length == 0) {
                return ApiRequestHandler.HILINK_API_PREFIX;
            }
            for (Object arg : args) {
                if (arg instanceof String) {
                    String value = (String) arg;
                    if (value.startsWith("/")) {
                        return value;
                    }
                }
            }
            return ApiRequestHandler.HILINK_API_PREFIX;
        }

        private String extractBody(Object[] args) {
            if (args == null) {
                return "";
            }
            for (int i = args.length - 1; i >= 0; i--) {
                if (args[i] instanceof String) {
                    String value = (String) args[i];
                    if (!value.startsWith("/")) {
                        return value;
                    }
                }
            }
            return "";
        }

        private String stringArg(Object[] args, int index, String defaultValue) {
            if (args == null || args.length <= index || args[index] == null) {
                return defaultValue;
            }
            return String.valueOf(args[index]);
        }

        private String jsonNotImplemented(String methodName) {
            return "{\"code\":501,\"message\":\"Unsupported RESTResource method: " + methodName + "\"}";
        }
    }
}
