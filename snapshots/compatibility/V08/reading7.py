from pathlib import Path
r=Path("src")
p=r/"apktool.yml"
assert "versionCode: 1081606" in p.read_text()
p.write_text(p.read_text().replace("1081606","1081607").replace("nine6","nine7"))
# A sibling, so the original punctuation list and parent retain their types.
p=r/"res/layout/chinese_ver_candidates_list_container.xml"
s=p.read_text()
anchor="    <com.nuance.swype.input.chinese.VerCandidatesListView "
assert s.count(anchor)==1
s=s.replace(anchor,'''    <tw.nine.ReadingRail android:layout_width="match_parent" android:layout_height="match_parent" android:visibility="gone" android:scrollbars="vertical" android:scrollbarStyle="insideOverlay" android:fillViewport="true" />
'''+anchor)
p.write_text(s)
