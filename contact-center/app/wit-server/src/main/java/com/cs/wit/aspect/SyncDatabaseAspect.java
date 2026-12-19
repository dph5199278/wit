/*
 * Copyright (C) 2017 优客服-多渠道客服系统
 * Modifications copyright (C) 2018-2019 Chatopera Inc, <https://www.chatopera.com>
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.cs.wit.aspect;

import com.cs.wit.model.ESBean;
import com.cs.wit.persistence.hibernate.BaseService;
import com.cs.wit.util.CskefuList;
import jakarta.annotation.Resource;
import java.util.List;
import jakarta.persistence.RollbackException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class SyncDatabaseAspect {
    private final static Logger logger = LoggerFactory.getLogger(SyncDatabaseAspect.class);

    @Resource
    private BaseService<?> dbDataRes;

    /**
     * 定义拦截规则：拦截org.springframework.data.elasticsearch.repository。
     */
    @Pointcut("execution(* org.springframework.data.elasticsearch.repository.*.save(*))")
    public void syncSaveEsData() {
    }

    /**
     * 定义拦截规则：拦截org.springframework.data.elasticsearch.repository。
     */
    @Pointcut("execution(* org.springframework.data.elasticsearch.repository.*.delete(*))")
    public void syncDeleteEsData() {
    }

    @SuppressWarnings("unchecked")
    @Around("syncSaveEsData()")
    public void syncSaveEsData(ProceedingJoinPoint pjp) throws Throwable {
        pjp.proceed();
        Object[] args = pjp.getArgs();
        if (args.length == 1) {
            Object data = args[0];
            if (data != null) {
                if (data instanceof CskefuList) {
                    /** 只有一个地方用到，从ES同步数据到MySQL **/
                } else if (data instanceof List) {
                    // 联系人操作
                    try {
                        // 批量更新
                        dbDataRes.updateAll((List<Object>) data);
                    } catch (RollbackException ex) {
                        // 批量插入
                        dbDataRes.saveAll((List<Object>) data);
                    }
                } else {
                    try {
                        // 更新
                        dbDataRes.update(data);
                    } catch (RollbackException ex) {
                        // 插入
                        dbDataRes.save(data);
                    }
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    @Around("syncDeleteEsData()")
    public void syncDeleteEsData(ProceedingJoinPoint pjp) throws Throwable {
        pjp.proceed();
        Object[] args = pjp.getArgs();
        if (args.length == 1) {
            Object data = args[0];
            if (data instanceof List) {
                dbDataRes.deleteAll((List<Object>) data);
            } else {
                if (data instanceof ESBean) {
                    dbDataRes.delete(data);
                } else {
                    dbDataRes.delete(data);
                }
            }
        }
    }
}
