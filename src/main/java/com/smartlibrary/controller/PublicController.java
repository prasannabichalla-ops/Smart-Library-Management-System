package com.smartlibrary.controller;

import com.smartlibrary.model.MemberForm;
import com.smartlibrary.service.BookService;
import com.smartlibrary.service.MemberService;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/** Pages anyone can open: home, student login, admin login, registration. */
@Controller
public class PublicController {

    private final BookService books;
    private final MemberService members;

    public PublicController(BookService books, MemberService members) {
        this.books = books;
        this.members = members;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("featured", books.featured(6));
        model.addAttribute("categories", books.categories().stream().limit(6).toList());
        model.addAttribute("titleCount", books.countTitles());
        return "index";
    }

    @GetMapping("/login")
    public String studentLogin(@RequestParam(required = false) String error,
                               @RequestParam(required = false) String email,
                               Model model) {
        model.addAttribute("error", loginMessage(error));
        model.addAttribute("email", clean(email));
        return "login";
    }

    @GetMapping("/admin/login")
    public String adminLogin(@RequestParam(required = false) String error,
                             @RequestParam(required = false) String email,
                             Model model) {
        model.addAttribute("error", loginMessage(error));
        model.addAttribute("email", clean(email));
        return "admin/login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("form", new MemberForm());
        addRegisterLists(model);
        return "register";
    }

    @PostMapping("/register")
    public String register(@ModelAttribute("form") MemberForm form, Model model) {
        List<String> errors = members.validate(form);
        if (errors.isEmpty()) {
            try {
                members.createStudent(form);       // role is always "student"
                return "redirect:/login?registered";
            } catch (DataAccessException e) {
                errors = List.of("That email address is already registered.");
            } catch (RuntimeException e) {
                errors = List.of(e.getMessage());
            }
        }
        form.setPassword("");                      // never send the password back to the browser
        model.addAttribute("errors", errors);
        addRegisterLists(model);
        return "register";
    }

    private void addRegisterLists(Model model) {
        model.addAttribute("branches", MemberService.BRANCHES);
        model.addAttribute("years", MemberService.YEARS);
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    private static String loginMessage(String code) {
        if (code == null) return null;
        return switch (code) {
            case "email" -> "We couldn't find an account with that email address. Check the spelling or create a new account.";
            case "password" -> "That password is not correct. Please try again.";
            case "portal-admin" -> "This is an administrator account. Please use the Admin Login page instead.";
            case "portal-student" -> "This is a student account. Please use the Student Login page instead.";
            default -> "We couldn't sign you in. Please try again.";
        };
    }
}
