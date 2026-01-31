package com.hmdp.utils;

import cn.hutool.core.lang.UUID;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

public class SimpleRedisLock implements Ilock{

    private String name;
    private StringRedisTemplate stringRedisTemplate;
    private static final String key_prefix = "lock:";
    private static final String id_prefix = UUID.randomUUID().toString(true) + "-";
    private static final DefaultRedisScript<Long> unlock_script;
    static {
        unlock_script = new DefaultRedisScript<>();
        unlock_script.setLocation(new ClassPathResource("unlock.lua"));
        unlock_script.setResultType(Long.class);
    }

    public SimpleRedisLock(String name, StringRedisTemplate stringRedisTemplate) {
        this.name = name;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public boolean tryLock(long timeoutSec) {
        //获取线程标识
        String threadId = id_prefix + Thread.currentThread().threadId();

        // 获取锁
        Boolean success = stringRedisTemplate.opsForValue().setIfAbsent(key_prefix + name, threadId, timeoutSec, TimeUnit.SECONDS);

        return Boolean.TRUE.equals(success);//自动拆箱有风险
    }

    @Override
    public void unLock() {
        //调用lua脚本
        stringRedisTemplate.execute(
                unlock_script,
                Collections.singletonList(key_prefix + name),
                id_prefix + Thread.currentThread().threadId()
                );
    }


    /*@Override
    public void unLock() {
        //获取线程标识
        String threadId = id_prefix + Thread.currentThread().threadId();
        //获取锁中的标识
        String id = stringRedisTemplate.opsForValue().get(key_prefix + name);
        //判断标识是否一致
        if (threadId.equals(id)) {
            stringRedisTemplate.delete(key_prefix + name);
        }
    }*/
}
