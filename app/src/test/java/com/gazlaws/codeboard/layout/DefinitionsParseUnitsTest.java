package com.gazlaws.codeboard.layout;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Characterization tests for Definitions.parseUnits, the custom-row token parser. These pin the
 * exact splitting rules (tokens vs literal characters vs lone/unknown braces) so refactors of the
 * row-customization logic can't silently change what users' saved rows build into.
 */
public class DefinitionsParseUnitsTest {

    @Test
    public void plainCharactersBecomeOneUnitEach() {
        assertEquals(Arrays.asList("a", "b", "c"), Definitions.parseUnits("abc"));
    }

    @Test
    public void emptyStringGivesNoUnits() {
        assertTrue(Definitions.parseUnits("").isEmpty());
    }

    @Test
    public void defaultSymRowWithLoneBracesStaysLiteral() {
        // The stock SYM row contains { and } as typing keys; they must never be eaten as tokens.
        List<String> units = Definitions.parseUnits("\\|/[]{}<>:");
        assertEquals(Arrays.asList("\\", "|", "/", "[", "]", "{", "}", "<", ">", ":"), units);
    }

    @Test
    public void knownTokensBecomeSingleUnits() {
        assertEquals(Arrays.asList("{esc}", "{tab}"), Definitions.parseUnits("{esc}{tab}"));
    }

    @Test
    public void tokensMixWithPlainCharacters() {
        assertEquals(Arrays.asList("a", "{left}", "b"), Definitions.parseUnits("a{left}b"));
    }

    @Test
    public void unknownTokenStaysLiteralCharacters() {
        assertEquals(Arrays.asList("{", "f", "o", "o", "}"), Definitions.parseUnits("{foo}"));
    }

    @Test
    public void emptyBracePairStaysLiteral() {
        assertEquals(Arrays.asList("{", "}"), Definitions.parseUnits("{}"));
    }

    @Test
    public void unclosedBraceStaysLiteral() {
        assertEquals(Arrays.asList("{", "e", "s", "c"), Definitions.parseUnits("{esc"));
    }

    @Test
    public void tokenNamesAreCaseInsensitive() {
        // The unit keeps the user's casing; recognition (and later dispatch) lowercases.
        assertEquals(Arrays.asList("{ESC}"), Definitions.parseUnits("{ESC}"));
    }

    @Test
    public void functionKeysF1ToF12AreTokens_f13IsNot() {
        assertEquals(Arrays.asList("{f1}", "{f12}"), Definitions.parseUnits("{f1}{f12}"));
        assertEquals(Arrays.asList("{", "f", "1", "3", "}"), Definitions.parseUnits("{f13}"));
    }

    @Test
    public void suggestIsAKnownToken() {
        assertEquals(Arrays.asList("{suggest}"), Definitions.parseUnits("{suggest}"));
    }

    @Test
    public void defaultActionRowParsesToNineTokens() {
        assertEquals(
                Arrays.asList("{esc}", "{tab}", "{emoji}", "{left}", "{down}", "{up}", "{right}",
                        "{settings}", "{sym}"),
                Definitions.parseUnits("{esc}{tab}{emoji}{left}{down}{up}{right}{settings}{sym}"));
    }
}
