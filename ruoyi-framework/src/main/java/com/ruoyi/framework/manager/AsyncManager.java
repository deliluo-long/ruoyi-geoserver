package com.ruoyi.framework.manager;

import java.util.TimerTask;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import com.ruoyi.common.utils.Threads;
import com.ruoyi.common.utils.spring.SpringUtils;

/**
 * 异步任务管理器
 * 
 * @author ruoyi
 */
public class AsyncManager
{
    /**
     * 操作延迟10毫秒
     */
    private final int OPERATE_DELAY_TIME = 10;

    /**
     * 异步操作任务调度线程池
     */
    private ScheduledExecutorService executor;

    /**
     * 单例模式
     */
    private AsyncManager(){}

    private static volatile AsyncManager me;

    public static AsyncManager me()
    {
        if (me == null)
        {
            synchronized (AsyncManager.class)
            {
                if (me == null)
                {
                    me = new AsyncManager();
                }
            }
        }
        return me;
    }

    /**
     * 获取线程池（懒加载，避免在静态初始化时Spring容器未就绪）
     */
    private ScheduledExecutorService getExecutor()
    {
        if (executor == null)
        {
            executor = SpringUtils.getBean("scheduledExecutorService");
        }
        return executor;
    }

    /**
     * 执行任务
     * 
     * @param task 任务
     */
    public void execute(TimerTask task)
    {
        getExecutor().schedule(task, OPERATE_DELAY_TIME, TimeUnit.MILLISECONDS);
    }

    /**
     * 停止任务线程池
     */
    public void shutdown()
    {
        if (executor != null)
        {
            Threads.shutdownAndAwaitTermination(executor);
            executor = null;
        }
    }
}
