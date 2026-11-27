package com.xiaobai.ide.core;

import javax.swing.Timer;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * 防抖器：连续触发只执行最后一次。
 *
 * <p>编辑器每次按键都会触发文档事件，但 Markdown 同步、语法分析等属于"重活"，
 * 需要合并成一次执行，避免输入卡顿。</p>
 */
public final class Debouncer {

    private final Timer timer;
    private volatile Runnable pending;

    public Debouncer(int delayMillis, final Runnable action) {
        this.timer = new Timer(delayMillis, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                Runnable r = pending;
                pending = null;
                timer.stop();
                if (r != null) {
                    try {
                        r.run();
                    } catch (RuntimeException ex) {
                        Log.error("防抖任务执行失败", ex);
                    }
                }
            }
        });
        this.timer.setRepeats(false);
        this.pending = action;
    }

    /** 触发/重新计时。 */
    public void trigger() {
        timer.restart();
    }

    /** 触发并指定本次要执行的任务。 */
    public void trigger(Runnable r) {
        this.pending = r;
        timer.restart();
    }

    /** 立即执行挂起任务。 */
    public void flush() {
        if (timer.isRunning()) {
            timer.stop();
        }
        Runnable r = pending;
        pending = null;
        if (r != null) {
            r.run();
        }
    }

    public void cancel() {
        timer.stop();
        pending = null;
    }

    public void setDelay(int millis) {
        timer.setInitialDelay(millis);
        timer.setDelay(millis);
    }
}
