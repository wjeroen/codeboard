package com.gazlaws.codeboard.layout.builder;

import com.gazlaws.codeboard.layout.Box;
import com.gazlaws.codeboard.layout.Key;

import org.junit.Test;

import java.util.ArrayList;

import static org.junit.Assert.*;

public class KeyboardLayoutRowBuilderTest {

    private Box defaultBox = Box.create(0,0,100,10);

    @Test
    public void setBox_doesNotThrow() {
        builder().setBox(Box.create(0, 600, 320, 32));
    }

    @Test
    public void addKey_canBeCalledMultipleTimes() {
        builder().setBox(defaultBox).addKey(new KeyInfo()).addKey(new KeyInfo()).addKey(new KeyInfo());
    }

    @Test
    public void build_returnsCorrectNumberOfKeys() throws KeyboardLayoutException {
        assertEquals(2, builder().setBox(defaultBox).addKey(new KeyInfo()).addKey(new KeyInfo()).build().size());
    }

    @Test
    public void build_proportinallySplitsAvaiableWidth() throws KeyboardLayoutException {
        ArrayList<Key> result = buildTwoKeysRow();
        assertEquals(result.get(0).box.width, 25, 0.01);
        assertEquals(result.get(1).box.width, 75, 0.01);
    }

    @Test
    public void build_usesAllAvaiableHeight() throws KeyboardLayoutException {
        ArrayList<Key> result = buildTwoKeysRow();
        assertEquals(result.get(0).box.height, 10, 0.01);
    }

    @Test
    public void build_addsGapBetweenKeys() throws KeyboardLayoutException {
        ArrayList<Key> result = buildTwoKeysRow(20);
        assertEquals(result.get(0).box.width, 20, 0.01);
        assertEquals(result.get(1).box.width, 60, 0.01);
    }

    // --- Split engine characterization tests (buildSplit / insertMidpointGap) --------------
    // These pin the CURRENT behaviour before any row/split refactor: the gap width, the equal
    // half widths, and where the midpoint marker lands. The box is 100 wide, so widths read
    // as percentages.

    @Test
    public void buildSplit_reservesGapFractionAndEqualHalves() throws KeyboardLayoutException {
        // 2 keys | marker (20% gap) | 2 keys: halves are (100-20)/2 = 40 wide, keys 20 each.
        ArrayList<Key> result = builder().setBox(defaultBox)
                .addKey(key(1)).addKey(key(1)).addKey(splitMarker(0.2f)).addKey(key(1)).addKey(key(1))
                .build();
        assertEquals(4, result.size()); // the marker itself builds no key
        assertEquals(0, result.get(0).box.x, 0.01);
        assertEquals(20, result.get(0).box.width, 0.01);
        assertEquals(20, result.get(1).box.x, 0.01);
        // right half starts after halfWidth (40) + gap (20)
        assertEquals(60, result.get(2).box.x, 0.01);
        assertEquals(80, result.get(3).box.x, 0.01);
        // the actual centre gap equals the marker's fraction of the row width
        float leftEdgeOfRightHalf = result.get(2).box.x;
        float rightEdgeOfLeftHalf = result.get(1).box.x + result.get(1).box.width;
        assertEquals(20, leftEdgeOfRightHalf - rightEdgeOfLeftHalf, 0.01);
    }

    @Test
    public void buildSplit_sidesShareTheirHalfIndependently() throws KeyboardLayoutException {
        // 1 key | marker (20%) | 3 keys: the lone left key gets the whole 40, right keys 40/3.
        ArrayList<Key> result = builder().setBox(defaultBox)
                .addKey(key(1)).addKey(splitMarker(0.2f))
                .addKey(key(1)).addKey(key(1)).addKey(key(1))
                .build();
        assertEquals(40, result.get(0).box.width, 0.01);
        assertEquals(40f / 3f, result.get(1).box.width, 0.01);
        assertEquals(60, result.get(1).box.x, 0.01);
    }

    @Test
    public void buildSplit_clampsGapFractionAtEightyPercent() throws KeyboardLayoutException {
        ArrayList<Key> result = builder().setBox(defaultBox)
                .addKey(key(1)).addKey(splitMarker(0.9f)).addKey(key(1))
                .build();
        assertEquals(10, result.get(0).box.width, 0.01); // halves = (100-80)/2
        assertEquals(90, result.get(1).box.x, 0.01);
    }

    @Test
    public void buildSplit_treatsNegativeGapAsZero() throws KeyboardLayoutException {
        ArrayList<Key> result = builder().setBox(defaultBox)
                .addKey(key(1)).addKey(splitMarker(-0.5f)).addKey(key(1))
                .build();
        assertEquals(50, result.get(0).box.width, 0.01);
        assertEquals(50, result.get(1).box.x, 0.01);
    }

    @Test
    public void insertMidpointGap_evenRowSplitsInTheMiddle() throws KeyboardLayoutException {
        KeyboardLayoutRowBuilder b = builder().setBox(defaultBox)
                .addKey(key(1)).addKey(key(1)).addKey(key(1)).addKey(key(1));
        b.insertMidpointGap(0.2f, 12.5f);
        ArrayList<Key> result = b.build();
        assertEquals(4, result.size());
        // two keys per side. The right half starts at 40 + 20
        assertEquals(60, result.get(2).box.x, 0.01);
    }

    @Test
    public void insertMidpointGap_oddRowGivesLeftSideTheExtraKey() throws KeyboardLayoutException {
        KeyboardLayoutRowBuilder b = builder().setBox(defaultBox)
                .addKey(key(1)).addKey(key(1)).addKey(key(1)).addKey(key(1)).addKey(key(1));
        b.insertMidpointGap(0.2f, 12.5f);
        ArrayList<Key> result = b.build();
        // 3 keys left (40/3 each), 2 keys right (20 each) starting at 60
        assertEquals(40f / 3f, result.get(0).box.width, 0.01);
        assertEquals(60, result.get(3).box.x, 0.01);
        assertEquals(20, result.get(3).box.width, 0.01);
    }

    @Test
    public void insertMidpointGap_splitsByWidthNotKeyCount() throws KeyboardLayoutException {
        // Sizes 2,1,1 (total 4): the cumulative width reaches half (2) after the first key,
        // so the wide key alone forms the left half.
        KeyboardLayoutRowBuilder b = builder().setBox(defaultBox)
                .addKey(key(2)).addKey(key(1)).addKey(key(1));
        b.insertMidpointGap(0.2f, 12.5f);
        ArrayList<Key> result = b.build();
        assertEquals(40, result.get(0).box.width, 0.01);
        assertEquals(60, result.get(1).box.x, 0.01);
        assertEquals(20, result.get(1).box.width, 0.01);
    }

    @Test
    public void insertMidpointGap_skipsRowsWiderThanMaxUnits() throws KeyboardLayoutException {
        KeyboardLayoutRowBuilder b = builder().setBox(defaultBox);
        for (int i = 0; i < 14; i++) {
            b.addKey(key(1));
        }
        b.insertMidpointGap(0.2f, 12.5f); // 14 units > 12.5: must stay full-width
        ArrayList<Key> result = b.build();
        assertEquals(14, result.size());
        assertEquals(100f / 14f, result.get(0).box.width, 0.01);
        assertEquals(50, result.get(7).box.x, 0.01); // continuous, no gap at the middle
    }

    @Test
    public void insertMidpointGap_isANoopForSingleKeyRows() throws KeyboardLayoutException {
        KeyboardLayoutRowBuilder b = builder().setBox(defaultBox).addKey(key(1));
        b.insertMidpointGap(0.2f, 12.5f);
        ArrayList<Key> result = b.build();
        assertEquals(1, result.size());
        assertEquals(100, result.get(0).box.width, 0.01);
    }

    private KeyboardLayoutRowBuilder builder() {
        return new KeyboardLayoutRowBuilder();
    }

    private KeyInfo key(float size) {
        KeyInfo k = new KeyInfo();
        k.size = size;
        return k;
    }

    private KeyInfo splitMarker(float fraction) {
        KeyInfo k = new KeyInfo();
        k.size = fraction;
        k.isSpacer = true;
        k.isSplitGap = true;
        return k;
    }

    private ArrayList<Key> buildTwoKeysRow() throws KeyboardLayoutException {
        return buildTwoKeysRow(0);
    }

    private ArrayList<Key> buildTwoKeysRow(float gap) throws KeyboardLayoutException {
        KeyInfo keyA = new KeyInfo();
        keyA.size = 1;
        KeyInfo keyB = new KeyInfo();
        keyB.size = 3;
        return builder().setBox(defaultBox)
                .setGap(gap)
                .addKey(keyA).addKey(keyB).build();
    }
}