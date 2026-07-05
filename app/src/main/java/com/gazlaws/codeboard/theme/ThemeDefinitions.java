package com.gazlaws.codeboard.theme;

public class ThemeDefinitions {

    private static int whiteColor = 0xffffffff;
    private static int blackColor = 0xff000000;

    public static ThemeInfo Default(){
        return MaterialDark();
    }

    /**
     * THE one place that maps a "Choose Theme" list index to a theme (keep in sync with
     * res/values/array.xml). Index 0 is "System Default" and follows the OS dark-mode flag.
     * This switch used to be copy-pasted in CodeBoardIME and SettingsFragment and had already
     * drifted (the settings copy ignored dark mode). Both now call here.
     */
    public static ThemeInfo byIndex(int index, boolean nightMode){
        switch (index) {
            case 0:
                return nightMode ? MaterialDark() : MaterialWhite();
            case 1:
                return MaterialDark();
            case 2:
                return MaterialWhite();
            case 3:
                return PureBlack();
            case 4:
                return White();
            case 5:
                return Blue();
            case 6:
                return Purple();
            default:
                return Default();
        }
    }


    public static ThemeInfo MaterialDark(){
        ThemeInfo theme = new ThemeInfo();
        theme.foregroundColor = whiteColor;
        theme.backgroundColor = 0xff263238;
        return theme;
    }

    public static ThemeInfo MaterialWhite(){
        ThemeInfo theme = Default();
        theme.foregroundColor = blackColor;
        theme.backgroundColor = 0xffeceff1;
        return theme;
    }

    public static ThemeInfo PureBlack(){
        ThemeInfo theme = MaterialDark();
        theme.backgroundColor = blackColor;
        return theme;
    }

    public static ThemeInfo White(){
        ThemeInfo theme = MaterialWhite();
        theme.backgroundColor = whiteColor;
        return theme;
    }

    public static ThemeInfo Blue(){
        ThemeInfo theme = MaterialDark();
        theme.backgroundColor = 0xff0d47a1;
        return theme;
    }

    public static ThemeInfo Purple(){
        ThemeInfo theme = MaterialDark();
        theme.backgroundColor = 0xff4a148c;
        return theme;
    }

}
