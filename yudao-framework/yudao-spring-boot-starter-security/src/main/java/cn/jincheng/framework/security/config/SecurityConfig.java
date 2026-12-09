package cn.jincheng.framework.security.config;

import cn.jincheng.framework.common.audit.AuditRecorder;
import cn.jincheng.framework.common.pojo.CommonResult;
import cn.jincheng.framework.security.core.SessionResolver;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

/** API 仅接受显式 Bearer 凭证，不使用浏览器自动附带的 Cookie。 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {
  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(12);
  }

  @Bean
  SecurityFilterChain chain(
      HttpSecurity http, ObjectMapper json, SessionResolver sessions, AuditRecorder audit)
      throws Exception {
    var bearer =
        new OncePerRequestFilter() {
          @Override
          protected void doFilterInternal(
              HttpServletRequest req, HttpServletResponse res, FilterChain chain)
              throws IOException, ServletException {
            String header = req.getHeader("Authorization");
            if (header != null && header.startsWith("Bearer ")) {
              try {
                var user = sessions.authenticate(header.substring(7));
                if (user != null) {
                  var grants =
                      user.permissions().stream().map(SimpleGrantedAuthority::new).toList();
                  SecurityContextHolder.getContext()
                      .setAuthentication(
                          new UsernamePasswordAuthenticationToken(user, null, grants));
                }
              } catch (org.springframework.dao.DataAccessException ex) {
                write(json, res, 503, "认证服务暂不可用");
                return;
              }
            }
            chain.doFilter(req, res);
          }
        };
    return http.csrf(c -> c.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .requestCache(c -> c.disable())
        .logout(c -> c.disable())
        .authorizeHttpRequests(
            a ->
                a.requestMatchers(
                        "/api/auth/login",
                        "/v3/api-docs/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html",
                        "/error")
                    .permitAll()
                    .anyRequest()
                    .authenticated())
        .exceptionHandling(
            e ->
                e.authenticationEntryPoint((req, res, ex) -> write(json, res, 401, "请重新登录"))
                    .accessDeniedHandler(
                        (req, res, ex) -> {
                          audit.record("权限拒绝", req.getMethod() + " " + req.getRequestURI());
                          write(json, res, 403, "无权执行此操作");
                        }))
        .addFilterBefore(bearer, UsernamePasswordAuthenticationFilter.class)
        .build();
  }

  private static void write(ObjectMapper json, HttpServletResponse res, int status, String message)
      throws IOException {
    res.setStatus(status);
    res.setContentType("application/json;charset=UTF-8");
    json.writeValue(res.getOutputStream(), CommonResult.error(status, message));
  }
}
