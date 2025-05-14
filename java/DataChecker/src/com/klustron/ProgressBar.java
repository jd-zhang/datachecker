package com.klustron;

import java.io.PrintStream;

import com.klustron.db.ThreadUtil;

public class ProgressBar implements Runnable {

    private String prefix = null;
    private int step = 1;
    private int interval = 1;
    private LimitArg processArg = null;
    private PrintStream out = null;
    private Thread thread = null;

    public ProgressBar(String pfx, int step, int interval, LimitArg parg, PrintStream ps) {
        this.prefix = pfx;
        this.step = step;
        this.interval = interval;
        this.processArg = parg;
        this.out = ps;
    }

    public ProgressBar(String prefix, int step, int interval, LimitArg parg) {
        this(prefix, step, interval, parg, System.out);
    }

    public void stopProcessBar() {
        ThreadUtil.joinThread(thread);
    }

    public void startProcessBar() {
        thread = new Thread(this);
        thread.start();
    }

    @Override
    public void run() {
        long limit = processArg.getLimit();
        while (!processArg.isEnough()) {
            int curp = (int) (100.0 * processArg.getCurrent() / limit);
            out.printf("[%s] progress %d%%\n", prefix, curp);
            if (curp >= 100) {
                break;
            }
            ThreadUtil.sleep(interval);
        }
    }
}
