package org.spring.framework.ai.vaadin;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.theme.aura.Aura;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@Push
@SpringBootApplication
@StyleSheet(Aura.STYLESHEET)
public class SpringAiVaadinApplication implements AppShellConfigurator {

  public static void main(String[] args) {
    SpringApplication.run(SpringAiVaadinApplication.class, args);
  }
}
