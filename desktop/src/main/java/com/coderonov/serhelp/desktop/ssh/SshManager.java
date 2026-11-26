package com.coderonov.serhelp.desktop.ssh;

import com.jcraft.jsch.ChannelExec;
import com.jcraft.jsch.ChannelShell;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.UIKeyboardInteractive;
import com.jcraft.jsch.UserInfo;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SshManager {
    private Session session;
    private final ExecutorService executor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "ssh-worker");
        t.setDaemon(true);
        return t;
    });
    private static final ExecutorService QUICK_CHECK_EXECUTOR = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "ssh-quick-check");
        t.setDaemon(true);
        return t;
    });

    public interface ConnectCallback {
        void onConnected();
        void onError(String error);
    }

    public interface CommandCallback {
        void onOutput(String output);
        void onError(String error);
    }

    public interface ShellCallback {
        void onData(String data);
        void onError(String error);
        void onClosed();
    }

    private ChannelShell shellChannel;
    private OutputStream shellInput;
    private Thread shellReader;

    public boolean isConnected() {
        return session != null && session.isConnected();
    }

    private static Session createConfiguredSession(String host, int port, String user, String password, int timeoutMs) throws Exception {
        JSch jsch = new JSch();
        Session s = jsch.getSession(user, host, port);
        if (password != null && !password.isEmpty()) {
            s.setPassword(password);
        }
        Properties config = new Properties();
        config.put("StrictHostKeyChecking", "no");
        config.put("PreferredAuthentications", "password,keyboard-interactive,publickey");
        s.setConfig(config);
        s.setUserInfo(new PasswordUserInfo(password));
        s.setTimeout(timeoutMs);
        s.setServerAliveInterval(15000);
        s.setServerAliveCountMax(3);
        return s;
    }

    public void connect(String host, int port, String user, String password, ConnectCallback cb) {
        executor.execute(() -> {
            try {
                disconnect();
                session = createConfiguredSession(host, port, user, password, 10000);
                session.connect(10000);
                cb.onConnected();
            } catch (Exception e) {
                session = null;
                cb.onError(e.getMessage() != null ? e.getMessage() : "Connection failed");
            }
        });
    }

    public void executeCommand(String command, CommandCallback cb) {
        executor.execute(() -> {
            Session activeSession = this.session;
            if (activeSession == null || !activeSession.isConnected()) {
                cb.onError("Not connected");
                return;
            }
            ChannelExec channel = null;
            try {
                channel = (ChannelExec) activeSession.openChannel("exec");
                channel.setCommand(command);
                channel.setInputStream(null);
                InputStream in = channel.getInputStream();
                InputStream err = channel.getErrStream();
                channel.connect(6000);

                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                while (true) {
                    while (in.available() > 0) {
                        int len = in.read(buf);
                        if (len < 0) break;
                        out.write(buf, 0, len);
                    }
                    while (err.available() > 0) {
                        int len = err.read(buf);
                        if (len < 0) break;
                        out.write(buf, 0, len);
                    }
                    if (channel.isClosed()) {
                        if (in.available() > 0 || err.available() > 0) continue;
                        break;
                    }
                    Thread.sleep(20);
                }
                cb.onOutput(out.toString(StandardCharsets.UTF_8));
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Command failed");
            } finally {
                if (channel != null) {
                    try { channel.disconnect(); } catch (Exception ignored) {}
                }
            }
        });
    }

    public static void quickCheck(String host, int port, String user, String password,
                                  String command, CommandCallback cb) {
        QUICK_CHECK_EXECUTOR.execute(() -> {
            Session s = null;
            ChannelExec ch = null;
            try {
                s = createConfiguredSession(host, port, user, password, 6000);
                s.connect(6000);

                ch = (ChannelExec) s.openChannel("exec");
                ch.setCommand(command);
                ch.setInputStream(null);
                InputStream in = ch.getInputStream();
                ch.connect(4000);

                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[2048];
                while (true) {
                    while (in.available() > 0) {
                        int len = in.read(buf);
                        if (len < 0) break;
                        out.write(buf, 0, len);
                    }
                    if (ch.isClosed()) {
                        if (in.available() > 0) continue;
                        break;
                    }
                    Thread.sleep(20);
                }
                cb.onOutput(out.toString(StandardCharsets.UTF_8));
            } catch (Exception e) {
                cb.onError(e.getMessage() != null ? e.getMessage() : "Failed");
            } finally {
                if (ch != null) try { ch.disconnect(); } catch (Exception ignored) {}
                if (s != null) try { s.disconnect(); } catch (Exception ignored) {}
            }
        });
    }

    public void disconnect() {
        closeShell();
        if (session != null) {
            try { session.disconnect(); } catch (Exception ignored) {}
            session = null;
        }
    }

    public void shutdown() {
        disconnect();
        executor.shutdownNow();
    }

    public boolean isShellOpen() {
        return shellChannel != null && shellChannel.isConnected();
    }

    public void openShell(int cols, int rows, ShellCallback cb) {
        executor.execute(() -> {
            if (session == null || !session.isConnected()) {
                cb.onError("Not connected");
                return;
            }
            closeShell();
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
                                    cb.onData(new String(data, 0, safeEnd, StandardCharsets.UTF_8));
                                }
                            } else {
                                if (shellChannel == null || shellChannel.isClosed()) break;
                                Thread.sleep(10);
                            }
                        }
                        if (pending.length > 0) {
                            cb.onData(new String(pending, StandardCharsets.UTF_8));
                        }
                        cb.onClosed();
                    } catch (InterruptedException ignored) {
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
                    shellInput.write(data.getBytes(StandardCharsets.UTF_8));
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
                return len;
            }
            if ((b & 0xC0) == 0xC0) {
                int expected;
                if ((b & 0xE0) == 0xC0) expected = 2;
                else if ((b & 0xF0) == 0xE0) expected = 3;
                else if ((b & 0xF8) == 0xF0) expected = 4;
                else return len;
                if (back >= expected) return len;
                return i;
            }
        }
        return len;
    }

    public void resizeShell(int cols, int rows) {
        if (shellChannel != null && shellChannel.isConnected()) {
            try { shellChannel.setPtySize(cols, rows, cols * 8, rows * 16); } catch (Exception ignored) {}
        }
    }

    public void closeShell() {
        if (shellReader != null) {
            shellReader.interrupt();
            shellReader = null;
        }
        if (shellChannel != null) {
            try { shellChannel.disconnect(); } catch (Exception ignored) {}
            shellChannel = null;
        }
        shellInput = null;
    }

    private static class PasswordUserInfo implements UserInfo, UIKeyboardInteractive {
        private final String password;

        PasswordUserInfo(String password) {
            this.password = password;
        }

        @Override public String getPassphrase() { return null; }
        @Override public String getPassword() { return password; }
        @Override public boolean promptPassword(String message) { return password != null && !password.isEmpty(); }
        @Override public boolean promptPassphrase(String message) { return false; }
        @Override public boolean promptYesNo(String message) { return true; }
        @Override public void showMessage(String message) {}

        @Override
        public String[] promptKeyboardInteractive(String destination, String name, String instruction,
                                                  String[] prompt, boolean[] echo) {
            if (password != null && prompt != null && prompt.length > 0) {
                String[] resp = new String[prompt.length];
                for (int i = 0; i < prompt.length; i++) resp[i] = password;
                return resp;
            }
            return null;
        }
    }
}
