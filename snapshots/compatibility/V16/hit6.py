from pathlib import Path
root=Path('src')
p=root/'apktool.yml'
assert 'versionCode: 1081605' in p.read_text()
p.write_text(p.read_text().replace('1081605','1081606').replace('nine5','nine6'))
def replace_method(path, signature, old_call, body):
    p=root/'smali/com/nuance'/path
    s=p.read_text()
    a=s.index('.method '+signature+'\n')+len('.method '+signature+'\n')
    b=s.index('.end method',a)
    assert old_call in s[a:b]
    p.write_text(s[:a]+body.lstrip('\n')+s[b:])
# Hit-test the keys that actually belong to this keyboard view. Use their
# existing edge rules. No global keyboard cache, DPI assumptions or XT9 state.
replace_method('swype/input/InputView.smali','protected getKeyIndices(II)I','->getKeyIndexByTap(','''
    .locals 5
    iget-object v0, p0, Lcom/nuance/swype/input/KeyboardViewEx;->mKeys:[Lcom/nuance/swype/input/KeyboardEx$Key;
    if-eqz v0, :miss
    array-length v1, v0
    const/4 v2, 0x0
    :loop
    if-ge v2, v1, :miss
    aget-object v3, v0, v2
    if-eqz v3, :next
    iget-boolean v4, v3, Lcom/nuance/swype/input/KeyboardEx$Key;->visible:Z
    if-eqz v4, :next
    invoke-virtual {v3, p1, p2}, Lcom/nuance/swype/input/KeyboardEx$Key;->isInside(II)Z
    move-result v4
    if-nez v4, :found
    :next
    add-int/lit8 v2, v2, 0x1
    goto :loop
    :miss
    const/4 v2, -0x1
    :found
    return v2
''')
# Leave the native declaration for JNI registration. Any other legacy 
# caller should receive the existing "no key" sentinel, never enter JNI.
replace_method('input/swypecorelib/XT9CoreInput.smali','public getKeyIndexByTap(II)I','->common_getKeyIndexByTap(','''
    .locals 1
    const/4 v0, -0x1
    return v0
''')
