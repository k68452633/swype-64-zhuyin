from pathlib import Path
root=Path('src')
p=root/'apktool.yml'
assert 'versionCode: 1081607' in p.read_text()
p.write_text(p.read_text().replace('1081607','1081608').replace('nine7','nine8'))
d=root/'smali/com/nuance/swype/input'
p=d/'UserPreferences.smali'
s=p.read_text()
a=s.index('.method public final getKeyboardScalePortrait()F')
b=s.index('.end method',a)
part=s[a:b]
assert 'const/high16 v1, 0x3f800000' in part
part=part.replace('const/high16 v1, 0x3f800000    # 1.0f','const v1, 0x3f99999a    # 1.2f')
p.write_text(s[:a]+part+s[b:])
p=d/'InputView.smali'
s=p.read_text()
pos=s.index('# direct methods')
s=s[:pos]+'''.field private nineLit:Lcom/nuance/swype/input/KeyboardEx$Key;

'''+s[pos:]
s+="""
.method public final nineLight(II)V
    .locals 4
    const/4 v0, 0x0
    if-ltz p1, :change
    if-ltz p2, :change
    invoke-virtual {p0, p1, p2}, Lcom/nuance/swype/input/InputView;->getKeyIndices(II)I
    move-result v1
    if-ltz v1, :change
    invoke-virtual {p0, v1}, Lcom/nuance/swype/input/KeyboardViewEx;->getKey(I)Lcom/nuance/swype/input/KeyboardEx$Key;
    move-result-object v0
    :change
    iget-object v1, p0, Lcom/nuance/swype/input/InputView;->nineLit:Lcom/nuance/swype/input/KeyboardEx$Key;
    if-eq v0, v1, :done
    iput-object v0, p0, Lcom/nuance/swype/input/InputView;->nineLit:Lcom/nuance/swype/input/KeyboardEx$Key;
    if-eqz v1, :light
    const/4 v2, 0x0
    iput-boolean v2, v1, Lcom/nuance/swype/input/KeyboardEx$Key;->pressed:Z
    invoke-virtual {p0, v1}, Lcom/nuance/swype/input/KeyboardViewEx;->invalidateKey(Lcom/nuance/swype/input/KeyboardEx$Key;)V
    :light
    if-eqz v0, :done
    const/4 v2, 0x1
    iput-boolean v2, v0, Lcom/nuance/swype/input/KeyboardEx$Key;->pressed:Z
    invoke-virtual {p0, v0}, Lcom/nuance/swype/input/KeyboardViewEx;->invalidateKey(Lcom/nuance/swype/input/KeyboardEx$Key;)V
    :done
    return-void
.end method
"""
p.write_text(s)
p=d/'IME.smali'
s=p.read_text()
line='    invoke-super/range {p0 .. p6}, Landroid/inputmethodservice/InputMethodService;->onUpdateSelection(IIIIII)V'
assert s.count(line)==1
s=s.replace(line,line+'''
    invoke-static {p3, p4, p5, p6}, Ltw/nine/Local;->selection(IIII)Z
    move-result v0
    if-eqz v0, :nine_legacy_selection
    return-void
    :nine_legacy_selection''')
pos=s.index('    .prologue',s.index('.method public onFinishInput()V'))+len('    .prologue')
s=s[:pos]+'\n    invoke-static {}, Ltw/nine/Local;->finish()V\n'+s[pos:]
p.write_text(s)
# Avoid vintage input cache for the local composing session.
s=s.replace('# interfaces\n','# interfaces\n.implements Ltw/nine/Preedit$Editor;\n',1)
s+="""
.method public final nineConnection()Landroid/view/inputmethod/InputConnection;
    .locals 1
    invoke-super {p0}, Landroid/inputmethodservice/InputMethodService;->getCurrentInputConnection()Landroid/view/inputmethod/InputConnection;
    move-result-object v0
    return-object v0
.end method
"""
p.write_text(s)
