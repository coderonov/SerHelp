package com.coderonov.serhelp;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.text.style.UnderlineSpan;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TerminalActivity extends BaseActivity {

    private SshManager ssh;
    private ServerModel server;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private TextView tvOutput, tvTitle, tvHost;
    private HiddenTerminalInput etHiddenInput;
    private ScrollView scrollOutput;
    private HorizontalScrollView hScrollOutput;
    private View viewDot;
    private LinearLayout chipsContainer;
    private View terminalArea;

    private final SpannableStringBuilder outputBuffer = new SpannableStringBuilder();
    private static final int MAX_BUFFER = 2000000;
    private static final int MAX_HISTORY = 1000;
    private final List<String> history = new ArrayList<>();
    private int historyIdx = -1;
    private boolean shellOpen = false;

    private static final int[] ANSI_COLORS = {
            0xFF1E1E1E, 0xFFEF4444, 0xFF4ADE80, 0xFFFBBF24,
            0xFF38BDF8, 0xFFA78BFA, 0xFF22D3EE, 0xFFE2E8F0,
    };
    private static final int[] ANSI_BRIGHT = {
            0xFF6B7280, 0xFFFB7185, 0xFF86EFAC, 0xFFFDE68A,
            0xFF7DD3FC, 0xFFC4B5FD, 0xFF67E8F9, 0xFFFFFFFF,
    };

    private static final int DEFAULT_FG = 0xFFE2E8F0;
    private static final int DEFAULT_BG = 0;

    private static final Pattern ANSI_CSI = Pattern.compile("\u001B\\[([\\d;?]*)([A-Za-z@`])");
    private static final Pattern ANSI_OSC = Pattern.compile("\u001B\\][^\u0007\u001B]*(?:\u0007|\u001B\\\\)");
    private static final Pattern ANSI_SIMPLE = Pattern.compile("\u001B[=>\\(\\)][A-Za-z0-9]?");

    private static final String[] QUICK_CMDS = {
            "ls -la", "df -h", "free -h", "ps aux", "uptime",
            "whoami", "uname -a", "ss -tulnp", "cat /etc/os-release",
            "ip a", "systemctl status", "docker ps"
    };

    private int curFg = DEFAULT_FG;
    private int curBg = DEFAULT_BG;
    private boolean curBold, curItalic, curUnderline, curReverse;

    private StringBuilder inputLine = new StringBuilder();
    private boolean cursorVisible = true;
    private Runnable cursorBlink;
    private boolean inputEnabled = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        setContentView(R.layout.activity_terminal);

        String id = getIntent().getStringExtra("server_id");
        server = ServerStorage.findById(this, id);
        if (server == null) { finish(); return; }
        ConnectionManager cm = ConnectionManager.getInstance();
        ssh = cm.getOrCreate(server.getId());

        tvOutput = findViewById(R.id.tvOutput);
        tvTitle = findViewById(R.id.tvTitle);
        tvHost = findViewById(R.id.tvHost);
        etHiddenInput = findViewById(R.id.etHiddenInput);
        scrollOutput = findViewById(R.id.scrollOutput);
        hScrollOutput = findViewById(R.id.hScrollOutput);
        viewDot = findViewById(R.id.viewDot);
        chipsContainer = findViewById(R.id.chipsContainer);
        terminalArea = findViewById(R.id.terminalArea);

        tvTitle.setText(server.getName());
        tvHost.setText(server.getUsername() + "@" + server.getHost());

        etHiddenInput.setImeOptions(EditorInfo.IME_ACTION_NONE
                | EditorInfo.IME_FLAG_NO_EXTRACT_UI
                | EditorInfo.IME_FLAG_NO_FULLSCREEN);
        etHiddenInput.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        etHiddenInput.setShowSoftInputOnFocus(true);
        etHiddenInput.setLongClickable(false);

        View.OnClickListener reopenKeyboard = v -> showKeyboard();
        scrollOutput.setOnClickListener(reopenKeyboard);
        hScrollOutput.setOnClickListener(reopenKeyboard);
        tvOutput.setOnClickListener(reopenKeyboard);

        terminalArea.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            boolean sizeChanged = (right - left) != (oldRight - oldLeft) || (bottom - top) != (oldBottom - oldTop);
            if (sizeChanged) syncShellSize();
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnClear).setOnClickListener(v -> {
            outputBuffer.delete(0, outputBuffer.length());
            inputLine.setLength(0);
            refreshDisplay();
        });

        etHiddenInput.setOnKeyListener((v, keyCode, event) ->
                event.getAction() == KeyEvent.ACTION_DOWN && handleKeyEvent(keyCode));

        etHiddenInput.setTerminalInputListener(new HiddenTerminalInput.TerminalInputListener() {
            @Override
            public void onCommitText(CharSequence text) {
                if (!inputEnabled || !shellOpen) return;
                for (int i = 0; i < text.length(); i++) {
                    char c = text.charAt(i);
                    if (c == '\n' || c == '\r') {
                        handleEnter();
                    } else {
                        inputLine.append(c);
                        ssh.writeShell(String.valueOf(c));
                    }
                }
                refreshDisplay();
            }

            @Override
            public void onDeleteBackward(int count) {
                if (!inputEnabled || !shellOpen) return;
                for (int i = 0; i < count && inputLine.length() > 0; i++) {
                    inputLine.deleteCharAt(inputLine.length() - 1);
                    ssh.writeShell("\b \b");
                }
                refreshDisplay();
            }

            @Override
            public boolean onImeKeyEvent(KeyEvent event) {
                if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
                return handleKeyEvent(event.getKeyCode());
            }
        });

        setupChips();
        connectSsh();

        showKeyboard();
        handler.postDelayed(this::showKeyboard, 200);
        handler.postDelayed(this::showKeyboard, 500);

        startCursorBlink();
    }

    private void showKeyboard() {
        if (etHiddenInput == null || isFinishing()) return;
        etHiddenInput.requestFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.showSoftInput(etHiddenInput, InputMethodManager.SHOW_FORCED);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);

        if (hasFocus) {
            showKeyboard();
        }
    }

    private void startCursorBlink() {
        cursorBlink = new Runnable() {
            @Override
            public void run() {
                cursorVisible = !cursorVisible;
                refreshDisplay();
                handler.postDelayed(this, 530);
            }
        };
        handler.post(cursorBlink);
    }

    private void stopCursorBlink() {
        if (cursorBlink != null) {
            handler.removeCallbacks(cursorBlink);
            cursorBlink = null;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        showKeyboard();
        handler.postDelayed(this::showKeyboard, 200);
    }

    private void handleEnter() {
        String cmd = inputLine.toString();
        inputLine.setLength(0);

        if (cmd.trim().isEmpty()) {
            ssh.writeShell("\n");
            refreshDisplay();
            return;
        }

        history.add(0, cmd);
        if (history.size() > MAX_HISTORY) history.remove(history.size() - 1);
        historyIdx = -1;

        if (cmd.trim().equals("clear") || cmd.trim().equals("cls")) {
            outputBuffer.delete(0, outputBuffer.length());
            ssh.writeShell("clear\n");
            refreshDisplay();
            return;
        }

        ssh.writeShell(cmd + "\n");
        refreshDisplay();
    }

    private boolean handleKeyEvent(int keyCode) {
        if (!inputEnabled || !shellOpen) return false;

        switch (keyCode) {
            case KeyEvent.KEYCODE_DEL:
                if (inputLine.length() > 0) {
                    inputLine.deleteCharAt(inputLine.length() - 1);
                    ssh.writeShell("\b \b");
                    refreshDisplay();
                }
                return true;

            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                handleEnter();
                return true;

            case KeyEvent.KEYCODE_DPAD_UP:
                if (!history.isEmpty()) {
                    historyIdx = Math.min(historyIdx + 1, history.size() - 1);
                    inputLine.setLength(0);
                    inputLine.append(history.get(historyIdx));
                    refreshDisplay();
                }
                return true;

            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (historyIdx > 0) {
                    historyIdx--;
                    inputLine.setLength(0);
                    inputLine.append(history.get(historyIdx));
                } else {
                    historyIdx = -1;
                    inputLine.setLength(0);
                }
                refreshDisplay();
                return true;

            case KeyEvent.KEYCODE_TAB:
                ssh.writeShell("\t");
                return true;

            default:
                return false;
        }
    }

    private void setupChips() {
        chipsContainer.removeAllViews();

        addChip("Tab",    () -> ssh.writeShell("\t"));
        addChip("Esc",    () -> ssh.writeShell("\u001B"));
        addChip("Ctrl+C", () -> { ssh.writeShell("\u0003"); inputLine.setLength(0); refreshDisplay(); });
        addChip("Ctrl+D", () -> ssh.writeShell("\u0004"));
        addChip("Ctrl+L", () -> { outputBuffer.delete(0, outputBuffer.length()); inputLine.setLength(0); refreshDisplay(); if (shellOpen) ssh.writeShell("\u000C"); });
        addChip("Ctrl+Z", () -> ssh.writeShell("\u001A"));
        addChip("Ctrl+R", () -> ssh.writeShell("\u0012"));
        addChip("Ctrl+A", () -> ssh.writeShell("\u0001"));
        addChip("Ctrl+E", () -> ssh.writeShell("\u0005"));

        for (String cmd : QUICK_CMDS) {
            TextView chip = new TextView(this, null, 0, R.style.QuickCmdChip);
            chip.setText(cmd);
            chip.setOnClickListener(v -> {
                if (shellOpen) {
                    ssh.writeShell(cmd + "\n");
                }
            });
            chipsContainer.addView(chip);
        }
    }

    private void addChip(String label, Runnable action) {
        TextView chip = new TextView(this, null, 0, R.style.QuickCmdChip);
        chip.setText(label);
        chip.setOnClickListener(v -> { if (shellOpen) action.run(); });
        chipsContainer.addView(chip);
    }

    private void connectSsh() {
        if (ssh.isConnected()) {
            viewDot.setBackgroundResource(R.drawable.bg_status_online);
            appendSuccess("Connected!\n\n");
            openShell();
            return;
        }
        viewDot.setBackgroundResource(R.drawable.bg_status_connecting);
        appendInfo("Connecting to " + server.getHost() + "...\n");
        refreshDisplay();

        ssh.connect(server.getHost(), server.getPort(), server.getUsername(), server.getPassword(),
                new SshManager.ConnectCallback() {
                    @Override public void onConnected() {
                        handler.post(() -> {
                            viewDot.setBackgroundResource(R.drawable.bg_status_online);
                            appendSuccess("Connected!\n\n");
                            openShell();
                        });
                    }
                    @Override public void onError(String error) {
                        handler.post(() -> {
                            viewDot.setBackgroundResource(R.drawable.bg_status_offline);
                            appendError("Error: " + error + "\n");
                            refreshDisplay();
                        });
                    }
                });
    }

    private void openShell() {

        terminalArea.post(() -> {
            int cols = computeCols();
            int rows = computeRows();
            ssh.openShell(cols, rows, new SshManager.ShellCallback() {
                @Override public void onData(String data) {
                    handler.post(() -> {
                        appendAnsiText(data);
                        refreshDisplay();
                    });
                }
                @Override public void onError(String error) {
                    handler.post(() -> {
                        shellOpen = false;
                        inputEnabled = false;
                        viewDot.setBackgroundResource(R.drawable.bg_status_offline);
                        appendError("\n" + error + "\n");
                        refreshDisplay();
                    });
                }
                @Override public void onClosed() {
                    handler.post(() -> {
                        shellOpen = false;
                        inputEnabled = false;
                        viewDot.setBackgroundResource(R.drawable.bg_status_offline);
                        appendInfo("\nSession closed\n");
                        refreshDisplay();
                    });
                }
            });
            shellOpen = true;
            inputEnabled = true;
        });
    }

    private int computeCols() {
        int width = terminalArea.getWidth();
        float charWidth = tvOutput.getPaint().measureText("M");
        if (width <= 0 || charWidth <= 0) return 120;
        int usable = width - tvOutput.getPaddingLeft() - tvOutput.getPaddingRight();
        int cols = (int) (usable / charWidth);
        return Math.max(20, cols);
    }

    private int computeRows() {
        int height = terminalArea.getHeight();
        int lineHeight = tvOutput.getLineHeight();
        if (height <= 0 || lineHeight <= 0) return 40;
        int usable = height - tvOutput.getPaddingTop() - tvOutput.getPaddingBottom();
        int rows = usable / lineHeight;
        return Math.max(10, rows);
    }

    private void syncShellSize() {
        if (!shellOpen) return;
        ssh.resizeShell(computeCols(), computeRows());
    }

    private void refreshDisplay() {
        SpannableStringBuilder display = new SpannableStringBuilder(outputBuffer);

        if (inputEnabled && shellOpen) {
            String text = inputLine.toString();
            SpannableString s = new SpannableString(text);
            s.setSpan(new ForegroundColorSpan(DEFAULT_FG), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            display.append(s);

            if (cursorVisible) {
                SpannableString cursor = new SpannableString("\u2588");
                cursor.setSpan(new ForegroundColorSpan(DEFAULT_FG), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                display.append(cursor);
            }
        }

        tvOutput.setText(display);
        scrollDown();
    }

    private void appendAnsiText(String text) {
        text = ANSI_OSC.matcher(text).replaceAll("");
        text = ANSI_SIMPLE.matcher(text).replaceAll("");

        Matcher m = ANSI_CSI.matcher(text);
        int lastEnd = 0;
        while (m.find()) {
            if (m.start() > lastEnd) appendChunk(text.substring(lastEnd, m.start()));
            String params = m.group(1);
            String cmd = m.group(2);
            switch (cmd) {
                case "m": applySgr(params); break;
                case "J": handleEraseDisplay(params); break;
                case "K": handleEraseLine(params); break;
                default: break;
            }
            lastEnd = m.end();
        }
        if (lastEnd < text.length()) appendChunk(text.substring(lastEnd));
    }

    private void handleEraseDisplay(String params) {
        if ("2".equals(params) || "3".equals(params)) {
            outputBuffer.delete(0, outputBuffer.length());
        }
    }

    private void handleEraseLine(String params) {
        int len = outputBuffer.length();
        int lineStart = len;
        while (lineStart > 0 && outputBuffer.charAt(lineStart - 1) != '\n') lineStart--;
        if ("1".equals(params) || "2".equals(params)) {
            outputBuffer.delete(lineStart, len);
        }
    }

    private void applySgr(String params) {
        if (params == null || params.isEmpty()) { resetSgr(); return; }
        String[] parts = params.split(";");
        int i = 0;
        while (i < parts.length) {
            int code;
            try { code = Integer.parseInt(parts[i]); } catch (Exception e) { i++; continue; }
            if (code == 0) resetSgr();
            else if (code == 1) curBold = true;
            else if (code == 3) curItalic = true;
            else if (code == 4) curUnderline = true;
            else if (code == 7) curReverse = true;
            else if (code == 22) curBold = false;
            else if (code == 23) curItalic = false;
            else if (code == 24) curUnderline = false;
            else if (code == 27) curReverse = false;
            else if (code >= 30 && code <= 37) curFg = curBold ? ANSI_BRIGHT[code - 30] : ANSI_COLORS[code - 30];
            else if (code == 38 && i + 1 < parts.length) {
                int kind = parseInt(parts[i + 1], -1);
                if (kind == 5 && i + 2 < parts.length) { curFg = xterm256(parseInt(parts[i + 2], 7)); i += 2; }
                else if (kind == 2 && i + 4 < parts.length) {
                    curFg = 0xFF000000 | (parseInt(parts[i + 2], 0) << 16)
                            | (parseInt(parts[i + 3], 0) << 8) | parseInt(parts[i + 4], 0);
                    i += 4;
                }
            }
            else if (code == 39) curFg = DEFAULT_FG;
            else if (code >= 40 && code <= 47) curBg = ANSI_COLORS[code - 40];
            else if (code == 48 && i + 1 < parts.length) {
                int kind = parseInt(parts[i + 1], -1);
                if (kind == 5 && i + 2 < parts.length) { curBg = xterm256(parseInt(parts[i + 2], 0)); i += 2; }
                else if (kind == 2 && i + 4 < parts.length) {
                    curBg = 0xFF000000 | (parseInt(parts[i + 2], 0) << 16)
                            | (parseInt(parts[i + 3], 0) << 8) | parseInt(parts[i + 4], 0);
                    i += 4;
                }
            }
            else if (code == 49) curBg = DEFAULT_BG;
            else if (code >= 90 && code <= 97) curFg = ANSI_BRIGHT[code - 90];
            else if (code >= 100 && code <= 107) curBg = ANSI_BRIGHT[code - 100];
            i++;
        }
    }

    private static int parseInt(String s, int def) {
        try { return Integer.parseInt(s); } catch (Exception e) { return def; }
    }

    private void resetSgr() {
        curFg = DEFAULT_FG; curBg = DEFAULT_BG;
        curBold = curItalic = curUnderline = curReverse = false;
    }

    private static int xterm256(int n) {
        if (n < 0) n = 0; if (n > 255) n = 255;
        if (n < 8) return ANSI_COLORS[n];
        if (n < 16) return ANSI_BRIGHT[n - 8];
        if (n < 232) {
            int x = n - 16;
            int r = x / 36, g = (x / 6) % 6, b = x % 6;
            int[] steps = {0, 95, 135, 175, 215, 255};
            return 0xFF000000 | (steps[r] << 16) | (steps[g] << 8) | steps[b];
        }
        int v = 8 + (n - 232) * 10;
        if (v > 238) v = 238;
        return 0xFF000000 | (v << 16) | (v << 8) | v;
    }

    private void appendChunk(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\r') {
                if (out.length() > 0) { writeStyled(out.toString()); out.setLength(0); }
                int len = outputBuffer.length();
                int lineStart = len;
                while (lineStart > 0 && outputBuffer.charAt(lineStart - 1) != '\n') lineStart--;
                if (lineStart < len) outputBuffer.delete(lineStart, len);
            } else if (c == '\b') {
                if (out.length() > 0) out.deleteCharAt(out.length() - 1);
                else if (outputBuffer.length() > 0
                        && outputBuffer.charAt(outputBuffer.length() - 1) != '\n') {
                    outputBuffer.delete(outputBuffer.length() - 1, outputBuffer.length());
                }
            } else if (c == '\u0007' || c == '\u0000') {
            } else {
                out.append(c);
            }
        }
        if (out.length() > 0) writeStyled(out.toString());
        trimBuffer();
    }

    private void writeStyled(String text) {
        int fg = curReverse ? curBg : curFg;
        int bg = curReverse ? curFg : curBg;
        if (curReverse && bg == 0) bg = 0xFF1F2937;
        if (curReverse && fg == 0) fg = DEFAULT_FG;

        SpannableString s = new SpannableString(text);
        s.setSpan(new ForegroundColorSpan(fg), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (bg != 0) s.setSpan(new BackgroundColorSpan(bg), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (curBold) s.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (curItalic) s.setSpan(new StyleSpan(android.graphics.Typeface.ITALIC), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (curUnderline) s.setSpan(new UnderlineSpan(), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        outputBuffer.append(s);
    }

    private void appendText(String text, int color) {
        SpannableString s = new SpannableString(text);
        s.setSpan(new ForegroundColorSpan(color), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        outputBuffer.append(s);
        trimBuffer();
    }

    private void appendError(String text)   { appendText(text, 0xFFFB7185); }
    private void appendSuccess(String text) { appendText(text, 0xFF4ADE80); }
    private void appendInfo(String text)    { appendText(text, 0xFF64748B); }

    private void trimBuffer() {
        if (outputBuffer.length() > MAX_BUFFER) {
            outputBuffer.delete(0, outputBuffer.length() - MAX_BUFFER + 10000);
        }
    }

    private void scrollDown() {
        scrollOutput.post(() -> scrollOutput.fullScroll(View.FOCUS_DOWN));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopCursorBlink();
        if (ssh != null) {
            ssh.closeShell();
            if (!SettingsActivity.isKeepConnections(this) && server != null) {
                ConnectionManager.getInstance().remove(server.getId());
            }
        }
    }
}