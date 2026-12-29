package com.example.democlient.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.annotation.RegisteredOAuth2AuthorizedClient;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.time.Instant;

import static org.springframework.security.oauth2.client.web.client.RequestAttributeClientRegistrationIdResolver.clientRegistrationId;

/**
 *   /          who is logged in (from the ID token), or a "Log in" link
 *   /tokens    the current access and refresh tokens (last characters only) - reload after ~1 minute
 *              to see a refresh: new access token AND new refresh token (rotation)
 *   /students  calls the student API with the user's access token and shows the answer
 */
@Controller
public class HomeController {

    private final RestClient studentApi;

    public HomeController(RestClient studentApi) {
        this.studentApi = studentApi;
    }

    @GetMapping("/")
    public String home(@AuthenticationPrincipal OidcUser user, Model model) {
        model.addAttribute("user", user);   // null when not logged in
        return "home";
    }

    /** Asking for the authorized client makes Spring refresh the tokens first if the access token is (nearly) expired. */
    @GetMapping("/tokens")
    public String tokens(@AuthenticationPrincipal OidcUser user,
                         @RegisteredOAuth2AuthorizedClient("idp") OAuth2AuthorizedClient client,
                         Model model) {
        OAuth2AccessToken access = client.getAccessToken();
        OAuth2RefreshToken refresh = client.getRefreshToken();
        model.addAttribute("user", user);
        model.addAttribute("accessTail", tail(access.getTokenValue()));
        model.addAttribute("accessIssued", access.getIssuedAt());
        model.addAttribute("accessExpires", access.getExpiresAt());
        model.addAttribute("accessSecondsLeft", secondsLeft(access.getExpiresAt()));
        model.addAttribute("scopes", access.getScopes());
        model.addAttribute("refreshTail", refresh == null ? "(none)" : tail(refresh.getTokenValue()));
        model.addAttribute("refreshIssued", refresh == null ? null : refresh.getIssuedAt());
        return "home";
    }

    @GetMapping("/students")
    public String students(@AuthenticationPrincipal OidcUser user, Model model) {
        model.addAttribute("user", user);
        try {
            String body = studentApi.get()
                    .uri("/students")
                    .attributes(clientRegistrationId("idp"))     // send the access token of this login
                    .retrieve()
                    .body(String.class);
            model.addAttribute("apiStatus", "200 OK");
            model.addAttribute("apiBody", body);
        } catch (RestClientResponseException e) {
            model.addAttribute("apiStatus", e.getStatusCode().value() + " " + e.getStatusText());
            model.addAttribute("apiBody", e.getResponseBodyAsString());
        }
        return "home";
    }

    /** Only the last characters: enough to see that a token changed, never enough to use it. */
    private static String tail(String token) {
        return "…" + token.substring(Math.max(0, token.length() - 10));
    }

    private static long secondsLeft(Instant expiresAt) {
        return expiresAt == null ? -1 : Math.max(0, Duration.between(Instant.now(), expiresAt).toSeconds());
    }
}
