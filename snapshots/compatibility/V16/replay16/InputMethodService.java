package android.inputmethodservice;
import android.view.inputmethod.*;
public class InputMethodService extends android.content.ContextWrapper{
 public InputMethodService(){super(null);}
 public InputConnection link;
 public EditorInfo editor=new EditorInfo();
 public InputConnection getCurrentInputConnection(){return link;}
 public EditorInfo getCurrentInputEditorInfo(){return editor;}
}
