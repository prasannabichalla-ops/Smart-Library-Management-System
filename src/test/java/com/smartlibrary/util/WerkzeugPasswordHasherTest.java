package com.smartlibrary.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks that passwords made by the old Flask app (Werkzeug) are still recognised. */
class WerkzeugPasswordHasherTest {

    private static final String SCRYPT =
            "scrypt:32768:8:1$nqMgviom0WAShLG7$c0cba6331bf098eedb64cee31f65a52e02d550387731423988fbb9b47afda373"
          + "f021092ff230d8f398240a7d757fa317f70d4956c7ed5cbacb46a87cd936c930";
    private static final String PBKDF2 =
            "pbkdf2:sha256:1000000$WxYRpjMJbKODnnCs$5af3c70cf16a8afda6c896965a4b658b64265074ed116225cfe103ace5156e2a";

    @Test
    void acceptsCorrectScryptPassword() {
        assertTrue(WerkzeugPasswordHasher.matches("Test#Pass1", SCRYPT));
    }

    @Test
    void rejectsWrongScryptPassword() {
        assertFalse(WerkzeugPasswordHasher.matches("test#pass1", SCRYPT));
    }

    @Test
    void acceptsPbkdf2WithUnicodePassword() {
        assertTrue(WerkzeugPasswordHasher.matches("pässwörd✓", PBKDF2));
    }

    @Test
    void ignoresGarbage() {
        assertFalse(WerkzeugPasswordHasher.matches("x", "scrypt:oops$a$b"));
        assertFalse(WerkzeugPasswordHasher.isWerkzeugHash("$2a$10$abcdefghijklmnopqrstuv"));
    }
}
