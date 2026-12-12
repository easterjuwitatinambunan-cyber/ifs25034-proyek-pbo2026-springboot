package org.delcom.ifs25034springboot.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;

/** Gambar dengan kontrol zoom: klik gambar untuk toggle 1.0x/1.8x, atau pakai tombol + dan -. */
class ZoomImage extends Div {
    private final Image image;
    private final Span level = new Span("100%");
    private double zoom = 1.0;

    ZoomImage(String src, String alt) {
        addClassName("zoom-wrap");
        image = new Image(src, alt);
        image.addClassName("zoom-image");
        image.addClickListener(e -> setZoom(zoom > 1.0 ? 1.0 : 1.8));

        Button out = new Button(new Icon(VaadinIcon.MINUS), e -> setZoom(zoom - 0.2));
        out.setAriaLabel("Perkecil gambar");
        Button in = new Button(new Icon(VaadinIcon.PLUS), e -> setZoom(zoom + 0.2));
        in.setAriaLabel("Perbesar gambar");
        Button reset = new Button("Reset", e -> setZoom(1.0));
        HorizontalLayout bar = new HorizontalLayout(out, level, in, reset);
        bar.setAlignItems(HorizontalLayout.Alignment.CENTER);

        Div viewport = new Div(image);
        viewport.addClassName("zoom-viewport");
        add(bar, viewport);
    }

    private void setZoom(double value) {
        zoom = Math.max(0.6, Math.min(4.0, value));
        image.getStyle().set("width", (zoom * 100) + "%");
        level.setText(Math.round(zoom * 100) + "%");
    }
}
