package com.klustron;

import java.io.PrintStream;

import com.klustron.db.ThreadUtil;
import com.klustron.db.TimeUtil;

public class ProgressBar implements Runnable {

    private String prefix = null;
    private int interval = 1;
    private LimitArg processArg = null;
    private PrintStream out = null;
    private Thread thread = null;

    public ProgressBar(String pfx, int interval, LimitArg parg, PrintStream ps) {
        this.prefix = pfx;
        this.interval = interval;
        this.processArg = parg;
        this.out = ps;
    }

    public ProgressBar(String prefix, int interval, LimitArg parg) {
        this(prefix,interval, parg, System.out);
    }

    public void stopProcessBar() {
        thread.interrupt();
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
//            if (processArg.isDebug()) {
//                out.printf("[%s][%s] progress %d%%, current:%d, target:%d\n",
//                           TimeUtil.getCurrentTimeString(), prefix, curp,
//                           processArg.getCurrent(), limit);
//            } else {
//                out.printf("[%s][%s] progress %d%%\n", TimeUtil.getCurrentTimeString(), prefix, curp);
//            }
            out.printf("[%s][%s] progress %d%%, %s\n", TimeUtil.getCurrentTimeString(), prefix,
                       curp, processArg.toString());
            if (curp >= 100) {
                break;
            }
            ThreadUtil.sleep(1000 * interval);
        }
    }
}
