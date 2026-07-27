package com.coderonov.serhelp;

import com.jcraft.jsch.*;
import java.io.*;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SshManager {
    private Session session;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public interface ConnectCallback {
        void onConnected();
        void onError(String error);
    }

    public interface CommandCallback {
        void onOutput(String output);
        void onError(String error);
    }

    public boolean isConnected() {
        return session != null && session.isConnected();
    }

    public void connect(String host, int port, String user, String password, ConnectCallback cb) {
        executor.execute(() -> {
            try {
                JSch jsch = new JSch();
                session = jsch.getSession(user, host, port);
                session.setPassword(password);
                Properties config = new Properties();
                config.put("StrictHostKeyChecking", "no");
                session.setConfig(config);
                session.setTimeout(8000);
                session.connect(8000);
                cb.onConnected();
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Connection failed");
            }
        });
    }

    public void executeCommand(String command, CommandCallback cb) {
        executor.execute(() -> {
            if (session == null || !session.isConnected()) {
                cb.onError("Not connected");
                return;
            }
            ChannelExec channel = null;
            try {
                channel = (ChannelExec) session.openChannel("exec");
                channel.setCommand(command);
                channel.setErrStream(null);

                InputStream in = channel.getInputStream();
                InputStream err = channel.getErrStream();
                channel.connect(5000);

                StringBuilder out = new StringBuilder();
                byte[] buf = new byte[4096];
                while (true) {
                    while (in.available() > 0) {
                        int len = in.read(buf);
                        if (len < 0) break;
                        out.append(new String(buf, 0, len));
                    }
                    while (err.available() > 0) {
                        int len = err.read(buf);
                        if (len < 0) break;
                        out.append(new String(buf, 0, len));
                    }
                    if (channel.isClosed()) break;
                    Thread.sleep(50);
                }
                cb.onOutput(out.toString());
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Command failed");
            } finally {
                if (channel != null) try { channel.disconnect(); } catch (Exception ignored) {}
            }
        });
    }

    public static void quickCheck(String host, int port, String user, String password,
                                  String command, CommandCallback cb) {
        new Thread(() -> {
            Session s = null;
            ChannelExec ch = null;
            try {
                JSch jsch = new JSch();
                s = jsch.getSession(user, host, port);
                s.setPassword(password);
                Properties config = new Properties();
                config.put("StrictHostKeyChecking", "no");
                s.setConfig(config);
                s.setTimeout(5000);
                s.connect(5000);

                ch = (ChannelExec) s.openChannel("exec");
                ch.setCommand(command);
                InputStream in = ch.getInputStream();
                ch.connect(3000);

                StringBuilder out = new StringBuilder();
                byte[] buf = new byte[4096];
                while (true) {
                    while (in.available() > 0) {
                        int len = in.read(buf);
                        if (len < 0) break;
                        out.append(new String(buf, 0, len));
                    }
                    if (ch.isClosed()) break;
                    Thread.sleep(50);
                }
                cb.onOutput(out.toString());
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Failed");
            } finally {
                if (ch != null) try { ch.disconnect(); } catch (Exception ignored) {}
                if (s != null) try { s.disconnect(); } catch (Exception ignored) {}
            }
        }).start();
    }

    public void disconnect() {
        if (session != null) {
            try { session.disconnect(); } catch (Exception ignored) {}
            session = null;
        }
    }

    public void shutdown() {
        disconnect();
        executor.shutdownNow();
    }

    public interface ShellCallback {
        void onData(String data);
        void onError(String error);
        void onClosed();
    }

    private ChannelShell shellChannel;
    private OutputStream shellInput;
    private Thread shellReader;

    public boolean isShellOpen() {
        return shellChannel != null && shellChannel.isConnected();
    }

    public void openShell(int cols, int rows, ShellCallback cb) {
        executor.execute(() -> {
            if (session == null || !session.isConnected()) {
                cb.onError("Not connected");
                return;
            }
            try {
                shellChannel = (ChannelShell) session.openChannel("shell");
                shellChannel.setPtyType("xterm-256color", cols, rows, cols * 8, rows * 16);

                final InputStream in = shellChannel.getInputStream();
                shellInput = shellChannel.getOutputStream();
                shellChannel.connect(8000);

                shellReader = new Thread(() -> {
                    byte[] buf = new byte[16384];
                    byte[] pending = new byte[0];
                    try {
                        while (!Thread.currentThread().isInterrupted()) {
                            int avail = in.available();
                            if (avail > 0) {
                                int toRead = Math.min(avail, buf.length);
                                int len = in.read(buf, 0, toRead);
                                if (len < 0) break;

                                byte[] data;
                                if (pending.length > 0) {
                                    data = new byte[pending.length + len];
                                    System.arraycopy(pending, 0, data, 0, pending.length);
                                    System.arraycopy(buf, 0, data, pending.length, len);
                                    pending = new byte[0];
                                } else {
                                    data = new byte[len];
                                    System.arraycopy(buf, 0, data, 0, len);
                                }

                                int safeEnd = utf8SafeEnd(data, data.length);
                                if (safeEnd < data.length) {
                                    pending = new byte[data.length - safeEnd];
                                    System.arraycopy(data, safeEnd, pending, 0, pending.length);
                                }
                                if (safeEnd > 0) {
                                    cb.onData(new String(data, 0, safeEnd, "UTF-8"));
                                }
                            } else {
                                if (shellChannel.isClosed()) break;
                                Thread.sleep(10);
                            }
                        }
                        if (pending.length > 0) {
                            cb.onData(new String(pending, "UTF-8"));
                        }
                        cb.onClosed();
                    } catch (Exception e) {
                        cb.onError(e.getMessage() != null ? e.getMessage() : "Shell read error");
                    }
                }, "ssh-shell-reader");
                shellReader.setDaemon(true);
                shellReader.start();
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Shell open failed");
            }
        });
    }

    public void writeShell(String data) {
        executor.execute(() -> {
            try {
                if (shellInput != null) {
                    shellInput.write(data.getBytes("UTF-8"));
                    shellInput.flush();
                }
            } catch (Exception ignored) {}
        });
    }

    private static int utf8SafeEnd(byte[] data, int len) {
        if (len == 0) return 0;
        for (int back = 1; back <= 4 && back <= len; back++) {
            int i = len - back;
            int b = data[i] & 0xFF;
            if ((b & 0x80) == 0) {
                return (back == 1) ? len : len;
            }
            if ((b & 0xC0) == 0xC0) {
                int expected;
                if      ((b & 0xE0) == 0xC0) expected = 2;
                else if ((b & 0xF0) == 0xE0) expected = 3;
                else if ((b & 0xF8) == 0xF0) expected = 4;
                else return len;
                int have = back;
                if (have >= expected) return len;
                return i;
            }
        }
        return len;
    }

    public void resizeShell(int cols, int rows) {
        if (shellChannel != null) {
            try { shellChannel.setPtySize(cols, rows, cols * 8, rows * 16); } catch (Exception ignored) {}
        }
    }

    public void closeShell() {
        if (shellReader != null) shellReader.interrupt();
        if (shellChannel != null) {
            try { shellChannel.disconnect(); } catch (Exception ignored) {}
            shellChannel = null;
        }
        shellInput = null;
    }
}
