package com.gazlaws.codeboard;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import com.gazlaws.codeboard.layout.Box;
import com.gazlaws.codeboard.layout.Definitions;
import com.gazlaws.codeboard.layout.Key;
import com.gazlaws.codeboard.layout.builder.KeyboardLayoutBuilder;
import com.gazlaws.codeboard.layout.builder.KeyboardLayoutException;

import org.junit.Test;

import static junit.framework.TestCase.assertNotNull;
import static junit.framework.TestCase.assertTrue;

public class DefinitionsTest {

    @Test
    public void addCustomRow_actionRowTokens_producesValidResult() throws KeyboardLayoutException {
        Context appContext = ApplicationProvider.getApplicationContext();
        Definitions definitions = new Definitions(appContext);
        KeyboardLayoutBuilder builder = builder();
        // The default action row: every unit is a special-key token.
        definitions.addCustomRow(builder,
                "{esc}{tab}{emoji}{left}{down}{up}{right}{settings}{sym}", 0f);
        validate(builder);
    }

    @Test
    public void addCustomRow_literalBracesStayLiteral() throws KeyboardLayoutException {
        Context appContext = ApplicationProvider.getApplicationContext();
        Definitions definitions = new Definitions(appContext);
        KeyboardLayoutBuilder builder = builder();
        // The default SYM row 2: lone/unknown braces must stay ordinary character keys.
        definitions.addCustomRow(builder, "\\|/[]{}<>:", 0f);
        validate(builder);
    }

    @Test
    public void addBottomRow_producesValidResult() throws KeyboardLayoutException {
        Context appContext = ApplicationProvider.getApplicationContext();
        Definitions definitions = new Definitions(appContext);
        KeyboardLayoutBuilder builder = builder();
        definitions.addBottomRow(builder, ",", ".", 0f);
        validate(builder);
    }

    @Test
    public void addFKeyRow_producesValidResult() throws KeyboardLayoutException {
        Context appContext = ApplicationProvider.getApplicationContext();
        Definitions definitions = new Definitions(appContext);
        KeyboardLayoutBuilder builder = builder();
        definitions.addFKeyRow(builder, "{f1}{f2}{f3}{f4}{f5}{f6}{f7}", 0f);
        validate(builder);
    }


    @Test
    public void addQwertyRows() throws KeyboardLayoutException {
        Context appContext = ApplicationProvider.getApplicationContext();
        Definitions definitions = new Definitions(appContext);
        KeyboardLayoutBuilder builder = builder();
        definitions.addQwertyRows(builder);
        validate(builder);
    }

    @Test
    public void addQwertzRows() throws KeyboardLayoutException {
        Context appContext = ApplicationProvider.getApplicationContext();
        Definitions definitions = new Definitions(appContext);
        KeyboardLayoutBuilder builder = builder();
        definitions.addQwertzRows(builder, 0f); // 0 = not split
        validate(builder);
    }

    @Test
    public void addAzertyRows() throws KeyboardLayoutException {
        Context appContext = ApplicationProvider.getApplicationContext();
        Definitions definitions = new Definitions(appContext);
        KeyboardLayoutBuilder builder = builder();
        definitions.addAzertyRows(builder, 0f); // 0 = not split
        validate(builder);
    }

    @Test
    public void addClipboardRow() throws KeyboardLayoutException {
        Context appContext = ApplicationProvider.getApplicationContext();
        Definitions definitions = new Definitions(appContext);
        KeyboardLayoutBuilder builder = builder();
        definitions.addClipboardActions(builder);
        validate(builder);
    }


    private void validate(KeyboardLayoutBuilder builder) throws KeyboardLayoutException {
        for(Key key : builder.build()){
            assertNotNull(key.info);
            assertNotNull(key.box);
            // a real key must have a code or output text. Spacer gaps (home-row insets, split
            // gaps) legitimately have neither
            assertTrue(key.info.isSpacer || key.info.code != 0 || key.info.outputText != null);
        }
    }

    private KeyboardLayoutBuilder builder() {
        Context appContext = ApplicationProvider.getApplicationContext();
        return new KeyboardLayoutBuilder(appContext).setBox(Box.create(0,0,1,1));
    }
}