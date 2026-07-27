package com.coderonov.serhelp;

import android.content.Context;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.widget.EditText;

public class HiddenTerminalInput extends EditText {

    public interface TerminalInputListener {
        void onCommitText(CharSequence text);
        void onDeleteBackward(int count);
        boolean onImeKeyEvent(KeyEvent event);
    }

    private TerminalInputListener listener;

    public HiddenTerminalInput(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void setTerminalInputListener(TerminalInputListener l) {
        this.listener = l;
    }

    @Override
    public InputConnection onCreateInputConnection(EditorInfo outAttrs) {
        InputConnection base = super.onCreateInputConnection(outAttrs);
        if (base == null) return null;

        return new InputConnectionWrapper(base, true) {
            @Override
            public boolean commitText(CharSequence text, int newCursorPosition) {
                if (listener != null && text != null && text.length() > 0) {
                    listener.onCommitText(text);
                }
                return true;
            }

            @Override
            public boolean setComposingText(CharSequence text, int newCursorPosition) {
                if (listener != null && text != null && text.length() > 0) {
                    listener.onCommitText(text);
                }
                return true;
            }

            @Override
            public boolean finishComposingText() {
                return true;
            }

            @Override
            public boolean deleteSurroundingText(int beforeLength, int afterLength) {
                if (listener != null && beforeLength > 0) {
                    listener.onDeleteBackward(beforeLength);
                }
                return true;
            }

            @Override
            public boolean sendKeyEvent(KeyEvent event) {
                if (listener != null && listener.onImeKeyEvent(event)) {
                    return true;
                }
                return super.sendKeyEvent(event);
            }
        };
    }
}
