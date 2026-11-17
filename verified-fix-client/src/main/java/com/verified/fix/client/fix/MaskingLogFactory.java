package com.verified.fix.client.fix;

import quickfix.Log;
import quickfix.LogFactory;
import quickfix.SessionID;

/**
 * Wraps another log factory and hides the Password (554) in every message before it is written, so the logon
 * password never shows in the console or in log files.
 */
public class MaskingLogFactory implements LogFactory {

    private final LogFactory delegate;

    /** @param delegate the log factory that does the real logging */
    public MaskingLogFactory(LogFactory delegate) {
        this.delegate = delegate;
    }

    /** Creates the log of one session; its messages are masked, then handed to the wrapped log. */
    @Override
    public Log create(SessionID sessionId) {
        Log real = delegate.create(sessionId);
        return new Log() {
            @Override
            public void clear() {
                real.clear();
            }

            @Override
            public void onIncoming(String message) {
                real.onIncoming(mask(message));
            }

            @Override
            public void onOutgoing(String message) {
                real.onOutgoing(mask(message));
            }

            @Override
            public void onEvent(String text) {
                real.onEvent(text);
            }

            @Override
            public void onErrorEvent(String text) {
                real.onErrorEvent(text);
            }
        };
    }

    /** Replaces the value of tag 554 with ***. */
    static String mask(String message) {
        return message == null ? null : message.replaceAll("(^|\\u0001)554=[^\\u0001]*", "$1554=***");
    }
}
