package tw.nine;

// Both symbol pages belong to the English panel.
enum PanelMode {
 ZHUYIN, ENGLISH, DIGITS;
 String languageLabel(){return this==ENGLISH?"注音":"EN";}
 String numbersLabel(){return this==DIGITS?"符號":"123";}
 PanelMode languageTarget(){return this==ENGLISH?ZHUYIN:ENGLISH;}
 boolean canOpenDigits(){return this!=DIGITS;}
}
