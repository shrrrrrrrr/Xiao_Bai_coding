package com.xiaobai.ide.core;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * 轻量日志。
 *
 * <p>控制台输出用于开发调试，同时按行追加到
 * {@code ~/.xiaobai-ide/logs/ide.log}，界面上的"事件日志"工具窗口通过
 * {@link #addSink(Consumer)} 订阅同一份内容。</p>
 */
public final class Log {

    private static final CopyOnWriteArrayList<Consumer<String>> SINKS =
            new CopyOnWriteArrayList<Consumer<String>>();
    private static final SimpleDateFormat TS = new SimpleDateFormat("HH:mm:ss.SSS");

    private static volatile Path logFile;

    private Log() {
    }

    static {
        try {
            Path dir = Paths.get(System.getProperty("user.home"), ".xiaobai-ide", "logs");
            Files.createDirectories(dir);
            logFile = dir.resolve("ide.log");
        } catch (Exception e) {
            logFile = null;
        }
    }

    public static void addSink(Consumer<String> sink) {
        SINKS.add(sink);
    }

    public static void removeSink(Consumer<String> sink) {
        SINKS.remove(sink);
    }

    public static void info(String message) {
        write("INFO ", message, null);
    }

    public static void warn(String message) {
        write("WARN ", message, null);
    }

    public static void error(String message) {
        write("ERROR", message, null);
    }

    public static void error(String message, Throwable t) {
        write("ERROR", message, t);
    }

    private static void write(String level, String message, Throwable t) {
        String line = "[" + TS.format(new Date()) + "] " + level + " " + message;
        System.out.println(line);
        System.out.flush();
        if (t != null) {
            StringWriter sw = new StringWriter();
            t.printStackTrace(new PrintWriter(sw));
            System.out.println(sw);
        }
        for (Consumer<String> sink : SINKS) {
            try {
                sink.accept(line);
            } catch (RuntimeException ignored) {
                // 日志消费者异常不得影响主流程
            }
        }
        if (logFile != null) {
            try {
                StringBuilder sb = new StringBuilder(line).append(System.lineSeparator());
                if (t != null) {
                    StringWriter sw = new StringWriter();
                    t.printStackTrace(new PrintWriter(sw));
                    sb.append(sw);
                }
                Files.write(logFile, sb.toString().getBytes(StandardCharsets.UTF_8),
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException ignored) {
                // 日志失败不影响主流程
            }
        }
    }
}
