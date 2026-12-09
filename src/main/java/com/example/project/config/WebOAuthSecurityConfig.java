package com.example.project.config;

import com.example.project.config.jwt.TokenProvider;
import com.example.project.config.oauth.OAuth2AuthorizationRequestBasedOnCookieRepository;
import com.example.project.config.oauth.OAuth2SuccessHandler;
import com.example.project.config.oauth.OAuth2UserCustomService;
import com.example.project.repository.RefreshTokenRepository;
import com.example.project.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration
@RequiredArgsConstructor
public class WebOAuthSecurityConfig {

    private final OAuth2UserCustomService oAuth2UserCustomService;
    private final TokenProvider tokenProvider;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserService userService;

    @Bean
    public WebSecurityCustomizer configure() {
        return (web) -> web.ignoring()
                .requestMatchers("/img/**", "/css/**", "/js/**");
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                //토큰 방식으로 인증하기 때문에 formLogin, 세션 비활성화
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable);

        http.sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        //헤더를 확인할 커스텀 필터 추가
        http.addFilterBefore(tokenAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class);

        //권한(role)만 여기서 확인하고, 소유자 확인은 서비스에서 한다.
        http.authorizeHttpRequests(authorize -> authorize
                //가입, 로그인, 토큰 재발급
                .requestMatchers(HttpMethod.POST, "/api/users", "/api/login", "/api/token").permitAll()
                //둘러보기, 장바구니
                .requestMatchers(HttpMethod.GET, "/api/stores", "/api/store/*", "/api/items", "/api/items/*",
                        "/api/item/*", "/api/review/*", "/api/articles", "/api/articles/*").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/cart").permitAll()
                //TODO: 알림은 프런트엔드가 토큰을 보낼 수 있게 된 뒤 가게별로 제한
                .requestMatchers(HttpMethod.GET, "/api/connect").permitAll()

                .requestMatchers(HttpMethod.GET, "/api/users", "/api/sales").hasRole("ADMIN")

                .requestMatchers(HttpMethod.POST, "/api/store", "/api/items/*").hasRole("STORE")
                .requestMatchers(HttpMethod.PUT, "/api/store/*", "/api/items/*").hasRole("STORE")
                .requestMatchers(HttpMethod.DELETE, "/api/store/*", "/api/items/*").hasRole("STORE")
                .requestMatchers(HttpMethod.GET, "/api/orders/*", "/api/sales/*").hasRole("STORE")

                .requestMatchers("/api/**").authenticated()
                //API가 아닌 경로(swagger, 업로드 이미지, OAuth 로그인 등)
                .anyRequest().permitAll());

        http.oauth2Login(oauth2 -> oauth2
                .loginPage("/login")
                //authorization 요청과 관련된 상태 저장
                .authorizationEndpoint(authorization -> authorization
                        .authorizationRequestRepository(oAuth2AuthorizationRequestBasedOnCookieRepository()))
                //인증 성공시 실행할 핸들러
                .successHandler(oAuth2SuccessHandler())
                .userInfoEndpoint(userInfo -> userInfo
                        .userService(oAuth2UserCustomService)));

        http.logout(logout -> logout
                .logoutSuccessUrl("/login"));

        // /api로 시작하는 url인 경우 401 상태 코드를 반환하도록 예외 처리
        http.exceptionHandling(exception -> exception
                .defaultAuthenticationEntryPointFor(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        new AntPathRequestMatcher("/api/**")));

        return http.build();
    }


    @Bean
    public OAuth2SuccessHandler oAuth2SuccessHandler() {
        return new OAuth2SuccessHandler(tokenProvider,
                refreshTokenRepository,
                oAuth2AuthorizationRequestBasedOnCookieRepository(),
                userService
        );
    }

    @Bean
    public TokenAuthenticationFilter tokenAuthenticationFilter() {
        return new TokenAuthenticationFilter(tokenProvider);
    }

    @Bean
    public OAuth2AuthorizationRequestBasedOnCookieRepository oAuth2AuthorizationRequestBasedOnCookieRepository() {
        return new OAuth2AuthorizationRequestBasedOnCookieRepository();
    }

    @Bean
    public BCryptPasswordEncoder bCryptPasswordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
