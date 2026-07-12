package com.huawei.gameblocker.platform;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;

import java.lang.reflect.Method;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 通过 OSGi HttpService 注册 H5 静态资源（官方推荐方式之一）。
 */
public class OsgiHttpServiceRegistrar {

    private static final Logger LOG = Logger.getLogger(OsgiHttpServiceRegistrar.class.getName());
    private static final String HTTP_SERVICE_CLASS = "org.osgi.service.http.HttpService";

    private final ClassLoader resourceClassLoader;
    private Object httpRegistration;

    public OsgiHttpServiceRegistrar(ClassLoader resourceClassLoader) {
        this.resourceClassLoader = resourceClassLoader;
    }

    public boolean register(BundleContext context, String alias) {
        try {
            ServiceReference<?> reference = context.getServiceReference(HTTP_SERVICE_CLASS);
            if (reference == null) {
                LOG.info("HttpService 不可用，跳过 H5 静态资源注册");
                return false;
            }

            Object httpService = context.getService(reference);
            if (httpService == null) {
                return false;
            }

            Object httpContext = createResourceHttpContext();
            Method registerResources = httpService.getClass().getMethod(
                    "registerResources",
                    String.class,
                    String.class,
                    Class.forName("org.osgi.service.http.HttpContext")
            );
            registerResources.invoke(httpService, alias, "/www", httpContext);

            httpRegistration = new HttpRegistration(httpService, alias);
            LOG.info("HttpService 已注册 H5 资源: " + alias + " -> /www");
            return true;
        } catch (Exception e) {
            LOG.log(Level.WARNING, "HttpService 注册失败", e);
            return false;
        }
    }

    public void unregister() {
        if (httpRegistration instanceof HttpRegistration) {
            ((HttpRegistration) httpRegistration).unregister();
            httpRegistration = null;
        }
    }

    private Object createResourceHttpContext() throws Exception {
        Class<?> httpContextClass = Class.forName("org.osgi.service.http.HttpContext");
        return ProxyHttpContext.create(resourceClassLoader, httpContextClass);
    }

    private static final class HttpRegistration {

        private final Object httpService;
        private final String alias;

        private HttpRegistration(Object httpService, String alias) {
            this.httpService = httpService;
            this.alias = alias;
        }

        private void unregister() {
            try {
                Method unregister = httpService.getClass().getMethod("unregister", String.class);
                unregister.invoke(httpService, alias);
                LOG.info("HttpService 资源已注销: " + alias);
            } catch (Exception e) {
                LOG.log(Level.FINE, "注销 HttpService 失败", e);
            }
        }
    }

    /**
     * 轻量 HttpContext，从 Bundle 类路径读取 /www 资源。
     */
    private static final class ProxyHttpContext implements java.lang.reflect.InvocationHandler {

        private final ClassLoader classLoader;

        private ProxyHttpContext(ClassLoader classLoader) {
            this.classLoader = classLoader;
        }

        static Object create(ClassLoader classLoader, Class<?> httpContextClass) {
            return java.lang.reflect.Proxy.newProxyInstance(
                    httpContextClass.getClassLoader(),
                    new Class<?>[]{httpContextClass},
                    new ProxyHttpContext(classLoader)
            );
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            String name = method.getName();
            if ("getMIMEType".equals(name)) {
                return mimeType(stringArg(args, 0));
            }
            if ("getResource".equals(name)) {
                return classLoader.getResource("www" + stringArg(args, 0));
            }
            if ("getResourceAsStream".equals(name)) {
                return classLoader.getResourceAsStream("www" + stringArg(args, 0));
            }
            if ("handleSecurity".equals(name)) {
                return true;
            }
            return null;
        }

        private String stringArg(Object[] args, int index) {
            if (args == null || args.length <= index || args[index] == null) {
                return "";
            }
            return String.valueOf(args[index]);
        }

        private String mimeType(String path) {
            if (path.endsWith(".html")) {
                return "text/html";
            }
            if (path.endsWith(".css")) {
                return "text/css";
            }
            if (path.endsWith(".js")) {
                return "application/javascript";
            }
            if (path.endsWith(".json")) {
                return "application/json";
            }
            return "application/octet-stream";
        }
    }
}
