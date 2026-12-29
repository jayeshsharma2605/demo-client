package com.example.democlient.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProvider;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.RefreshTokenOAuth2AuthorizedClientProvider;
import org.springframework.security.oauth2.client.oidc.authentication.OidcAuthorizedClientRefreshedEventListener;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.client.web.client.OAuth2ClientHttpRequestInterceptor;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.client.RestClient;

/**
 * demo-client is an OAuth 2.1 / OpenID Connect CLIENT of auth-server.
 *
 *   Login   : oauth2Login() sends the browser to auth-server (authorization code + PKCE), receives the code,
 *             exchanges it for tokens with its client secret, checks the ID token, starts its own session.
 *   API     : a RestClient that adds "Authorization: Bearer <user's access token>" to every call,
 *             and refreshes the access token first when it has (nearly) expired.
 *   Logout  : ends this app's session, then sends the browser to auth-server's /connect/logout so the
 *             auth-server session (the SSO) ends too: single logout.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   ClientRegistrationRepository registrations) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/error", "/favicon.ico").permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(login -> login
                        .authorizationEndpoint(endpoint -> endpoint
                                .authorizationRequestResolver(pkceAuthorizationRequestResolver(registrations))))
                .oauth2Client(Customizer.withDefaults())
                .logout(logout -> logout.logoutSuccessHandler(singleLogout(registrations)));
        return http.build();
    }

    /**
     * PKCE for this confidential client too: OAuth 2.1 recommends it for every client, and auth-server
     * requires it (requireProofKey). Spring adds PKCE automatically only for public clients.
     */
    private DefaultOAuth2AuthorizationRequestResolver pkceAuthorizationRequestResolver(
            ClientRegistrationRepository registrations) {
        DefaultOAuth2AuthorizationRequestResolver resolver =
                new DefaultOAuth2AuthorizationRequestResolver(registrations, "/oauth2/authorization");
        resolver.setAuthorizationRequestCustomizer(OAuth2AuthorizationRequestCustomizers.withPkce());
        return resolver;
    }

    /** After the local logout: go to auth-server's end_session_endpoint, then come back to "/". */
    private OidcClientInitiatedLogoutSuccessHandler singleLogout(ClientRegistrationRepository registrations) {
        OidcClientInitiatedLogoutSuccessHandler handler = new OidcClientInitiatedLogoutSuccessHandler(registrations);
        handler.setPostLogoutRedirectUri("{baseUrl}/");   // must equal the post-logout URI registered at auth-server
        return handler;
    }

    /**
     * Gets a valid access token for the logged-in user: uses the current one, or refreshes it when expired.
     *
     * A refresh also returns a NEW ID token, and auth-server forgets the old one. The refresh provider
     * therefore announces every refresh (an event), and OidcAuthorizedClientRefreshedEventListener below
     * puts the new ID token into the logged-in user. Without this, logout would send the OLD ID token as
     * id_token_hint and auth-server would answer "invalid_token": single logout breaks after the first refresh.
     */
    @Bean
    public OAuth2AuthorizedClientManager authorizedClientManager(ClientRegistrationRepository registrations,
                                                                 OAuth2AuthorizedClientRepository authorizedClients,
                                                                 ApplicationEventPublisher events) {
        RefreshTokenOAuth2AuthorizedClientProvider refresh = new RefreshTokenOAuth2AuthorizedClientProvider();
        refresh.setApplicationEventPublisher(events);
        OAuth2AuthorizedClientProvider provider = OAuth2AuthorizedClientProviderBuilder.builder()
                .authorizationCode()
                .provider(refresh)       // access token (nearly) expired -> refresh_token grant at /oauth2/token
                .build();
        DefaultOAuth2AuthorizedClientManager manager =
                new DefaultOAuth2AuthorizedClientManager(registrations, authorizedClients);
        manager.setAuthorizedClientProvider(provider);
        return manager;
    }

    /** After a refresh: replaces the user's ID token with the new one (so logout sends a token auth-server knows). */
    @Bean
    public OidcAuthorizedClientRefreshedEventListener oidcAuthorizedClientRefreshedEventListener() {
        return new OidcAuthorizedClientRefreshedEventListener();
    }

    /** Calls the student API with the user's access token (refreshed automatically when needed). */
    @Bean
    public RestClient studentApi(OAuth2AuthorizedClientManager authorizedClientManager,
                                 @Value("${app.student-api.base-url}") String baseUrl) {
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestInterceptor(new OAuth2ClientHttpRequestInterceptor(authorizedClientManager))
                .build();
    }
}
