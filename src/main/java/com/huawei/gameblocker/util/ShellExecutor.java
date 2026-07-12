package com.huawei.gameblocker.util;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 路由器系统命令执行器（Debug 固件 root 权限）
 */
public class ShellExecutor {

    private static final Logger LOG = Logger.getLogger(ShellExecutor.class.getName());

    public static class Result {
        public final int exitCode;
        public final String output;
        public final String error;

        public Result(int exitCode, String output, String error) {
            this.exitCode = exitCode;
            this.output = output;
            this.error = error;
        }

        public boolean isSuccess() {
            return exitCode == 0;
        }
    }

    public Result execute(String... commands) {
        if (commands.length == 0) {
            return new Result(0, "", "");
        }

        StringBuilder script = new StringBuilder();
        for (String cmd : commands) {
            script.append(cmd).append("\n");
        }

        try {
            ProcessBuilder pb = new ProcessBuilder("sh", "-c", script.toString());
            pb.redirectErrorStream(false);
            Process process = pb.start();

            String output = readStream(process.getInputStream());
            String error = readStream(process.getErrorStream());
            int exitCode = process.waitFor();

            if (exitCode != 0) {
                LOG.log(Level.WARNING, "命令执行失败(exit=" + exitCode + "): " + script);
            }
            return new Result(exitCode, output, error);
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "命令执行异常: " + script, e);
            return new Result(-1, "", e.getMessage());
        }
    }

    public Result executeSingle(String command) {
        try {
            ProcessBuilder pb = new ProcessBuilder("sh", "-c", command);
            Process process = pb.start();

            String output = readStream(process.getInputStream());
            String error = readStream(process.getErrorStream());
            int exitCode = process.waitFor();

            return new Result(exitCode, output.trim(), error.trim());
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "命令执行异常: " + command, e);
            return new Result(-1, "", e.getMessage());
        }
    }

    private String readStream(java.io.InputStream stream) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (sb.length() > 0) {
                    sb.append("\n");
                }
                sb.append(line);
            }
        }
        return sb.toString();
    }

    public List<String> executeLines(String command) {
        Result result = executeSingle(command);
        List<String> lines = new ArrayList<>();
        if (result.output.isEmpty()) {
            return lines;
        }
        for (String line : result.output.split("\n")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                lines.add(trimmed);
            }
        }
        return lines;
    }
}
