package cn.jincheng.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/** 古名居管理服务入口，业务与系统管理模块共享同一事务管理器。 */
@org.mybatis.spring.annotation.MapperScan(
    basePackages = {"cn.jincheng.module.system.dal.mysql", "cn.jincheng.module.heritage.dal.mysql"},
    annotationClass = org.apache.ibatis.annotations.Mapper.class)
@SpringBootApplication(
    scanBasePackages = "cn.jincheng",
    exclude = UserDetailsServiceAutoConfiguration.class)
public class HistoricResidenceApplication {
  public static void main(String[] args) {
    SpringApplication.run(HistoricResidenceApplication.class, args);
  }
}
