package com.example.wms.config;

import com.example.wms.storage.DataStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 安全启动自检：把历史遗留的明文口令迁移为 BCrypt 散列。
 *
 * data.sql 中的种子口令已是散列，本任务只服务于「旧库升级」场景：
 * 从明文口令时代升级上来的数据库，首次启动时自动完成一次性迁移，
 * 迁移后密码列以 $2 开头，再次启动不会重复处理。
 */
@Component
public class SecurityBootstrap implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SecurityBootstrap.class);

    private final DataStorage storage;
    private final PasswordEncoder passwordEncoder;

    public SecurityBootstrap(DataStorage storage, PasswordEncoder passwordEncoder) {
        this.storage = storage;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        for (Map<String, Object> user : storage.findAllUsers()) {
            Object pwd = user.get("password");
            if (pwd == null) continue;
            String plain = pwd.toString();
            if (!plain.startsWith("$2")) {
                user.put("password", passwordEncoder.encode(plain));
                storage.saveUser(user);
                log.warn("已将用户 [{}] 的明文口令迁移为 BCrypt 散列", user.get("username"));
            }
        }
    }
}
