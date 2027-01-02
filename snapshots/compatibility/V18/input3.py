from pathlib import Path
root=Path('src')
def edit(name,func):
 p=root/('smali/com/nuance/swype/input/'+name+'.smali')
 p.write_text(func(p.read_text()))
def body(s,sig,fn):
 a=s.index('.method '+sig);b=s.index('.end method',a)
 t=fn(s[a:b]);assert t!=s[a:b],sig
 return s[:a]+t+s[b:]
def tag(s,sig,fn):
 return body(s,sig,lambda b:b.replace('.prologue','.prologue\n    invoke-static {}, Ltw/nine/Compat;->'+fn+'()V',1))
p=root/'apktool.yml'
p.write_text(p.read_text().replace('1081602','1081603').replace('nine2','nine3'))
def ime(s):
 s=tag(s,'public onPress(I)V','press')
 s=tag(s,'public onKey(','key')
 s=tag(s,'public onRelease(I)V','release')
 return s
edit('IME',ime)
edit('InputView',lambda s:tag(s,'public onTouchEvent(','touch'))
edit('chinese/CJKCandidatesListView',lambda s:tag(s,'protected onDraw(','draw'))
def chinese(s):
 s=tag(s,'public handleCharKey(','symbol')
 return body(s,'public handleCharKey(',lambda b:b.replace(':nine_continue\n    .param',':nine_continue\n    .param').replace('    :nine_continue\n','    :nine_continue\n    invoke-static {}, Ltw/nine/Compat;->engine()V\n'))
edit('chinese/ChineseInputView',chinese)
def wire(s):
 s=s.replace('# interfaces','# interfaces\n.implements Ltw/nine/Tap$Board;',1)
 s=body(s,'public onTouchEvent(',lambda b:b.replace('    .line 1523','''    invoke-static {p0, p1}, Ltw/nine/Tap;->route(Ltw/nine/Tap$Board;Landroid/view/MotionEvent;)Z
    move-result v0
    if-nez v0, :goto_0
    .line 1523'''))
 return s+"""
.method public final nineSend(IIJ)V
    .locals 4
    iget-object v0, p0, Lcom/nuance/swype/input/KeyboardViewEx;->mKeys:[Lcom/nuance/swype/input/KeyboardEx$Key;
    if-eqz v0, :done
    invoke-virtual {p0, p1, p2}, Lcom/nuance/swype/input/KeyboardViewEx;->getKeyIndices(II)I
    move-result v0
    if-ltz v0, :done
    invoke-virtual {p0, v0}, Lcom/nuance/swype/input/KeyboardViewEx;->getKey(I)Lcom/nuance/swype/input/KeyboardEx$Key;
    move-result-object v1
    if-eqz v1, :done
    iget-object v2, v1, Lcom/nuance/swype/input/KeyboardEx$Key;->codes:[I
    if-eqz v2, :done
    array-length v2, v2
    if-eqz v2, :done
    invoke-virtual {p0, v1}, Lcom/nuance/swype/input/KeyboardViewEx;->getKeycode(Lcom/nuance/swype/input/KeyboardEx$Key;)I
    move-result v2
    invoke-virtual {p0}, Lcom/nuance/swype/input/KeyboardViewEx;->resetMultiTap()V
    iput v0, p0, Lcom/nuance/swype/input/KeyboardViewEx;->mCurrentKey:I
    invoke-virtual {p0, p1, p2, p3, p4}, Lcom/nuance/swype/input/KeyboardViewEx;->detectAndSendKey(IIJ)V
    iget-object v3, p0, Lcom/nuance/swype/input/KeyboardViewEx;->mKeyboardActionListener:Lcom/nuance/swype/input/KeyboardViewEx$OnKeyboardActionListener;
    if-eqz v3, :done
    invoke-interface {v3, v2}, Lcom/nuance/swype/input/KeyboardViewEx$OnKeyboardActionListener;->onRelease(I)V
    :done
    return-void
.end method
"""
edit('InputView',wire)
