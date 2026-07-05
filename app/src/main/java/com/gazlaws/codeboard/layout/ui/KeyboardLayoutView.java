package com.gazlaws.codeboard.layout.ui;

import java.util.ArrayList;
import java.util.Collection;

import android.content.Context;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;

import com.gazlaws.codeboard.layout.Definitions;
import com.gazlaws.codeboard.theme.UiTheme;

public class KeyboardLayoutView extends ViewGroup {

    private final UiTheme uiTheme;

    public KeyboardLayoutView(Context context, UiTheme uiTheme) {
        super(context);
        setBackgroundColor(uiTheme.backgroundColor);
        this.uiTheme = uiTheme;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {

        DisplayMetrics metrics = getContext().getResources().getDisplayMetrics();

        int availableHeight = metrics.heightPixels;
        int availableWidth = metrics.widthPixels;

        float keyboardSize = availableHeight > availableWidth
                ? uiTheme.portraitSize
                : uiTheme.landscapeSize;

        setMeasuredDimension(availableWidth, (int)(availableHeight * keyboardSize));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        final int count = getChildCount();
        for (int i = 0; i < count; i++) {
            final View child = getChildAt(i);
            child.layout(l,t,r,b);
        }
    }

    public void applyShiftModifier(boolean shiftPressed, boolean capsLocked){
        for (KeyboardButtonView button : getKeyboardButtons()){
             button.applyShiftModifier(shiftPressed, capsLocked);
        }
    }

    public void applyCtrlModifier(boolean ctrlPressed, boolean ctrlLocked){
        for (KeyboardButtonView button : getKeyboardButtons()){
            button.applyCtrlModifier(ctrlPressed, ctrlLocked);
        }
    }

    /** True if this layout holds a {suggest} key, so the IME can skip spellcheck work otherwise. */
    public boolean hasSuggestionKey(){
        for (KeyboardButtonView button : getKeyboardButtons()){
            if (button.getKeyCode() == Definitions.CODE_SUGGESTION){
                return true;
            }
        }
        return false;
    }

    /** Shows the spellchecker's correction on the {suggest} key(s); an empty string blanks them. */
    public void setSuggestion(String text){
        for (KeyboardButtonView button : getKeyboardButtons()){
            if (button.getKeyCode() == Definitions.CODE_SUGGESTION){
                button.setDynamicLabel(text);
            }
        }
    }

    private Collection<KeyboardButtonView> getKeyboardButtons(){
        int childCount = this.getChildCount();
        ArrayList<KeyboardButtonView> list = new ArrayList<>(childCount);
        for (int i=0; i<childCount; i++){
            View child = getChildAt(i);
            if (child instanceof KeyboardButtonView){
                list.add((KeyboardButtonView)child);
            }
        }
        return list;
    }
}
