package cn.jincheng;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/** 古名物管理服务入口，业务与系统管理模块共享同一事务管理器。 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class AntiquitiesApplication {
    public static void main(String[] args) {
        SpringApplication.run(AntiquitiesApplication.class, args);
    }
}
