from pathlib import Path
import shutil
r=Path('src')
p=r/'apktool.yml'
p.write_text(p.read_text().replace('1081604','1081605').replace('nine4','nine5').replace('minSdkVersion: 21','minSdkVersion: 26'))
for f in Path('patch/assets').iterdir():shutil.copy(f,r/'assets'/f.name)
p=r/'AndroidManifest.xml'
p.write_text(p.read_text().replace('</application>','<activity android:name="tw.nine.DictionaryActivity" android:exported="false" android:theme="@android:style/Theme.Material.Light.NoActionBar" /></application>'))
d=r/'smali/com/nuance/swype/input'
p=d/'InputView.smali'
s=p.read_text()
a=s.index('.method public final nineSend')
pos=s.index('    invoke-virtual {p0}, Lcom/nuance/swype/input/KeyboardViewEx;->resetMultiTap()V',a)
s=s[:pos]+'''    iget-object v3, v1, Lcom/nuance/swype/input/KeyboardEx$Key;->label:Ljava/lang/CharSequence;
    invoke-static {p0, v2, v3}, Ltw/nine/Local;->send(Landroid/view/View;ILjava/lang/CharSequence;)Z
    move-result v3
    if-nez v3, :done
'''+s[pos:]
p.write_text(s)
# Clear any pending input when leaving the active editor.
p=d/'IME.smali'
s=p.read_text()
pos=s.index('    .prologue',s.index('.method public onFinishInputView(Z)V'))+len('    .prologue')
p.write_text(s[:pos]+'\n    invoke-static {}, Ltw/nine/Local;->finish()V\n'+s[pos:])
p=d/'chinese/ChineseInputView$10.smali'
s=p.read_text()
pos=s.index('    .line 4570',s.index('.method public onText('))
s=s[:pos]+'''    invoke-static {p1}, Ltw/nine/Local;->punctuation(Ljava/lang/CharSequence;)Z
    move-result v0
    if-eqz v0, :original_punct
    return-void
    :original_punct
'''+s[pos:]
p.write_text(s)
