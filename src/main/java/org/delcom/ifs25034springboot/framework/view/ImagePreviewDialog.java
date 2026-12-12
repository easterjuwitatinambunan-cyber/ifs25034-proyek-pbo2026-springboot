package org.delcom.ifs25034springboot.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;

/** Dialog pratinjau gambar dengan zoom. */
public class ImagePreviewDialog extends Dialog {
    public ImagePreviewDialog(String title, String src) {
        setHeaderTitle(title);
        setWidth("860px");
        setMaxWidth("96vw");
        add(new ZoomImage(src, title));
        getFooter().add(new Button("Tutup", e -> close()));
    }
}
