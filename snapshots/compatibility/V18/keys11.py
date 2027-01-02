from pathlib import Path
import re
r=Path("src")
p=r/'apktool.yml'
s=p.read_text()
assert "versionCode: 1081610" in s
p.write_text(s.replace("1081610","1081611").replace("nine10","nine11"))
for name in ["kbd_keypad_bpmf","kbd_keypad_bpmf_tablet"]:
 p=r/'res/xml'/(name+".xml")
 s,n=re.subn(r' ns:altKeyLabel="[0-9]"','',p.read_text())
 assert n==10
 s,n=re.subn(r'(ns:popupCharacters="[ㄅ-ㄩ]+)[0-9]"',r'\1"',s)
 assert n==10
 p.write_text(s)
root=r/'smali/com/nuance/swype/input'
p=root/'InputView.smali'
s=p.read_text()
assert 'nineGroup(' not in s
p.write_text(s+"""
.method public final nineGroup(II)I
    .locals 2
    iget-object v0, p0, Lcom/nuance/swype/input/KeyboardViewEx;->mKeys:[Lcom/nuance/swype/input/KeyboardEx$Key;
    if-eqz v0, :miss
    invoke-virtual {p0, p1, p2}, Lcom/nuance/swype/input/KeyboardViewEx;->getKeyIndices(II)I
    move-result v0
    if-ltz v0, :miss
    invoke-virtual {p0, v0}, Lcom/nuance/swype/input/KeyboardViewEx;->getKey(I)Lcom/nuance/swype/input/KeyboardEx$Key;
    move-result-object v0
    if-eqz v0, :miss
    iget-object v1, v0, Lcom/nuance/swype/input/KeyboardEx$Key;->label:Ljava/lang/CharSequence;
    iget-object v0, v0, Lcom/nuance/swype/input/KeyboardEx$Key;->codes:[I
    invoke-static {v1, v0}, Ltw/nine/Tap;->group(Ljava/lang/CharSequence;[I)I
    move-result v0
    return v0
    :miss
    const/4 v0, -0x1
    return v0
.end method
""")
p=root/'chinese/VerCandidatesListContainer.smali'
s=p.read_text()
assert 'dispatchTouchEvent(' not in s
p.write_text(s+"""
.method public dispatchTouchEvent(Landroid/view/MotionEvent;)Z
    .locals 2
    invoke-static {p0, p1}, Ltw/nine/Swipe;->rail(Landroid/view/View;Landroid/view/MotionEvent;)I
    move-result v0
    if-eqz v0, :normal
    const/4 v1, 0x1
    if-ne v0, v1, :swallowed
    invoke-static {p1}, Landroid/view/MotionEvent;->obtain(Landroid/view/MotionEvent;)Landroid/view/MotionEvent;
    move-result-object v0
    const/4 v1, 0x3
    invoke-virtual {v0, v1}, Landroid/view/MotionEvent;->setAction(I)V
    invoke-super {p0, v0}, Lcom/nuance/swype/input/chinese/CJKWordListViewContainer;->dispatchTouchEvent(Landroid/view/MotionEvent;)Z
    invoke-virtual {v0}, Landroid/view/MotionEvent;->recycle()V
    :swallowed
    const/4 v0, 0x1
    return v0
    :normal
    invoke-super {p0, p1}, Lcom/nuance/swype/input/chinese/CJKWordListViewContainer;->dispatchTouchEvent(Landroid/view/MotionEvent;)Z
    move-result v0
    return v0
.end method
""")
