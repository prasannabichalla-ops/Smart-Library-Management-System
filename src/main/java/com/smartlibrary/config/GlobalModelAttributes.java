package com.smartlibrary.config;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Makes the signed-in person available to every page as "${me}" (null when nobody is signed in). */
@ControllerAdvice
public class GlobalModelAttributes {

    @ModelAttribute("me")
    public AppUserDetails me(@AuthenticationPrincipal AppUserDetails user) {
        return user;
    }
}
