package org.delcom.ifs25042springbootcrisissim.framework.view;

import com.vaadin.flow.component.page.LoadingIndicatorConfiguration;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(uiEvent -> {
            LoadingIndicatorConfiguration config = uiEvent.getUI().getLoadingIndicatorConfiguration();
            config.setApplyDefaultTheme(true);
            config.setFirstDelay(150);
            config.setSecondDelay(800);
            config.setThirdDelay(3000);
        });
    }
}

