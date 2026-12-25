package io.github.arturkasumov.reviewsync.controller;

import io.github.arturkasumov.reviewsync.dto.response.CurrentUserResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthenticationController {

    @GetMapping("/me")
    @ResponseStatus(HttpStatus.OK)
    public CurrentUserResponse getCurrentUser(@AuthenticationPrincipal OidcUser user, CsrfToken csrfToken) {
        return new CurrentUserResponse(
                Long.parseLong(user.getSubject()),
                user.getFullName(),
                user.getPreferredUsername(),
                user.getPicture(),
                csrfToken.getToken(),
                csrfToken.getHeaderName()
        );
    }
}
