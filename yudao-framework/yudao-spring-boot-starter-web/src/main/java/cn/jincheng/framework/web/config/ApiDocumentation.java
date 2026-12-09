package cn.jincheng.framework.web.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.*;
import org.springframework.context.annotation.*;

/** 文档使用与浏览器工作台相同的令牌认证方式，便于验证已授权接口。 */
@Configuration
public class ApiDocumentation {
  @Bean
  OpenAPI antiquitiesApi() {
    String scheme = "session";
    return new OpenAPI()
        .info(new Info().title("晋城古名居管理接口").version("1.0"))
        .components(
            new Components()
                .addSecuritySchemes(
                    scheme, new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer")))
        .addSecurityItem(new SecurityRequirement().addList(scheme));
  }
}
