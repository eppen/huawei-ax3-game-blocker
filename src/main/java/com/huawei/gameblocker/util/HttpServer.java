package com.huawei.gameblocker.util;

import com.huawei.gameblocker.api.ApiRequestHandler;

import javax.activation.MimetypesFileTypeMap;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 本地 HTTP 服务：Debug 直连管理入口，与 HiLink REST / HttpService 并存。
 */
public class HttpServer extends Thread {

    private static final Logger LOG = Logger.getLogger(HttpServer.class.getName());
    private static final MimetypesFileTypeMap MIME_MAP = new MimetypesFileTypeMap();

    static {
        MIME_MAP.addMimeTypes("text/css css");
        MIME_MAP.addMimeTypes("application/javascript js");
        MIME_MAP.addMimeTypes("text/html html htm");
        MIME_MAP.addMimeTypes("application/json json");
    }

    private final int port;
    private final ApiRequestHandler apiHandler;
    private ServerSocket serverSocket;
    private volatile boolean running = true;

    public HttpServer(int port, ApiRequestHandler apiHandler) {
        this.port = port;
        this.apiHandler = apiHandler;
        setName("GameBlocker-HttpServer");
        setDaemon(true);
    }

    @Override
    public void run() {
        try {
            serverSocket = new ServerSocket(port);
            LOG.info("HTTP 服务监听端口: " + port);
            while (running) {
                try {
                    Socket socket = serverSocket.accept();
                    handleRequest(socket);
                    socket.close();
                } catch (SocketException e) {
                    if (running) {
                        LOG.log(Level.WARNING, "Socket 异常", e);
                    }
                }
            }
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "HTTP 服务启动失败", e);
        }
    }

    public void shutdown() {
        running = false;
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException e) {
                LOG.log(Level.WARNING, "关闭 HTTP 服务失败", e);
            }
        }
    }

    private void handleRequest(Socket socket) {
        try {
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

            String requestLine = reader.readLine();
            if (requestLine == null || requestLine.isEmpty()) {
                return;
            }

            String[] parts = requestLine.split(" ");
            String method = parts[0];
            String path = parts.length > 1 ? URLDecoder.decode(parts[1], "UTF-8") : "/";

            StringBuilder body = new StringBuilder();
            String line;
            int contentLength = 0;
            while ((line = reader.readLine()) != null && !line.isEmpty()) {
                if (line.toLowerCase().startsWith("content-length:")) {
                    contentLength = Integer.parseInt(line.substring(15).trim());
                }
            }
            if (contentLength > 0) {
                char[] buf = new char[contentLength];
                reader.read(buf, 0, contentLength);
                body.append(buf);
            }

            OutputStream out = socket.getOutputStream();

            if ("OPTIONS".equalsIgnoreCase(method)) {
                writeResponse(out, 204, "text/plain", "");
                return;
            }

            if (path.startsWith("/api/") || path.startsWith(ApiRequestHandler.HILINK_API_PREFIX)) {
                handleApi(out, method, path, body.toString());
            } else {
                serveStatic(out, path);
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "处理请求失败", e);
        }
    }

    private void handleApi(OutputStream out, String method, String path, String body) throws IOException {
        String response = apiHandler.handleRequest(method, path, body);
        writeResponse(out, 200, "application/json", response);
    }

    private void serveStatic(OutputStream out, String path) throws IOException {
        if ("/".equals(path)) {
            path = "/index.html";
        }

        InputStream resource = getClass().getResourceAsStream("/www" + path);
        if (resource == null) {
            resource = loadFromFilesystem(path);
        }

        if (resource == null) {
            writeResponse(out, 404, "text/plain", "Not Found");
            return;
        }

        String contentType = MIME_MAP.getContentType(path);
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] tmp = new byte[4096];
        int len;
        while ((len = resource.read(tmp)) != -1) {
            buf.write(tmp, 0, len);
        }
        resource.close();
        writeResponse(out, 200, contentType, buf.toByteArray());
    }

    private InputStream loadFromFilesystem(String path) {
        String[] candidates = {
                "www" + path,
                System.getProperty("user.dir") + "/www" + path
        };
        for (String candidate : candidates) {
            File file = new File(candidate);
            if (file.exists() && file.isFile()) {
                try {
                    return new FileInputStream(file);
                } catch (FileNotFoundException ignored) {
                }
            }
        }
        return null;
    }

    private void writeResponse(OutputStream out, int status, String contentType, String body) throws IOException {
        writeResponse(out, status, contentType, body.getBytes(StandardCharsets.UTF_8));
    }

    private void writeResponse(OutputStream out, int status, String contentType, byte[] body) throws IOException {
        String statusText;
        if (status == 200) {
            statusText = "OK";
        } else if (status == 204) {
            statusText = "No Content";
        } else if (status == 404) {
            statusText = "Not Found";
        } else {
            statusText = "Error";
        }

        String header = "HTTP/1.1 " + status + " " + statusText + "\r\n" +
                "Content-Type: " + contentType + "; charset=utf-8\r\n" +
                "Content-Length: " + body.length + "\r\n" +
                "Access-Control-Allow-Origin: *\r\n" +
                "Access-Control-Allow-Methods: GET, POST, DELETE, OPTIONS\r\n" +
                "Connection: close\r\n\r\n";
        out.write(header.getBytes(StandardCharsets.UTF_8));
        out.write(body);
        out.flush();
    }
}
