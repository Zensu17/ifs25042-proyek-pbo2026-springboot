package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.page.LoadingIndicatorConfiguration;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {

    private static final String ATTR_HREF = "href";
    private static final String ATTR_MEDIA = "media";
    private static final String MEDIA_PRINT = "print";
    private static final String REL_STYLESHEET = "stylesheet";

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(uiEvent -> {
            LoadingIndicatorConfiguration config = uiEvent.getUI().getLoadingIndicatorConfiguration();
            config.setApplyDefaultTheme(true);
            config.setFirstDelay(150);
            config.setSecondDelay(800);
            config.setThirdDelay(3000);
        });
        event.addIndexHtmlRequestListener(response -> deferBlockingStylesheets(response.getDocument()));
    }

    private static void deferBlockingStylesheets(Document document) {
        Element head = document.head();
        if (head == null) {
            return;
        }
        for (Element link : head.select("link[rel=stylesheet]")) {
            String href = link.attr(ATTR_HREF);
            boolean isBlockingTarget = href.contains("lumo.css") || href.contains("styles.css");
            if (!isBlockingTarget || MEDIA_PRINT.equals(link.attr(ATTR_MEDIA))) {
                continue;
            }
            Element noscript = new Element("noscript");
            Element fallback = new Element("link");
            fallback.attr("rel", REL_STYLESHEET);
            fallback.attr(ATTR_HREF, href);
            noscript.appendChild(fallback);
            link.after(noscript);
            link.attr(ATTR_MEDIA, MEDIA_PRINT);
            link.attr("onload", "this.media='all'");
            link.attr("data-deferred-css", "true");
        }
    }
}

