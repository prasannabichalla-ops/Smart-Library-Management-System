package com.smartlibrary.controller;

import com.smartlibrary.service.LibraryException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.function.Supplier;

/**
 * Runs an action and turns the result into a green "success" or red "error" message
 * that appears once on the next page.
 */
final class Flash {

    private static final Logger log = LoggerFactory.getLogger(Flash.class);

    private Flash() { }

    static boolean run(RedirectAttributes ra, Supplier<String> action) {
        try {
            ra.addFlashAttribute("success", action.get());
            return true;
        } catch (LibraryException e) {
            ra.addFlashAttribute("error", e.getMessage());
        } catch (DataAccessException e) {
            log.error("Database problem", e);
            ra.addFlashAttribute("error", "A database problem occurred. Nothing was changed - please try again.");
        }
        return false;
    }
}
